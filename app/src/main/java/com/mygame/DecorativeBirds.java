package com.mygame;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import com.jme3.scene.Node;
import com.jme3.scene.VertexBuffer;
import com.jme3.util.BufferUtils;
import java.nio.FloatBuffer;

/**
 * A tiny animated flock of camera-independent, non-interactive silhouettes.
 */
final class DecorativeBirds {
    private static final float[][] CENTERS = { { 1, 28, 4 }, { 46, 28, 15 }, { -52, 31, 0 }, { 82, 29, 8 },
            { 5, 28, 68 } };
    private static final int PER_FLOCK = 3;
    private final Mesh mesh = new Mesh();
    private final Geometry geometry;
    private final FloatBuffer positions = BufferUtils.createFloatBuffer(CENTERS.length * PER_FLOCK * 18);
    private float time;

    DecorativeBirds(AssetManager assets, Node parent) {
        Material material = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        material.setColor("Color", new ColorRGBA(.075f, .09f, .105f, 1));
        material.getAdditionalRenderState().setFaceCullMode(com.jme3.material.RenderState.FaceCullMode.Off);
        mesh.setMode(Mesh.Mode.Triangles);
        mesh.setBuffer(VertexBuffer.Type.Position, 3, positions);
        mesh.setStreamed();
        geometry = new Geometry("flying-birds", mesh);
        geometry.setMaterial(material);
        geometry.setShadowMode(RenderQueue.ShadowMode.Off);
        parent.attachChild(geometry);
        update(0);
    }

    void update(float dt) {
        time = (time + Math.max(0, dt)) % 10000f;
        positions.clear();
        for (int flock = 0; flock < CENTERS.length; flock++) {
            for (int bird = 0; bird < PER_FLOCK; bird++) {
                float angle = time * (.12f + flock * .007f) + bird * .35f + flock;
                float radius = 5f + bird * 1.15f;
                float x = CENTERS[flock][0] + FastMath.cos(angle) * radius;
                float z = CENTERS[flock][2] + FastMath.sin(angle) * radius;
                float y = CENTERS[flock][1] + bird * .42f + FastMath.sin(angle * 2f) * .55f;
                float wingHeight = FastMath.sin(time * 6f + bird * 1.3f + flock) * .32f;
                float lateralX = FastMath.cos(angle), lateralZ = FastMath.sin(angle);
                float forwardX = -lateralZ, forwardZ = lateralX;
                for (int side = -1; side <= 1; side += 2) {
                    vertex(x + forwardX * .24f, y, z + forwardZ * .24f);
                    vertex(x + lateralX * side * .65f - forwardX * .15f, y + wingHeight,
                            z + lateralZ * side * .65f - forwardZ * .15f);
                    vertex(x - forwardX * .28f, y - .025f, z - forwardZ * .28f);
                }
            }
        }
        positions.flip();
        mesh.getBuffer(VertexBuffer.Type.Position).updateData(positions);
        mesh.updateBound();
    }

    private void vertex(float x, float y, float z) {
        positions.put(x).put(y).put(z);
    }

    void setVisible(boolean visible) {
        geometry.setCullHint(
                visible ? com.jme3.scene.Spatial.CullHint.Inherit : com.jme3.scene.Spatial.CullHint.Always);
    }

    void cleanup() {
        geometry.removeFromParent();
    }
}
