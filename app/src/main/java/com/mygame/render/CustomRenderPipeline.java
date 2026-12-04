/*
 * Copyright (c) 2024 jMonkeyEngine
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are
 * met:
 *
 * * Redistributions of source code must retain the above copyright
 *   notice, this list of conditions and the following disclaimer.
 *
 * * Redistributions in binary form must reproduce the above copyright
 *   notice, this list of conditions and the following disclaimer in the
 *   documentation and/or other materials provided with the distribution.
 *
 * * Neither the name of 'jMonkeyEngine' nor the names of its contributors
 *   may be used to endorse or promote products derived from this software
 *   without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS
 * "AS IS" AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED
 * TO, THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR
 * PURPOSE ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR
 * CONTRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL,
 * EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO,
 * PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR
 * PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF
 * LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING
 * NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.mygame.render;

import com.jme3.renderer.pipeline.PipelineContext;
import com.jme3.renderer.pipeline.RenderPipeline;

import com.jme3.asset.AssetManager;
import com.jme3.post.SceneProcessor;
import com.jme3.profile.AppProfiler;
import com.jme3.profile.SpStep;
import com.jme3.profile.VpStep;
import com.jme3.renderer.RenderManager;
import com.jme3.renderer.Renderer;
import com.jme3.renderer.ViewPort;
import com.jme3.renderer.queue.GeometryList;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Geometry;
import com.jme3.scene.Spatial;
import com.jme3.texture.FrameBuffer;
import com.jme3.texture.Image;
import com.jme3.util.SafeArrayList;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Logger;

/**
 * Game-owned pipeline with deferred opaque rendering and integrated post-processing.
 * 
 * @author codex
 */
public final class CustomRenderPipeline implements RenderPipeline<PipelineContext> {

    private static final Logger LOG = Logger.getLogger(CustomRenderPipeline.class.getName());
    private final AssetManager assets;
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "deferred-texture-preparation");
        thread.setDaemon(true);
        return thread;
    });
    private CompletableFuture<DeferredTextureArrays> pendingArrays;
    private DeferredTextureArrays arrays;
    private DeferredGBuffer gBuffer;
    private DeferredGeometryPass geometryPass;
    private DeferredLightingPass lightingPass;
    private CachedDirectionalShadowRenderer directionalShadows;
    private CachedPointShadowRenderer pointShadows;
    private boolean directionalEnabled, pointEnabled;
    private final ShadowViewScheduler shadowScheduler = new ShadowViewScheduler();
    private int shadowWidth, shadowHeight;
    private int shadowViewsPerFrame = 1;
    private boolean disabled;
    private final PostProcessingPasses post;
    private boolean reportedActive;
    private volatile boolean disposed;
    private boolean rendered = false;

    /**
     * Creates the gameplay pipeline and its directly owned HDR passes.
     *
     * @param assets
     *            material and texture source
     * @param night
     *            whether to include moon scattering
     * @param moonDirection
     *            world-space direction from the camera toward the moon
     */
    public CustomRenderPipeline(AssetManager assets, boolean night, com.jme3.math.Vector3f moonDirection) {
        this.assets = assets;
        this.post = new PostProcessingPasses(assets, night, moonDirection);
    }

    /**
     * Updates the active pass configuration and invalidates temporal camera history.
     *
     * @param bloom
     *            whether to execute bloom before tone mapping
     * @param fxaa
     *            whether to run antialiasing after tone mapping
     * @param motionBlur
     *            whether to apply camera motion blur
     * @param ambientOcclusion
     *            occlusion level, from zero to two
     * @param lightScattering
     *            moon-scattering level, from zero to two
     */
    public void configureEffects(boolean bloom, boolean fxaa, boolean motionBlur, int ambientOcclusion,
            int lightScattering) {
        post.bloom = bloom;
        post.antialias = fxaa;
        post.blur = motionBlur;
        post.ambientOcclusion = ambientOcclusion;
        post.lightScattering = lightScattering;
        post.resetHistory();
    }

    /**
     * Configures shadow passes and the shared maximum number of views updated per frame.
     *
     * @param directional
     *            directional shadow pass
     * @param directionalEnabled
     *            whether the directional pass is enabled
     * @param point
     *            nearby point-light shadow pass
     * @param pointEnabled
     *            whether the point pass is enabled
     * @param viewsPerFrame
     *            maximum cascades and cube faces rendered in one frame
     */
    public void configureShadows(CachedDirectionalShadowRenderer directional, boolean directionalEnabled,
            CachedPointShadowRenderer point, boolean pointEnabled, int viewsPerFrame) {
        boolean refreshDirectional = directionalEnabled
                && (!this.directionalEnabled || this.directionalShadows != directional);
        boolean refreshPoint = pointEnabled && (!this.pointEnabled || this.pointShadows != point);
        this.directionalShadows = directional;
        this.directionalEnabled = directionalEnabled;
        this.pointShadows = point;
        this.pointEnabled = pointEnabled;
        this.shadowViewsPerFrame = Math.max(1, Math.min(8, viewsPerFrame));
        if (refreshDirectional && directional != null) directional.invalidate();
        if (refreshPoint && point != null) point.invalidate();
    }

    /**
     * Discards temporal history when gameplay pauses or resumes.
     */
    public void resetHistory() {
        post.resetHistory();
    }

    @Override
    public PipelineContext fetchPipelineContext(RenderManager rm) {
        return rm.getDefaultContext();
    }

    @Override
    public boolean hasRenderedThisFrame() {
        return rendered;
    }

    @Override
    public void startRenderFrame(RenderManager rm) {
    }

    @Override
    public void pipelineRender(RenderManager rm, PipelineContext context, ViewPort vp, float tpf) {
        FrameBuffer output = vp.getOutputFrameBuffer();
        int width = output == null ? vp.getRenderTargetWidth() : output.getWidth();
        int height = output == null ? vp.getRenderTargetHeight() : output.getHeight();
        FrameBuffer target = post.begin(width, height);
        vp.setOutputFrameBuffer(target);
        try {
            renderScene(rm, vp, tpf);
            post.render(rm, vp.getCamera(), output, tpf);
        } finally {
            vp.setOutputFrameBuffer(output);
            rm.getRenderer().setFrameBuffer(output);
        }
    }

    /**
     * Draws the scene and shadow processors into the pipeline-owned HDR target.
     */
    private void renderScene(RenderManager rm, ViewPort vp, float tpf) {

        AppProfiler prof = rm.getProfiler();

        // Shadow views are pipeline-owned; external processors remain available for diagnostics.
        initializeShadows(rm, vp);
        if (directionalEnabled) directionalShadows.preFrame(tpf);
        if (pointEnabled) pointShadows.preFrame(tpf);

        SafeArrayList<SceneProcessor> processors = vp.getProcessors();
        if (processors.isEmpty()) {
            processors = null;
        }

        if (processors != null) {
            if (prof != null) {
                prof.vpStep(VpStep.PreFrame, vp, null);
            }
            for (SceneProcessor p : processors.getArray()) {
                if (!p.isInitialized()) {
                    p.initialize(rm, vp);
                }
                p.setProfiler(prof);
                if (prof != null) {
                    prof.spStep(SpStep.ProcPreFrame, p.getClass().getSimpleName());
                }
                p.preFrame(tpf);
            }
        }

        rm.applyViewPort(vp);

        if (prof != null) {
            prof.vpStep(VpStep.RenderScene, vp, null);
        }
        // flatten scenes into render queue
        List<Spatial> scenes = vp.getScenes();
        for (int i = scenes.size() - 1; i >= 0; i--) {
            rm.renderScene(scenes.get(i), vp);
        }
        scheduleShadowViews(vp.getQueue());
        if (processors != null) {
            if (prof != null) {
                prof.vpStep(VpStep.PostQueue, vp, null);
            }
            for (SceneProcessor p : processors.getArray()) {
                if (prof != null) {
                    prof.spStep(SpStep.ProcPostQueue, p.getClass().getSimpleName());
                }
                p.postQueue(vp.getQueue());
            }
        }

        if (prof != null) {
            prof.vpStep(VpStep.FlushQueue, vp, null);
        }
        if (!renderDeferred(rm, vp)) {
            rm.getRenderer().setFrameBuffer(vp.getOutputFrameBuffer());
            rm.getRenderer().clearBuffers(true, true, true);
        }

        if (pointEnabled) pointShadows.postFrame(vp.getOutputFrameBuffer());
        if (processors != null) {
            if (prof != null) {
                prof.vpStep(VpStep.PostFrame, vp, null);
            }
            for (SceneProcessor proc : processors.getArray()) {
                if (prof != null) {
                    prof.spStep(SpStep.ProcPostFrame, proc.getClass().getSimpleName());
                }
                proc.postFrame(vp.getOutputFrameBuffer());
            }
            if (prof != null) {
                prof.vpStep(VpStep.ProcEndRender, vp, null);
            }
        }

        // render the translucent objects queue after processors have been rendered
        rm.renderTranslucentQueue(vp);

        // clear any remaining spatials that were not rendered.
        rm.clearQueue(vp);

        rendered = true;

        /*
         * the call to setCamera will indirectly cause a clipRect to be set, must be cleared to avoid
         * surprising results if renderer#copyFrameBuffer is used later
         */
        rm.getRenderer().clearClipRect();

        if (prof != null) {
            prof.vpStep(VpStep.EndRender, vp, null);
        }

    }

    /**
     * Initializes or resizes the shadow passes while the pipeline-owned target is installed.
     */
    private void initializeShadows(RenderManager rm, ViewPort vp) {
        int width = vp.getOutputFrameBuffer().getWidth();
        int height = vp.getOutputFrameBuffer().getHeight();
        boolean resized = width != shadowWidth || height != shadowHeight;
        if (directionalEnabled) {
            if (!directionalShadows.isInitialized()) directionalShadows.initialize(rm, vp);
            if (resized) directionalShadows.reshape(vp, width, height);
        }
        if (pointEnabled) {
            if (!pointShadows.isInitialized()) pointShadows.initialize(rm, vp);
            if (resized) pointShadows.reshape(vp, width, height);
        }
        shadowWidth = width;
        shadowHeight = height;
    }

    /**
     * Schedules at most the configured number of views, alternating lights when both need work. A view is one
     * directional cascade or one point-light cube face.
     */
    private void scheduleShadowViews(RenderQueue queue) {
        // Refresh receiver state once even if neither light is allocated a view this frame.
        if (directionalEnabled) {
            directionalShadows.setViewBudget(false);
            directionalShadows.postQueue(queue);
        }
        if (pointEnabled) {
            pointShadows.setViewBudget(false);
            pointShadows.postQueue(queue);
        }
        shadowScheduler.schedule(shadowViewsPerFrame,
                () -> directionalEnabled && directionalShadows.wantsView(), () -> {
                    directionalShadows.setViewBudget(true);
                    directionalShadows.postQueue(queue);
                    directionalShadows.setViewBudget(false);
                }, () -> pointEnabled && pointShadows.wantsView(), () -> {
                    pointShadows.setViewBudget(true);
                    pointShadows.postQueue(queue);
                    pointShadows.setViewBudget(false);
                });
    }

    @Override
    public void endRenderFrame(RenderManager rm) {
        rendered = false;
    }

    private boolean renderDeferred(RenderManager rm, ViewPort vp) {
        Renderer renderer = rm.getRenderer();
        FrameBuffer target = vp.getOutputFrameBuffer();
        if (disposed) throw new IllegalStateException("Custom pipeline has been disposed");
        if (!DeferredGBuffer.supported(renderer)) throw new IllegalStateException(
                "Custom pipeline requires MRT, texture arrays, depth textures and framebuffer blits");
        if (target == null || target.getSamples() != 1 || target.getDepthTarget() == null
                || target.getDepthTarget().getFormat() != Image.Format.Depth24
                || vp.getCamera().getViewPortLeft() != 0f || vp.getCamera().getViewPortRight() != 1f
                || vp.getCamera().getViewPortBottom() != 0f || vp.getCamera().getViewPortTop() != 1f)
            throw new IllegalStateException("Unsupported custom pipeline viewport or framebuffer");
        if (pendingArrays == null) {
            pendingArrays = CompletableFuture.supplyAsync(() -> {
                try {
                    return DeferredTextureArrays.load(assets, renderer);
                } catch (IOException error) {
                    throw new CompletionException(error);
                }
            }, worker);
            return false;
        }
        if (!pendingArrays.isDone()) return false;
        try {
            if (arrays == null) {
                arrays = pendingArrays.join();
                gBuffer = new DeferredGBuffer();
                geometryPass = new DeferredGeometryPass(new DeferredMaterialAdapter(assets, arrays));
                lightingPass = new DeferredLightingPass(assets);
            }
            gBuffer.resize(renderer, target.getWidth(), target.getHeight());
            RenderQueue queue = vp.getQueue();
            GeometryList opaque = queue.getList(RenderQueue.Bucket.Opaque);
            opaque.setCamera(vp.getCamera());
            opaque.sort();
            renderer.setFrameBuffer(gBuffer.frameBuffer());
            renderer.clearBuffers(true, true, true);
            geometryPass.render(rm, opaque);
            renderer.copyFrameBuffer(gBuffer.frameBuffer(), target, false, true);
            lightingPass.render(rm, vp.getCamera(), gBuffer, target, opaque,
                    directionalEnabled ? directionalShadows : null);
            renderer.setFrameBuffer(target);
            if (!queue.isQueueEmpty(RenderQueue.Bucket.Sky)) {
                renderer.setDepthRange(1f, 1f);
                queue.renderQueue(RenderQueue.Bucket.Sky, rm, vp.getCamera(), false);
                renderer.setDepthRange(0f, 1f);
            }
            queue.renderQueue(RenderQueue.Bucket.Transparent, rm, vp.getCamera(), false);
            if (!queue.isQueueEmpty(RenderQueue.Bucket.Gui)) {
                renderer.setDepthRange(0f, 0f);
                rm.setCamera(vp.getCamera(), true, vp.getRenderTargetWidth(), vp.getRenderTargetHeight());
                queue.renderQueue(RenderQueue.Bucket.Gui, rm, vp.getCamera(), false);
                rm.setCamera(vp.getCamera(), false, vp.getRenderTargetWidth(), vp.getRenderTargetHeight());
                renderer.setDepthRange(0f, 1f);
            }
            if (!reportedActive) {
                LOG.info("Custom deferred rendering is active");
                reportedActive = true;
            }
            return true;
        } catch (RuntimeException error) {
            disabled = true;
            renderer.setDepthRange(0f, 1f);
            throw new IllegalStateException("Custom deferred rendering failed", error);
        }
    }

    /**
     * Release resources on the render thread after detaching this pipeline.
     */
    public void dispose() {
        disposed = true;
        post.dispose();
        if (directionalShadows != null) directionalShadows.disposeShadowMaps();
        if (pointShadows != null) pointShadows.disposeShadowMaps();
        if (gBuffer != null) gBuffer.dispose();
        if (arrays != null) arrays.dispose();
        else if (pendingArrays != null) pendingArrays.thenAccept(DeferredTextureArrays::dispose);
        worker.shutdownNow();
    }

}
