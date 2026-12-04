package com.mygame.render;

import com.jme3.asset.AssetManager;
import com.jme3.bounding.BoundingBox;
import com.jme3.bounding.BoundingSphere;
import com.jme3.bounding.BoundingVolume;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.renderer.RenderManager;
import com.jme3.renderer.Renderer;
import com.jme3.renderer.ViewPort;
import com.jme3.renderer.queue.GeometryList;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Spatial;
import com.jme3.shadow.DirectionalLightShadowRenderer;
import com.jme3.shadow.ShadowUtil;

/**
 * A single world-space directional shadow map, independent of the player's camera.
 */
public final class CachedDirectionalShadowRenderer extends DirectionalLightShadowRenderer {
    private static final float WORLD_PADDING = 48f;
    private final Vector3f capturedLight = new Vector3f();
    private Spatial voxelWorld;
    private boolean dirty = true;
    private boolean ready;
    private boolean viewBudget = true;
    private long renderedViews;

    /**
     * Creates a world-anchored directional map.
     *
     * @param assets
     *            material source
     * @param mapSize
     *            width and height of the depth map
     */
    public CachedDirectionalShadowRenderer(AssetManager assets, int mapSize) {
        super(assets, mapSize, 1);
    }

    /**
     * Registers the voxel subtree as the sole source of directional shadow casters.
     */
    public void setVoxelWorld(Spatial world) {
        voxelWorld = world;
        invalidate();
    }

    /**
     * Releases map resources when the renderer is replaced on the render thread.
     */
    public void disposeShadowMaps() {
        for (com.jme3.texture.FrameBuffer buffer : shadowFB) buffer.dispose();
        for (com.jme3.texture.Texture2D texture : shadowMaps) texture.getImage().dispose();
        if (dummyTex != null) dummyTex.getImage().dispose();
    }

    /**
     * Schedules a fresh snapshot after a voxel or graphics-context change.
     */
    public void invalidate() {
        dirty = true;
    }

    @Override
    public void initialize(RenderManager manager, ViewPort viewport) {
        super.initialize(manager, viewport);
        ready = false;
        invalidate();
    }

    @Override
    public void reshape(ViewPort viewport, int width, int height) {
        super.reshape(viewport, width, height);
        ready = false;
        invalidate();
    }

    /**
     * Binds the cached world-space map for sampling in deferred lighting.
     */
    boolean bindDeferredLighting(com.jme3.material.Material material, Camera camera) {
        if (!ready || skipPostPass || getLight() == null) return false;
        material.setBoolean("DirectionalShadows", true);
        material.setBoolean("ShadowHardware", getShadowCompareMode() == com.jme3.shadow.CompareMode.Hardware);
        material.setTexture("DirectionalShadow0", shadowMaps[0]);
        material.setMatrix4("DirectionalShadowMatrix0", lightViewProjectionsMatrices[0]);
        material.setFloat("DirectionalShadowIntensity", getShadowIntensity());
        return true;
    }

    /**
     * Assigns one slot in the pipeline's shared shadow-view budget.
     */
    public void setViewBudget(boolean allowed) {
        viewBudget = allowed;
    }

    /**
     * Reports whether a snapshot is pending and the voxel world has bounds.
     */
    public boolean wantsView() {
        return getLight() != null && viewPort != null && voxelWorld != null
                && voxelWorld.getWorldBound() != null
                && (dirty || !getLight().getDirection().equals(capturedLight));
    }

    /**
     * Builds an orthographic light camera from the whole world, not the view camera. Padding keeps nearby
     * receivers inside the snapshot even below the voxel canopy.
     */
    @Override
    protected void updateShadowCams(Camera ignored) {
        BoundingVolume bound = voxelWorld.getWorldBound();
        Vector3f center = bound.getCenter();
        float x, y, z;
        if (bound instanceof BoundingBox) {
            BoundingBox box = (BoundingBox) bound;
            x = box.getXExtent();
            y = box.getYExtent();
            z = box.getZExtent();
        } else if (bound instanceof BoundingSphere) {
            x = y = z = ((BoundingSphere) bound).getRadius();
        } else {
            throw new IllegalStateException("Unsupported voxel world bounds: " + bound.getType());
        }
        x += WORLD_PADDING;
        y += WORLD_PADDING;
        z += WORLD_PADDING;
        Vector3f direction = getLight().getDirection().normalize();
        Vector3f up = Math.abs(direction.dot(Vector3f.UNIT_Y)) > .99f ? Vector3f.UNIT_Z : Vector3f.UNIT_Y;
        shadowCam.lookAtDirection(direction, up);
        Vector3f right = shadowCam.getLeft(), vertical = shadowCam.getUp();
        float width = extent(right, x, y, z), height = extent(vertical, x, y, z);
        float depth = extent(direction, x, y, z);
        shadowCam.setLocation(center.subtract(direction.mult(depth + 1f)));
        shadowCam.setParallelProjection(true);
        shadowCam.setFrustum(.1f, 2f * depth + 2f, -width, width, height, -height);
        shadowCam.update();
        shadowCam.updateViewProjection();
    }

    private static float extent(Vector3f axis, float x, float y, float z) {
        return Math.abs(axis.x) * x + Math.abs(axis.y) * y + Math.abs(axis.z) * z;
    }

    /**
     * Collects only the voxel world's casters, including those outside the player camera.
     */
    @Override
    protected GeometryList getOccludersToRender(int index, GeometryList occluders) {
        occluders.clear();
        ShadowUtil.getGeometriesInCamFrustum(voxelWorld, shadowCam, RenderQueue.ShadowMode.Cast, occluders);
        return occluders;
    }

    /**
     * Refreshes the snapshot only when invalidated; shadow sampling continues each frame.
     */
    @Override
    public void postQueue(RenderQueue queue) {
        Camera camera = viewPort.getCamera();
        lightReceivers.clear();
        skipPostPass = !ready || getLight() == null;
        if (!wantsView() || !viewBudget) return;
        updateShadowCams(camera);
        Renderer renderer = renderManager.getRenderer();
        renderManager.setForcedMaterial(preshadowMat);
        renderManager.setForcedTechnique("PreShadow");
        try {
            renderShadowMap(0);
            capturedLight.set(getLight().getDirection());
            dirty = false;
            ready = true;
            skipPostPass = false;
            renderedViews++;
        } finally {
            renderer.setFrameBuffer(viewPort.getOutputFrameBuffer());
            renderManager.setForcedMaterial(null);
            renderManager.setForcedTechnique(null);
            renderManager.setCamera(camera, false);
        }
    }
}
