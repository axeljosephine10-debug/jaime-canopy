package com.mygame;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.math.Quaternion;
import com.jme3.math.Vector2f;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.VertexBuffer;

/**
 * A transient HUD marker pointing toward the last hornet sting.
 */
final class DamageIndicator {
    private static final float DURATION = 1.15f;
    private final Geometry marker;
    private final Material material;
    private final Vector3f origin = new Vector3f();
    private float remaining;

    DamageIndicator(AssetManager assets, Node parent) {
        Mesh mesh = new Mesh();
        mesh.setBuffer(VertexBuffer.Type.Position, 3, new float[] { -12, -5, 0, 0, 7, 0, 0, 2, 0, -12, -5, 0,
                0, 2, 0, -9, -8, 0, 0, 7, 0, 12, -5, 0, 9, -8, 0, 0, 7, 0, 9, -8, 0, 0, 2, 0 });
        mesh.updateBound();
        material = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        material.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);
        material.getAdditionalRenderState().setFaceCullMode(RenderState.FaceCullMode.Off);
        marker = new Geometry("sting-direction", mesh);
        marker.setMaterial(material);
        marker.setCullHint(Spatial.CullHint.Always);
        parent.attachChild(marker);
    }

    void show(Vector3f source) {
        origin.set(source);
        remaining = DURATION;
        marker.setCullHint(Spatial.CullHint.Inherit);
    }

    void clear() {
        remaining = 0;
        marker.setCullHint(Spatial.CullHint.Always);
    }

    void advance(float dt) {
        remaining = Math.max(0, remaining - dt);
        if (remaining == 0) marker.setCullHint(Spatial.CullHint.Always);
    }

    void layout(Camera camera, float width, float height) {
        if (remaining <= 0) return;
        Vector2f direction = direction(camera.getLocation(), camera.getDirection(), origin);
        marker.setLocalTranslation(width * .5f + direction.x * 76f, height * .5f + direction.y * 76f, 5);
        marker.setLocalRotation(
                new Quaternion().fromAngleAxis(-FastMath.atan2(direction.x, direction.y), Vector3f.UNIT_Z));
        float alpha = Math.min(1f, remaining / .35f);
        material.setColor("Color", new ColorRGBA(1f, .29f, .12f, .9f * alpha));
    }

    /**
     * Returns screen-right and screen-up components for a horizontal bearing.
     */
    static Vector2f direction(Vector3f cameraPosition, Vector3f cameraForward, Vector3f source) {
        float fx = cameraForward.x, fz = cameraForward.z;
        float length = FastMath.sqrt(fx * fx + fz * fz);
        if (length < .0001f) {
            fx = 0;
            fz = 1;
        } else {
            fx /= length;
            fz /= length;
        }
        float dx = source.x - cameraPosition.x, dz = source.z - cameraPosition.z;
        float distance = FastMath.sqrt(dx * dx + dz * dz);
        if (distance < .0001f) return new Vector2f(0, 1);
        return new Vector2f((fz * dx - fx * dz) / distance, (fx * dx + fz * dz) / distance);
    }
}
