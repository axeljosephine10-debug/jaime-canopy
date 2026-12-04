package com.mygame.render;

import com.jme3.material.Material;
import com.jme3.math.Matrix4f;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;

/**
 * Tracks camera transforms for the motion pass and rejects discontinuous frames.
 */
final class CameraMotionHistory {
    private final Matrix4f previous = new Matrix4f();
    private final Matrix4f framePrevious = new Matrix4f();
    private final Matrix4f inverse = new Matrix4f();
    private final Vector3f lastPosition = new Vector3f();
    private final Vector3f lastDirection = new Vector3f();
    private boolean valid;

    /**
     * Writes the previous and inverse current transforms and a bounded shutter scale. Teleports, pauses and
     * the first frame have no blur.
     *
     * @param camera
     *            current gameplay camera
     * @param tpf
     *            frame duration in seconds
     * @param material
     *            motion pass receiving the camera parameters
     */
    void update(Camera camera, float tpf, Material material) {
        Matrix4f current = camera.getViewProjectionMatrix();
        boolean reset = !valid || !Float.isFinite(tpf) || tpf <= 0f || tpf > .12f
                || camera.getLocation().distanceSquared(lastPosition) > 9f
                || camera.getDirection().dot(lastDirection) < .5f;
        if (reset) previous.set(current);
        inverse.set(current).invertLocal();
        framePrevious.set(previous);
        material.setMatrix4("InverseViewProjection", inverse);
        material.setMatrix4("PreviousViewProjection", framePrevious);
        material.setFloat("ShutterScale", reset ? 0f : Math.min(1f, 1f / (120f * tpf)));
        previous.set(current);
        lastPosition.set(camera.getLocation());
        lastDirection.set(camera.getDirection());
        valid = true;
    }

    /**
     * Invalidates the previous transform after a resize, pause or settings change.
     */
    void reset() {
        valid = false;
    }
}
