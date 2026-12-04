package com.mygame.render;

import com.jme3.asset.AssetManager;
import com.jme3.light.PointLight;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.renderer.RenderManager;
import com.jme3.renderer.Renderer;
import com.jme3.renderer.ViewPort;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.shadow.PointLightShadowRenderer;

/**
 * Refreshes the six views of a local light incrementally under the pipeline's shared view budget. Receiver
 * geometry is still gathered every frame, while individual cube faces may be briefly stale.
 */
public final class CachedPointShadowRenderer extends PointLightShadowRenderer {
    private static final int ALL_FACES = (1 << CAM_NUMBER) - 1;
    private final Vector3f capturePosition = new Vector3f();
    private com.jme3.scene.Spatial voxelWorld;
    private PointLight capturedLight;
    private float capturedRadius;
    private int nextView;
    private int pendingMask = ALL_FACES;
    private int readyMask;
    private boolean viewBudget = true;
    private long renderedViews;

    /**
     * Creates six small maps for a single nearby point light.
     *
     * @param assets
     *            material source
     * @param mapSize
     *            width and height of each depth map
     */
    public CachedPointShadowRenderer(AssetManager assets, int mapSize) {
        super(assets, mapSize);
    }

    /**
     * Releases the depth maps when this renderer is replaced on the render thread.
     */
    public void disposeShadowMaps() {
        for (com.jme3.texture.FrameBuffer buffer : shadowFB) buffer.dispose();
        for (com.jme3.texture.Texture2D texture : shadowMaps) texture.getImage().dispose();
        if (dummyTex != null) dummyTex.getImage().dispose();
    }

    /**
     * Requests refreshed views after a voxel or scene change.
     */
    public void invalidate() {
        pendingMask |= ALL_FACES;
    }

    /**
     * Assigns this light the shared budget for one map in the current frame.
     *
     * @param allowed
     *            whether a map can be rendered this frame
     */
    public void setViewBudget(boolean allowed) {
        viewBudget = allowed;
    }

    /**
     * Reports whether this light needs another shadow view.
     *
     * @return true when a light is present and at least one view needs updating
     */
    public boolean wantsView() {
        PointLight light = getLight();
        return light != null && viewPort != null && checkCulling(viewPort.getCamera())
                && (pendingMask != 0 || capturedLight != light || !light.getPosition().equals(capturePosition)
                        || light.getRadius() != capturedRadius);
    }

    /**
     * Initializes the point shadow pass and invalidates faces from a previous context.
     */
    @Override
    public void initialize(RenderManager manager, ViewPort viewport) {
        super.initialize(manager, viewport);
        readyMask = 0;
        invalidate();
    }

    /**
     * Refreshes all faces after a viewport or graphics context resize.
     */
    @Override
    public void reshape(ViewPort viewport, int width, int height) {
        super.reshape(viewport, width, height);
        readyMask = 0;
        invalidate();
    }

    /**
     * Limits point-light casters to the editable voxel subtree.
     */
    public void setVoxelWorld(com.jme3.scene.Spatial world) {
        voxelWorld = world;
        invalidate();
    }

    @Override
    protected com.jme3.renderer.queue.GeometryList getOccludersToRender(int index,
            com.jme3.renderer.queue.GeometryList occluders) {
        occluders.clear();
        if (voxelWorld != null) com.jme3.shadow.ShadowUtil.getGeometriesInCamFrustum(voxelWorld,
                shadowCams[index], RenderQueue.ShadowMode.Cast, occluders);
        return occluders;
    }

    /**
     * Draws at most one scheduled face and prepares the shadow receiver pass.
     */
    @Override
    public void postQueue(RenderQueue queue) {
        Camera camera = viewPort.getCamera();
        PointLight current = getLight();
        lightReceivers.clear();
        skipPostPass = false;
        if (current == null || !checkCulling(camera)) {
            skipPostPass = true;
            return;
        }
        if (current != capturedLight || !current.getPosition().equals(capturePosition)
                || current.getRadius() != capturedRadius) {
            if (current != capturedLight) readyMask = 0;
            capturedLight = current;
            capturePosition.set(current.getPosition());
            capturedRadius = current.getRadius();
            pendingMask |= ALL_FACES;
        }
        if (pendingMask != 0 && viewBudget) {
            updateShadowCams(camera);
            int index = ShadowViewScheduler.nextPending(pendingMask, nextView, CAM_NUMBER);
            nextView = (index + 1) % CAM_NUMBER;
            Renderer renderer = renderManager.getRenderer();
            renderManager.setForcedMaterial(preshadowMat);
            renderManager.setForcedTechnique("PreShadow");
            try {
                renderShadowMap(index);
                renderedViews++;
                pendingMask &= ~(1 << index);
                readyMask |= 1 << index;
            } finally {
                renderer.setFrameBuffer(viewPort.getOutputFrameBuffer());
                renderManager.setForcedMaterial(null);
                renderManager.setForcedTechnique(null);
                renderManager.setCamera(camera, false);
            }
        }
        // A newly selected light is not applied until every face has valid depth data.
        if (readyMask != ALL_FACES) skipPostPass = true;
    }
}
