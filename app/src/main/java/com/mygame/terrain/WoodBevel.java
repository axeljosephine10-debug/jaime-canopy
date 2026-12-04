package com.mygame.terrain;

import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import com.jme3.scene.Node;
import com.jme3.scene.VertexBuffer;
import java.nio.FloatBuffer;
import java.util.Arrays;

/**
 * Builds exterior bevels for full voxels while keeping shared surfaces continuous.
 */
final class WoodBevel {
    interface Surface {
        int type(int x, int y, int z);
    }

    static final float B = .15f;
    private static final float HALF = VoxelScale.SIZE * .5f;

    private WoodBevel() {
    }

    static void apply(Node node, int ox, int oy, int oz, int size, Surface surface) {
        apply(node, ox, oy, oz, size, surface, true);
    }

    static void apply(Node node, int ox, int oy, int oz, int size, Surface surface, boolean hasPartial) {
        PartialCache partial = new PartialCache(surface, ox, oy, oz, size, hasPartial);
        for (int type : new int[] { 1, 2, 3, 4, 6, VoxelGeometry.PALE_PLANKS, VoxelGeometry.THATCH }) {
            Geometry geometry = (Geometry) node.getChild("jaimecanopy-" + (type - 1));
            if (geometry == null) continue;
            Mesh mesh = geometry.getMesh();
            FloatBuffer p = mesh.getFloatBuffer(VertexBuffer.Type.Position);
            FloatBuffer normals = mesh.getFloatBuffer(VertexBuffer.Type.Normal);
            Vector3f offset = node.getLocalTranslation();
            // Blocks' cube shape emits four independent vertices per visible face.
            float[] center = new float[3], normal = new float[3];
            int[] faceCell = new int[3], corner = new int[3];
            for (int first = 0; first + 3 < mesh.getVertexCount(); first += 4) {
                Arrays.fill(center, 0f);
                for (int i = 0; i < 4; i++)
                    for (int a = 0; a < 3; a++) center[a] += p.get((first + i) * 3 + a) / 4f;
                for (int a = 0; a < 3; a++) normal[a] = normals.get(first * 3 + a);
                faceCell[0] = VoxelScale.cell(center[0] + offset.x - normal[0] * .01f);
                faceCell[1] = VoxelScale.cell(center[1] + offset.y - normal[1] * .01f);
                faceCell[2] = VoxelScale.cell(center[2] + offset.z - normal[2] * .01f);
                for (int i = 0; i < 4; i++) for (int a = 0; a < 3; a++) {
                    if (Math.abs(normal[a]) > .5f) continue;
                    float value = p.get((first + i) * 3 + a);
                    int sign = value > center[a] ? 1 : -1;
                    int x = faceCell[0] + (a == 0 ? sign : 0), y = faceCell[1] + (a == 1 ? sign : 0),
                            z = faceCell[2] + (a == 2 ? sign : 0);
                    int normalAxis = Math.abs(normal[0]) > .5f ? 0 : Math.abs(normal[1]) > .5f ? 1 : 2;
                    int other = 3 - a - normalAxis;
                    int otherSign = p.get((first + i) * 3 + other) > center[other] ? 1 : -1;
                    boolean neighbourContinues = occupied(surface, faceCell[0], faceCell[1], faceCell[2],
                            other, otherSign, -1, 0);
                    boolean filledCorner = neighbourContinues && occupied(surface, faceCell[0], faceCell[1],
                            faceCell[2], other, otherSign, a, sign);
                    System.arraycopy(faceCell, 0, corner, 0, 3);
                    for (int k = 0; k < 3; k++) {
                        int side = k == normalAxis ? (normal[k] > 0 ? 1 : -1)
                                                   : (p.get((first + i) * 3 + k) > center[k] ? 1 : -1);
                        if (side > 0) corner[k]++;
                    }
                    if (surface.type(x, y, z) == 0 && !filledCorner
                            && !partial.near(corner[0], corner[1], corner[2]))
                        p.put((first + i) * 3 + a, value - sign * B);
                }
            }
            p.rewind();
            mesh.updateBound();
            Builder builder = new Builder();
            boolean[][] free = new boolean[3][2];
            int[] edgeCell = new int[3], cornerLow = new int[3], cornerHigh = new int[3];
            float[] voxelCenter = new float[3], edgeNormal = new float[3];
            float[] v0 = new float[3], v1 = new float[3], v2 = new float[3], v3 = new float[3];
            float[] shiftA = new float[2], shiftB = new float[2];
            for (int x = 0; x < size; x++) for (int y = 0; y < size; y++) for (int z = 0; z < size; z++) {
                int wx = ox + x, wy = oy + y, wz = oz + z;
                if (surface.type(wx, wy, wz) != type) continue;
                for (int axis = 0; axis < 3; axis++) for (int sign = -1; sign <= 1; sign += 2) {
                    int nx = wx + (axis == 0 ? sign : 0), ny = wy + (axis == 1 ? sign : 0),
                            nz = wz + (axis == 2 ? sign : 0);
                    free[axis][sign > 0 ? 1 : 0] = surface.type(nx, ny, nz) == 0;
                }
                int exposedAxes = 0;
                for (int axis = 0; axis < 3; axis++) if (free[axis][0] || free[axis][1]) exposedAxes++;
                if (exposedAxes < 2) continue;
                voxelCenter[0] = x * VoxelScale.SIZE;
                voxelCenter[1] = y * VoxelScale.SIZE;
                voxelCenter[2] = z * VoxelScale.SIZE;
                edgeCell[0] = wx;
                edgeCell[1] = wy;
                edgeCell[2] = wz;
                for (int a = 0; a < 3; a++) for (int b = a + 1; b < 3; b++) {
                    int c = 3 - a - b;
                    for (int sa = -1; sa <= 1; sa += 2) for (int sb = -1; sb <= 1; sb += 2) {
                        if (!free[a][sa > 0 ? 1 : 0] || !free[b][sb > 0 ? 1 : 0]) continue;
                        System.arraycopy(edgeCell, 0, cornerLow, 0, 3);
                        System.arraycopy(edgeCell, 0, cornerHigh, 0, 3);
                        if (sa > 0) {
                            cornerLow[a]++;
                            cornerHigh[a]++;
                        }
                        if (sb > 0) {
                            cornerLow[b]++;
                            cornerHigh[b]++;
                        }
                        cornerHigh[c]++;
                        boolean lowPartial = partial.near(cornerLow[0], cornerLow[1], cornerLow[2]);
                        boolean highPartial = partial.near(cornerHigh[0], cornerHigh[1], cornerHigh[2]);
                        float lo = -HALF + (free[c][0] && !lowPartial ? B : 0);
                        float hi = HALF - (free[c][1] && !highPartial ? B : 0);
                        Arrays.fill(edgeNormal, 0f);
                        edgeNormal[a] = sa;
                        edgeNormal[b] = sb;
                        System.arraycopy(voxelCenter, 0, v0, 0, 3);
                        System.arraycopy(voxelCenter, 0, v1, 0, 3);
                        System.arraycopy(voxelCenter, 0, v2, 0, 3);
                        System.arraycopy(voxelCenter, 0, v3, 0, 3);
                        shiftA[0] = shiftB[0] = lowPartial ? 0 : B;
                        shiftA[1] = shiftB[1] = highPartial ? 0 : B;
                        for (int end = 0; end < 2; end++) {
                            int sc = end == 0 ? -1 : 1;
                            if (!free[c][end]) {
                                if (occupied(surface, wx, wy, wz, c, sc, a, sa)) shiftA[end] = 0;
                                if (occupied(surface, wx, wy, wz, c, sc, b, sb)) shiftB[end] = 0;
                            }
                        }
                        v0[a] += sa * HALF;
                        v0[b] += sb * (HALF - shiftB[0]);
                        v0[c] += lo;
                        v1[a] += sa * (HALF - shiftA[0]);
                        v1[b] += sb * HALF;
                        v1[c] += lo;
                        v2[a] += sa * (HALF - shiftA[1]);
                        v2[b] += sb * HALF;
                        v2[c] += hi;
                        v3[a] += sa * HALF;
                        v3[b] += sb * (HALF - shiftB[1]);
                        v3[c] += hi;
                        builder.quad(v0, v1, v2, v3, edgeNormal);
                    }
                }
                for (int sx = -1; sx <= 1; sx += 2)
                    for (int sy = -1; sy <= 1; sy += 2) for (int sz = -1; sz <= 1; sz += 2) {
                        if (!free[0][sx > 0 ? 1 : 0] || !free[1][sy > 0 ? 1 : 0] || !free[2][sz > 0 ? 1 : 0])
                            continue;
                        if (partial.near(wx + (sx > 0 ? 1 : 0), wy + (sy > 0 ? 1 : 0), wz + (sz > 0 ? 1 : 0)))
                            continue;
                        edgeNormal[0] = sx;
                        edgeNormal[1] = sy;
                        edgeNormal[2] = sz;
                        v0[0] = voxelCenter[0] + sx * HALF;
                        v0[1] = voxelCenter[1] + sy * (HALF - B);
                        v0[2] = voxelCenter[2] + sz * (HALF - B);
                        v1[0] = voxelCenter[0] + sx * (HALF - B);
                        v1[1] = voxelCenter[1] + sy * HALF;
                        v1[2] = voxelCenter[2] + sz * (HALF - B);
                        v2[0] = voxelCenter[0] + sx * (HALF - B);
                        v2[1] = voxelCenter[1] + sy * (HALF - B);
                        v2[2] = voxelCenter[2] + sz * HALF;
                        builder.triangle(v0, v1, v2, edgeNormal);
                    }
            }
            builder.appendTo(geometry);

        }
    }

    private static boolean partialNear(Surface surface, int cx, int cy, int cz) {
        for (int x = cx - 1; x <= cx; x++)
            for (int y = cy - 1; y <= cy; y++) for (int z = cz - 1; z <= cz; z++) {
                int type = surface.type(x, y, z);
                if (VoxelGeometry.partial(type)) return true;
            }
        return false;
    }

    /**
     * Per-rebuild cache: adjacent corners repeatedly query the same eight blocks.
     */
    private static final class PartialCache {
        private final Surface surface;
        private final int ox, oy, oz, edge;
        private final byte[] values;

        PartialCache(Surface surface, int ox, int oy, int oz, int size, boolean hasPartial) {
            this.surface = surface;
            this.ox = ox;
            this.oy = oy;
            this.oz = oz;
            edge = size + 1;
            values = hasPartial ? new byte[edge * edge * edge] : null;
        }

        boolean near(int x, int y, int z) {
            if (values == null) return false;
            int lx = x - ox, ly = y - oy, lz = z - oz;
            if (lx < 0 || ly < 0 || lz < 0 || lx >= edge || ly >= edge || lz >= edge)
                return partialNear(surface, x, y, z);
            int index = (lx * edge + ly) * edge + lz;
            if (values[index] == 0) values[index] = (byte) (partialNear(surface, x, y, z) ? 2 : 1);
            return values[index] == 2;
        }
    }

    private static boolean occupied(Surface surface, int x, int y, int z, int a, int sa, int b, int sb) {
        return surface.type(x + (a == 0 ? sa : 0) + (b == 0 ? sb : 0),
                y + (a == 1 ? sa : 0) + (b == 1 ? sb : 0), z + (a == 2 ? sa : 0) + (b == 2 ? sb : 0)) != 0;
    }

    private static final class FloatList {
        float[] data = new float[192];
        int size;

        void add(float value) {
            if (size == data.length) data = Arrays.copyOf(data, size * 2);
            data[size++] = value;
        }
    }

    private static final class IntList {
        int[] data = new int[96];
        int size;

        void add(int value) {
            if (size == data.length) data = Arrays.copyOf(data, size * 2);
            data[size++] = value;
        }
    }

    private static final class Builder {
        final FloatList points = new FloatList(), norms = new FloatList();
        final IntList indices = new IntList();

        void vertex(float[] p, Vector3f n) {
            for (float v : p) points.add(v);
            norms.add(n.x);
            norms.add(n.y);
            norms.add(n.z);
        }

        void triangle(float[] a, float[] b, float[] c, float[] normal) {
            Vector3f n = new Vector3f(normal[0], normal[1], normal[2]).normalizeLocal();
            int start = points.size / 3;
            vertex(a, n);
            vertex(b, n);
            vertex(c, n);
            indicesTriangle(start, start + 1, start + 2, n);
        }

        void quad(float[] a, float[] b, float[] c, float[] d, float[] normal) {
            Vector3f n = new Vector3f(normal[0], normal[1], normal[2]).normalizeLocal();
            int start = points.size / 3;
            vertex(a, n);
            vertex(b, n);
            vertex(c, n);
            vertex(d, n);
            indicesTriangle(start, start + 1, start + 2, n);
            indicesTriangle(start, start + 2, start + 3, n);
        }

        private void indicesTriangle(int a, int b, int c, Vector3f n) {
            float ax = points.data[a * 3], ay = points.data[a * 3 + 1], az = points.data[a * 3 + 2];
            float ux = points.data[b * 3] - ax, uy = points.data[b * 3 + 1] - ay,
                    uz = points.data[b * 3 + 2] - az;
            float vx = points.data[c * 3] - ax, vy = points.data[c * 3 + 1] - ay,
                    vz = points.data[c * 3 + 2] - az;
            float x = uy * vz - uz * vy, y = uz * vx - ux * vz, z = ux * vy - uy * vx;
            if (x * x + y * y + z * z < 1e-12f) return;
            indices.add(a);
            if (x * n.x + y * n.y + z * n.z > 0) {
                indices.add(b);
                indices.add(c);
            } else {
                indices.add(c);
                indices.add(b);
            }
        }

        void appendTo(Geometry source) {
            if (indices.size == 0) return;
            Mesh mesh = source.getMesh();
            int oldVertices = mesh.getVertexCount();
            FloatBuffer oldPosition = mesh.getFloatBuffer(VertexBuffer.Type.Position);
            FloatBuffer oldNormal = mesh.getFloatBuffer(VertexBuffer.Type.Normal);
            com.jme3.scene.mesh.IndexBuffer oldIndex = mesh.getIndicesAsList();
            FloatBuffer positions = com.jme3.util.BufferUtils
                    .createFloatBuffer(oldVertices * 3 + points.size);
            FloatBuffer normals = com.jme3.util.BufferUtils.createFloatBuffer(oldVertices * 3 + norms.size);
            java.nio.IntBuffer allIndices = com.jme3.util.BufferUtils
                    .createIntBuffer(oldIndex.size() + indices.size);
            oldPosition.rewind();
            oldNormal.rewind();
            positions.put(oldPosition);
            normals.put(oldNormal);
            positions.put(points.data, 0, points.size).flip();
            normals.put(norms.data, 0, norms.size).flip();
            for (int i = 0; i < oldIndex.size(); i++) allIndices.put(oldIndex.get(i));
            for (int i = 0; i < indices.size; i++) allIndices.put(oldVertices + indices.data[i]);
            allIndices.flip();
            mesh.clearBuffer(VertexBuffer.Type.Position);
            mesh.clearBuffer(VertexBuffer.Type.Normal);
            mesh.clearBuffer(VertexBuffer.Type.Index);
            mesh.setBuffer(VertexBuffer.Type.Position, 3, positions);
            mesh.setBuffer(VertexBuffer.Type.Normal, 3, normals);
            mesh.setBuffer(VertexBuffer.Type.Index, 3, allIndices);
            mesh.updateCounts();
            mesh.updateBound();
        }
    }
}
