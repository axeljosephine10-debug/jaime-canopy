package com.mygame.terrain;

import com.mygame.TestAssets;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.material.Material;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.VertexBuffer;
import com.jme3.scene.mesh.IndexBuffer;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BevelTopologyTest {
    private static final class Point implements Comparable<Point> {
        final long x, y, z;

        Point(FloatBuffer data, int index, Vector3f offset) {
            x = Math.round((data.get(index * 3) + offset.x) * 10000);
            y = Math.round((data.get(index * 3 + 1) + offset.y) * 10000);
            z = Math.round((data.get(index * 3 + 2) + offset.z) * 10000);
        }

        @Override
        public int compareTo(Point point) {
            int result = Long.compare(x, point.x);
            if (result != 0) return result;
            result = Long.compare(y, point.y);
            return result != 0 ? result : Long.compare(z, point.z);
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Point && compareTo((Point) other) == 0;
        }

        @Override
        public int hashCode() {
            return Objects.hash(x, y, z);
        }

        long distance(Point point) {
            long dx = x - point.x, dy = y - point.y, dz = z - point.z;
            return dx * dx + dy * dy + dz * dz;
        }

        boolean between(Point a, Point b) {
            long dx = b.x - a.x, dy = b.y - a.y, dz = b.z - a.z;
            long px = x - a.x, py = y - a.y, pz = z - a.z;
            if (py * dz != pz * dy || pz * dx != px * dz || px * dy != py * dx) return false;
            long dot = px * dx + py * dy + pz * dz;
            return dot >= 0 && dot <= dx * dx + dy * dy + dz * dz;
        }

        @Override
        public String toString() {
            return x + "," + y + "," + z;
        }
    }

    @Test
    void allTwoCubeArrangementsAreClosedAcrossChunkCorners() {
        DesktopAssetManager assets = TestAssets.ASSETS;
        Material material = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        for (int base : new int[] { 0, 15, -1 }) for (int mask = 1; mask < 256; mask++) {
            Node root = new Node();
            VoxelChunks chunks = new VoxelChunks(assets, root,
                    new Material[] { material, material, material, material, material });
            for (int z = 0; z < 2; z++) for (int y = 0; y < 2; y++) for (int x = 0; x < 2; x++) {
                if ((mask & (1 << (x + 2 * y + 4 * z))) != 0)
                    chunks.set(base + x, base + y, base + z, (x + y + z) % 2 + 1);
            }
            chunks.rebuildAll();
            List<Point[]> edges = new ArrayList<>();
            Set<Point> vertices = new HashSet<>();
            for (Spatial spatial : root.getChildren()) {
                Node chunk = (Node) spatial;
                for (Spatial child : chunk.getChildren()) if (child instanceof Geometry) {
                    Mesh mesh = ((Geometry) child).getMesh();
                    FloatBuffer positions = mesh.getFloatBuffer(VertexBuffer.Type.Position);
                    IndexBuffer indices = mesh.getIndicesAsList();
                    for (int i = 0; i < indices.size(); i += 3) {
                        Point[] points = new Point[3];
                        for (int j = 0; j < 3; j++)
                            points[j] = new Point(positions, indices.get(i + j), chunk.getLocalTranslation());
                        long ux = points[1].x - points[0].x, uy = points[1].y - points[0].y,
                                uz = points[1].z - points[0].z;
                        long vx = points[2].x - points[0].x, vy = points[2].y - points[0].y,
                                vz = points[2].z - points[0].z;
                        if (uy * vz == uz * vy && uz * vx == ux * vz && ux * vy == uy * vx) continue;
                        for (int j = 0; j < 3; j++) {
                            Point a = points[j], b = points[(j + 1) % 3];
                            vertices.add(a);
                            vertices.add(b);
                            edges.add(new Point[] { a, b });
                        }
                    }
                }
            }
            Map<String, Integer> segments = new HashMap<>();
            for (Point[] edge : edges) {
                Point a = edge[0], b = edge[1];
                List<Point> collinear = new ArrayList<>();
                for (Point point : vertices) if (point.between(a, b)) collinear.add(point);
                collinear.sort(Comparator.comparingLong(a::distance));
                for (int i = 1; i < collinear.size(); i++) {
                    Point u = collinear.get(i - 1), v = collinear.get(i);
                    String key = u.compareTo(v) < 0 ? u + "/" + v : v + "/" + u;
                    segments.merge(key, 1, Integer::sum);
                }
            }
            for (Map.Entry<String, Integer> segment : segments.entrySet())
                assertEquals(2, segment.getValue(),
                        "base=" + base + " mask=" + mask + " " + segment.getKey());
        }
    }
}
