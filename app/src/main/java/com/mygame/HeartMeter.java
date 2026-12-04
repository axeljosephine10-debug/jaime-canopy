package com.mygame;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.math.ColorRGBA;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.VertexBuffer;

/**
 * Ten compact hearts with a partial fill for damage between whole hearts.
 */
final class HeartMeter {
    private static final int HEARTS = 10;
    private static final float STEP = 21f;
    private final Node node = new Node("health-hearts");
    private final Geometry[] fills = new Geometry[HEARTS];

    HeartMeter(AssetManager assets, Node parent) {
        Material empty = color(assets, new ColorRGBA(.14f, .045f, .04f, .95f));
        Material full = color(assets, new ColorRGBA(.94f, .20f, .16f, 1f));
        Mesh heart = heartMesh();
        for (int i = 0; i < HEARTS; i++) {
            Geometry background = new Geometry("heart-empty-" + i, heart);
            background.setMaterial(empty);
            background.setLocalTranslation(i * STEP, 0, 0);
            node.attachChild(background);
            fills[i] = new Geometry("heart-fill-" + i, heart);
            fills[i].setMaterial(full);
            fills[i].setLocalTranslation(i * STEP, 0, .1f);
            node.attachChild(fills[i]);
        }
        parent.attachChild(node);
    }

    void update(int health, float centerX) {
        node.setLocalTranslation(centerX - ((HEARTS - 1) * STEP + 18f) * .5f, 12f, 3f);
        int remaining = Math.max(0, Math.min(100, health));
        for (int i = 0; i < HEARTS; i++) {
            float fraction = Math.max(0, Math.min(10, remaining - i * 10)) / 10f;
            fills[i].setCullHint(fraction == 0 ? Spatial.CullHint.Always : Spatial.CullHint.Inherit);
            fills[i].setLocalScale(fraction, 1f, 1f);
        }
    }

    private static Material color(AssetManager assets, ColorRGBA color) {
        Material material = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        material.setColor("Color", color);
        material.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);
        material.getAdditionalRenderState().setFaceCullMode(RenderState.FaceCullMode.Off);
        return material;
    }

    private static Mesh heartMesh() {
        int steps = 40;
        float[] vertices = new float[(steps + 2) * 3];
        vertices[0] = 9f;
        vertices[1] = 8f;
        for (int i = 0; i <= steps; i++) {
            double t = 2 * Math.PI * i / steps;
            double x = 16 * Math.pow(Math.sin(t), 3);
            double y = 13 * Math.cos(t) - 5 * Math.cos(2 * t) - 2 * Math.cos(3 * t) - Math.cos(4 * t);
            vertices[(i + 1) * 3] = 9f + (float) x * .55f;
            vertices[(i + 1) * 3 + 1] = (float) (y + 17) * .55f;
        }
        int[] indices = new int[steps * 3];
        for (int i = 0; i < steps; i++) {
            indices[i * 3] = 0;
            indices[i * 3 + 1] = i + 1;
            indices[i * 3 + 2] = i + 2;
        }
        Mesh mesh = new Mesh();
        mesh.setBuffer(VertexBuffer.Type.Position, 3, vertices);
        mesh.setBuffer(VertexBuffer.Type.Index, 3, indices);
        mesh.updateBound();
        return mesh;
    }
}
