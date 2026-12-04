package com.mygame.terrain;

import com.jme3.material.Material;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import com.jme3.scene.VertexBuffer;
import java.util.Arrays;

/**
 * Sparse, non-interactive tendrils anchored to exposed editable leaf voxels.
 */
final class CanopyVines {
    private static final int SIDES = 6, SEGMENTS = 6, CLEARANCE = 4;
    private final Material material;

    CanopyVines(Material material) {
        this.material = material;
    }

    Geometry build(int ox, int oy, int oz, int size, FoliageDetails.Surface surface) {
        FloatList positions = new FloatList(), normals = new FloatList(), uvs = new FloatList(),
                tangents = new FloatList();
        IntList indices = new IntList();
        for (int x = 0; x < size; x++) for (int y = 0; y < size; y++) for (int z = 0; z < size; z++) {
            int wx = ox + x, wy = oy + y, wz = oz + z;
            int hash = wx * 73856093 ^ wy * 19349663 ^ wz * 83492791;
            hash ^= hash >>> 13;
            if (Math.floorMod(hash, 73) != 0 || !surface.leaf(wx, wy, wz)) continue;
            boolean clear = true;
            for (int below = 1; below <= CLEARANCE; below++) if (!surface.empty(wx, wy - below, wz)) {
                clear = false;
                break;
            }
            if (!clear) continue;
            float length = 1.15f + Math.floorMod(hash >>> 9, 8) * .10f;
            float phase = Math.floorMod(hash >>> 17, 360) * (float) Math.PI / 180f;
            float radius = .018f + Math.floorMod(hash >>> 5, 3) * .004f;
            int first = positions.size / 3;
            for (int row = 0; row <= SEGMENTS; row++) {
                float t = row / (float) SEGMENTS;
                float cx = x * VoxelScale.SIZE + .07f * t * (float) Math.sin(phase + t * 3);
                float cy = (y - .5f) * VoxelScale.SIZE - length * t;
                float cz = z * VoxelScale.SIZE + .07f * t * (float) Math.cos(phase + t * 3);
                for (int side = 0; side <= SIDES; side++) {
                    float angle = (float) (2 * Math.PI * side / SIDES);
                    float a = (float) Math.cos(angle), b = (float) Math.sin(angle);
                    float r = radius * (1f - .65f * t);
                    positions.add(cx + r * a);
                    positions.add(cy);
                    positions.add(cz + r * b);
                    normals.add(a);
                    normals.add(0f);
                    normals.add(b);
                    tangents.add(-b);
                    tangents.add(0f);
                    tangents.add(a);
                    tangents.add(1f);
                    uvs.add(side / (float) SIDES);
                    uvs.add(t * length / .65f);
                }
            }
            for (int row = 0; row < SEGMENTS; row++) for (int side = 0; side < SIDES; side++) {
                int a = first + row * (SIDES + 1) + side, b = a + SIDES + 1;
                indices.add(a);
                indices.add(a + 1);
                indices.add(b);
                indices.add(a + 1);
                indices.add(b + 1);
                indices.add(b);
            }
        }
        if (indices.size == 0) return null;
        Mesh mesh = new Mesh();
        mesh.setBuffer(VertexBuffer.Type.Position, 3, positions.toArray());
        mesh.setBuffer(VertexBuffer.Type.Normal, 3, normals.toArray());
        mesh.setBuffer(VertexBuffer.Type.Tangent, 4, tangents.toArray());
        mesh.setBuffer(VertexBuffer.Type.TexCoord, 2, uvs.toArray());
        mesh.setBuffer(VertexBuffer.Type.Index, 3, indices.toArray());
        mesh.updateBound();
        Geometry geometry = new Geometry("canopy-vines", mesh);
        geometry.setMaterial(material);
        geometry.setShadowMode(RenderQueue.ShadowMode.Off);
        return geometry;
    }

    private static final class FloatList {
        private float[] data = new float[96];
        private int size;

        void add(float value) {
            if (size == data.length) data = Arrays.copyOf(data, data.length * 2);
            data[size++] = value;
        }

        float[] toArray() {
            return Arrays.copyOf(data, size);
        }
    }

    private static final class IntList {
        private int[] data = new int[48];
        private int size;

        void add(int value) {
            if (size == data.length) data = Arrays.copyOf(data, data.length * 2);
            data[size++] = value;
        }

        int[] toArray() {
            return Arrays.copyOf(data, size);
        }
    }
}
