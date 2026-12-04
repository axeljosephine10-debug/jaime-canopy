package com.mygame.terrain;

import com.jme3.math.Vector3f;
import com.jme3.scene.Mesh;
import com.jme3.scene.VertexBuffer;
import com.jme3.util.BufferUtils;
import java.nio.FloatBuffer;

/**
 * A reusable tube around the vine, with a small visual sag when the tether is slack.
 */
public final class VineMesh extends Mesh {
    private static final int SEGMENTS = 20, SIDES = 8, VERTICES = (SEGMENTS + 1) * (SIDES + 1);
    private final float radius;
    private final FloatBuffer positions = BufferUtils.createFloatBuffer(VERTICES * 3);
    private final FloatBuffer normals = BufferUtils.createFloatBuffer(VERTICES * 3);
    private final FloatBuffer tangents = BufferUtils.createFloatBuffer(VERTICES * 4);
    private final FloatBuffer uvs = BufferUtils.createFloatBuffer(VERTICES * 2);
    private final Vector3f delta = new Vector3f(), axis = new Vector3f(), right = new Vector3f();
    private final Vector3f up = new Vector3f(), center = new Vector3f(), radial = new Vector3f();
    private final Vector3f tangent = new Vector3f();

    public VineMesh() {
        this(.02f);
    }

    public VineMesh(float radius) {
        this.radius = radius;
        setBuffer(VertexBuffer.Type.Position, 3, positions);
        setBuffer(VertexBuffer.Type.Normal, 3, normals);
        setBuffer(VertexBuffer.Type.Tangent, 4, tangents);
        setBuffer(VertexBuffer.Type.TexCoord, 2, uvs);
        int[] indices = new int[SEGMENTS * SIDES * 6];
        int k = 0;
        for (int i = 0; i < SEGMENTS; i++) for (int j = 0; j < SIDES; j++) {
            int a = i * (SIDES + 1) + j, b = a + SIDES + 1;
            indices[k++] = a;
            indices[k++] = b;
            indices[k++] = a + 1;
            indices[k++] = a + 1;
            indices[k++] = b;
            indices[k++] = b + 1;
        }
        setBuffer(VertexBuffer.Type.Index, 3, indices);
        setDynamic();
    }

    public void update(Vector3f start, Vector3f end, float tetherLength) {
        delta.set(end).subtractLocal(start);
        float distance = delta.length();
        float sag = Math.min(.6f, Math.max(0, tetherLength - distance) * .35f);
        positions.clear();
        normals.clear();
        tangents.clear();
        uvs.clear();
        for (int i = 0; i <= SEGMENTS; i++) {
            float t = i / (float) SEGMENTS;
            center.set(delta).multLocal(t).addLocal(start);
            center.y -= 4f * sag * t * (1f - t);
            axis.set(delta);
            axis.y -= 4f * sag * (1f - 2f * t);
            if (axis.lengthSquared() < .000001f) axis.set(0, 1, 0);
            else axis.normalizeLocal();
            right.set(axis).crossLocal(Math.abs(axis.y) < .9f ? Vector3f.UNIT_Y : Vector3f.UNIT_X)
                    .normalizeLocal();
            up.set(axis).crossLocal(right).normalizeLocal();
            for (int j = 0; j <= SIDES; j++) {
                float angle = (float) (2 * Math.PI * j / SIDES);
                float c = (float) Math.cos(angle), s = (float) Math.sin(angle);
                radial.set(right).multLocal(c).addLocal(up.x * s, up.y * s, up.z * s);
                tangent.set(right).multLocal(-s).addLocal(up.x * c, up.y * c, up.z * c);
                positions.put(center.x + radial.x * radius).put(center.y + radial.y * radius)
                        .put(center.z + radial.z * radius);
                normals.put(radial.x).put(radial.y).put(radial.z);
                tangents.put(tangent.x).put(tangent.y).put(tangent.z).put(1f);
                uvs.put(j / (float) SIDES).put(t * distance / .65f);
            }
        }
        positions.flip();
        normals.flip();
        tangents.flip();
        uvs.flip();
        getBuffer(VertexBuffer.Type.Position).updateData(positions);
        getBuffer(VertexBuffer.Type.Normal).updateData(normals);
        getBuffer(VertexBuffer.Type.Tangent).updateData(tangents);
        getBuffer(VertexBuffer.Type.TexCoord).updateData(uvs);
        updateBound();
    }
}
