package com.mygame.render;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.math.Matrix4f;
import com.jme3.math.Vector2f;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.renderer.RenderManager;
import com.jme3.renderer.Renderer;
import com.jme3.scene.Geometry;
import com.jme3.scene.shape.FullscreenTriangle;
import com.jme3.shader.VarType;
import com.jme3.texture.FrameBuffer;
import com.jme3.texture.Image;
import com.jme3.texture.Texture;
import com.jme3.texture.Texture2D;

/**
 * Owns HDR scene targets and the ordered fullscreen passes of the gameplay pipeline. All allocation,
 * rendering and disposal occur on the render thread.
 */
final class PostProcessingPasses {
    private final AssetManager assets;
    private final boolean night;
    private final Vector3f moonDirection;
    private final Geometry triangle = new Geometry("pipeline-post", new FullscreenTriangle());
    private final Matrix4f inverse = new Matrix4f();
    private final CameraMotionHistory motionHistory = new CameraMotionHistory();
    private final Vector2f[] samples = { new Vector2f(1, 0), new Vector2f(-1, 0), new Vector2f(0, 1),
            new Vector2f(0, -1) };
    private Target scene, ping, pong, ao;
    private final Target[] down = new Target[4], up = new Target[4];
    private Material haze, motion, scatter, ssao, ssaoBlur, downsample, upsample, bloomTone, tone, fxaa;
    private int width, height;
    boolean bloom = true, antialias, blur = true;
    int ambientOcclusion = 1, lightScattering = 1;

    /**
     * Creates pass state for the selected sky; render targets are allocated on the first frame.
     *
     * @param assets
     *            material and texture source
     * @param night
     *            whether the moon scattering pass is enabled
     * @param moonDirection
     *            world-space direction from the camera toward the moon
     */
    PostProcessingPasses(AssetManager assets, boolean night, Vector3f moonDirection) {
        this.assets = assets;
        this.night = night;
        this.moonDirection = moonDirection.clone();
        triangle.updateGeometricState();
    }

    /**
     * Returns the HDR scene framebuffer, reallocating targets after a viewport resize.
     *
     * @param w
     *            physical target width
     * @param h
     *            physical target height
     * @return scene framebuffer with a sampled depth attachment
     */
    FrameBuffer begin(int w, int h) {
        if (scene == null || width != w || height != h) resize(w, h);
        return scene.frame;
    }

    /**
     * Discards the previous camera transform after a discontinuity or settings change.
     */
    void resetHistory() {
        motionHistory.reset();
    }

    /**
     * Recreates size-dependent targets and their material bindings on the render thread.
     */
    private void resize(int w, int h) {
        dispose();
        width = w;
        height = h;
        scene = new Target(w, h, Image.Format.RGBA16F, true);
        ping = new Target(w, h, Image.Format.RGBA16F, false);
        pong = new Target(w, h, Image.Format.RGBA16F, false);
        ao = new Target(w, h, Image.Format.RGBA8, false);
        int bw = w, bh = h;
        for (int i = 0; i < 4; i++) {
            bw = Math.max(1, bw / 2);
            bh = Math.max(1, bh / 2);
            down[i] = new Target(bw, bh, Image.Format.RGBA16F, false);
        }
        for (int i = 0; i < 4; i++) {
            bw = Math.min(w, bw * 2);
            bh = Math.min(h, bh * 2);
            up[i] = new Target(bw, bh, Image.Format.RGBA16F, false);
        }
        haze = new Material(assets, "MatDefs/AltitudeHaze.j3md");
        haze.setVector3("FogColor", night ? new Vector3f(.09f, .13f, .20f) : new Vector3f(.32f, .43f, .55f));
        motion = new Material(assets, "MatDefs/MotionBlur.j3md");
        scatter = new Material(assets, "MatDefs/MoonScattering.j3md");
        scatter.setInt("NbSamples", 24);
        scatter.setFloat("BlurStart", .02f);
        scatter.setFloat("BlurWidth", .55f);
        scatter.setFloat("Aspect", (float) w / h);
        ssao = new Material(assets, "Common/MatDefs/SSAO/ssao.j3md");
        Texture random = assets.loadTexture("Common/MatDefs/SSAO/Textures/random.png");
        random.setWrap(Texture.WrapMode.Repeat);
        ssao.setTexture("RandomMap", random);
        ssao.setBoolean("ApproximateNormals", true);
        ssao.setFloat("SampleRadius", .6f);
        ssao.setFloat("Scale", .2f);
        ssao.setFloat("Bias", .08f);
        ssao.setParam("Samples", VarType.Vector2Array, samples);
        ssaoBlur = new Material(assets, "Common/MatDefs/SSAO/ssaoBlur.j3md");
        ssaoBlur.setBoolean("UseAo", true);
        ssaoBlur.setBoolean("UseOnlyAo", false);
        ssaoBlur.setFloat("XScale", 2f / w);
        ssaoBlur.setFloat("YScale", 2f / h);
        downsample = new Material(assets, "Common/MatDefs/Post/Downsample.j3md");
        upsample = new Material(assets, "Common/MatDefs/Post/Upsample.j3md");
        bloomTone = new Material(assets, "MatDefs/CustomBloomTone.j3md");
        bloomTone.setFloat("GlowFactor", .015f);
        bloomTone.setVector3("Exposure", new Vector3f());
        bloomTone.setVector3("Gamma", new Vector3f(1, 1, 1));
        tone = new Material(assets, "Common/MatDefs/Post/KHRToneMap.j3md");
        tone.setVector3("Exposure", new Vector3f());
        tone.setVector3("Gamma", new Vector3f(1, 1, 1));
        fxaa = new Material(assets, "Common/MatDefs/Post/FXAA.j3md");
        fxaa.setFloat("SubPixelShift", .25f);
        fxaa.setFloat("VxOffset", 0);
        fxaa.setFloat("SpanMax", 8);
        fxaa.setFloat("ReduceMul", .125f);
        motionHistory.reset();
    }

    /**
     * Executes enabled passes in HDR order and writes the tone-mapped image to the viewport target. The scene
     * and its depth must have been drawn into the framebuffer returned by begin.
     */
    void render(RenderManager rm, Camera camera, FrameBuffer output, float tpf) {
        Renderer renderer = rm.getRenderer();
        Texture2D input = scene.color;
        Target next = ping;
        Vector2f nearFar = new Vector2f(camera.getFrustumNear(), camera.getFrustumFar());
        // Each pass reads the previous color while retaining the original scene depth.
        if (ambientOcclusion != 0) {
            float farY = camera.getFrustumTop() / camera.getFrustumNear() * camera.getFrustumFar();
            ssao.setVector3("FrustumCorner",
                    new Vector3f(farY * width / height, farY, camera.getFrustumFar()));
            ssao.setVector2("FrustumNearFar", nearFar);
            ssao.setFloat("Intensity", ambientOcclusion == 2 ? 2f : 1.2f);
            ssao.setTexture("DepthTexture", scene.depth);
            draw(rm, camera, ssao, ao.frame);
            ssaoBlur.setTexture("SSAOMap", ao.color);
            ssaoBlur.setTexture("DepthTexture", scene.depth);
            ssaoBlur.setVector2("FrustumNearFar", nearFar);
            ssaoBlur.setTexture("Texture", input);
            draw(rm, camera, ssaoBlur, next.frame);
            input = next.color;
            next = pong;
        }
        if (Boolean.parseBoolean(System.getProperty("jaimecanopy.altitudeHaze", "true"))) {
            inverse.set(camera.getViewProjectionMatrix()).invertLocal();
            haze.setMatrix4("InverseViewProjection", inverse);
            haze.setVector3("CameraPosition", camera.getLocation());
            haze.setTexture("DepthTexture", scene.depth);
            haze.setTexture("Texture", input);
            draw(rm, camera, haze, next.frame);
            input = next.color;
            next = next == ping ? pong : ping;
        }
        if (night && lightScattering != 0) {
            Vector3f light = camera.getLocation().add(moonDirection.mult(200));
            Vector3f projected = new Vector3f();
            float w = camera.getViewProjectionMatrix().multProj(light, projected);
            projected.divideLocal(w);
            projected.x = (projected.x + 1f) * .5f;
            projected.y = (projected.y + 1f) * .5f;
            float dx = 1f - Math.min(1f, Math.abs(projected.x - .5f));
            float dy = 1f - Math.min(1f, Math.abs(projected.y - .5f));
            scatter.setVector3("LightPosition", projected);
            scatter.setFloat("LightDensity", (lightScattering == 2 ? .30f : .18f) * dx * dy);
            scatter.setBoolean("Display", camera.getViewMatrix().mult(light).z < 0);
            scatter.setTexture("DepthTexture", scene.depth);
            scatter.setTexture("Texture", input);
            draw(rm, camera, scatter, next.frame);
            input = next.color;
            next = next == ping ? pong : ping;
        }
        if (blur) {
            motionHistory.update(camera, tpf, motion);
            motion.setTexture("Texture", input);
            motion.setTexture("DepthTexture", scene.depth);
            draw(rm, camera, motion, next.frame);
            input = next.color;
            next = next == ping ? pong : ping;

        } else motionHistory.reset();
        // Bloom stays in HDR; its final composite and Khronos Neutral share one draw.
        Material finalTone = tone;
        if (bloom) {
            Texture2D source = input;
            int sw = width, sh = height;
            for (int i = 0; i < 4; i++) {
                downsample.setTexture("Texture", source);
                downsample.setVector2("TexelSize", new Vector2f(1f / sw, 1f / sh));
                draw(rm, camera, downsample, down[i].frame);
                source = down[i].color;
                sw = down[i].width;
                sh = down[i].height;
            }
            for (int i = 0; i < 4; i++) {
                upsample.setTexture("Texture", source);
                upsample.setVector2("TexelSize", new Vector2f(1f / sw, 1f / sh));
                draw(rm, camera, upsample, up[i].frame);
                source = up[i].color;
                sw = up[i].width;
                sh = up[i].height;
            }
            bloomTone.setTexture("GlowMap", source);
            finalTone = bloomTone;
        }
        finalTone.setTexture("Texture", input);
        draw(rm, camera, finalTone, antialias ? next.frame : output);
        if (antialias) {
            fxaa.setTexture("Texture", next.color);
            draw(rm, camera, fxaa, output);
        }
        renderer.setFrameBuffer(output);
        rm.setCamera(camera, false);
    }

    /**
     * Draws one fullscreen material to a target without writing depth.
     */
    private void draw(RenderManager rm, Camera camera, Material material, FrameBuffer target) {
        Renderer renderer = rm.getRenderer();
        int w = target == null ? width : target.getWidth(), h = target == null ? height : target.getHeight();
        rm.setCamera(camera, false, w, h);
        renderer.setFrameBuffer(target);
        renderer.clearBuffers(true, true, true);
        material.getAdditionalRenderState().setDepthTest(false);
        material.getAdditionalRenderState().setDepthWrite(false);
        triangle.setMaterial(material);
        rm.renderGeometry(triangle);
    }

    /**
     * Releases owned framebuffer attachments after a resize or pipeline shutdown.
     */
    void dispose() {
        if (scene != null) scene.dispose();
        if (ping != null) ping.dispose();
        if (pong != null) pong.dispose();
        if (ao != null) ao.dispose();
        for (int i = 0; i < 4; i++) {
            if (down[i] != null) down[i].dispose();
            if (up[i] != null) up[i].dispose();
            down[i] = up[i] = null;
        }
        scene = ping = pong = ao = null;
        motionHistory.reset();
    }

    /**
     * Owns one color target and, for the scene, an optional sampled depth target.
     */
    private static final class Target {
        final int width, height;
        final Texture2D color, depth;
        final FrameBuffer frame;

        /**
         * Allocates one single-sampled render target on the render thread.
         */
        Target(int w, int h, Image.Format format, boolean withDepth) {
            width = w;
            height = h;
            color = new Texture2D(w, h, format);
            color.setMinFilter(Texture.MinFilter.BilinearNoMipMaps);
            color.setMagFilter(Texture.MagFilter.Bilinear);
            depth = withDepth ? new Texture2D(w, h, Image.Format.Depth24) : null;
            frame = new FrameBuffer(w, h, 1);
            frame.addColorTarget(FrameBuffer.FrameBufferTarget.newTarget(color));
            if (depth != null) frame.setDepthTarget(FrameBuffer.FrameBufferTarget.newTarget(depth));
        }

        /**
         * Releases the framebuffer and its owned texture images.
         */
        void dispose() {
            frame.dispose();
            color.getImage().dispose();
            if (depth != null) depth.getImage().dispose();
        }
    }
}
