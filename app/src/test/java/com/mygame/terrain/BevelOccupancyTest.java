package com.mygame.terrain;

import com.mygame.TestAssets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.collision.CollisionResult;
import com.jme3.collision.CollisionResults;
import com.jme3.material.Material;
import com.jme3.math.Ray;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class BevelOccupancyTest {
    private static boolean present(int mask, int x, int y, int z) {
        return x >= 0 && x < 2 && y >= 0 && y < 2 && z >= 0 && z < 2
                && (mask & (1 << (x + 2 * y + 4 * z))) != 0;
    }

    private static boolean meshContains(Node root, Vector3f point) {
        CollisionResults results = new CollisionResults();
        root.collideWith(new Ray(point, new Vector3f(1, .314159f, .177231f).normalizeLocal()), results);
        int crossings = 0;
        float last = -100;
        for (CollisionResult result : results) {
            float distance = result.getDistance();
            // Merge duplicate intersections from adjacent triangles, but retain close distinct surfaces.
            if (distance > 1e-7f && distance - last > 1e-6f) {
                crossings++;
                last = distance;
            }
        }
        return crossings % 2 == 1;
    }

    @Test
    void distinguishesPointsJustInsideAndOutsideBeveledEdge() {
        WoodBevel.Surface surface = (x, y, z) -> x == 0 && y == 0 && z == 0 ? 1 : 0;
        float b = WoodBevel.B;
        Vector3f inside = new Vector3f(.5f - b / 2f - .000005f, .5f - b / 2f, .25f);
        Vector3f outside = new Vector3f(.5f - b / 2f + .000005f, .5f - b / 2f, .25f);
        assertTrue(BevelOccupancy.contains(1, 0, 0, 0, inside, surface));
        assertFalse(BevelOccupancy.contains(1, 0, 0, 0, outside, surface));
    }

    @Test
    void craftedFullBlocksMatchTheirBeveledMeshesBesideOtherMaterials() {
        DesktopAssetManager assets = TestAssets.ASSETS;
        Material material = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        Node root = new Node();
        VoxelChunks chunks = new VoxelChunks(assets, root,
                new Material[] { material, material, material, material, material, material, material });
        int[] types = { 1, VoxelGeometry.PALE_PLANKS, VoxelGeometry.THATCH };
        for (int x = 0; x < types.length; x++) chunks.set(x, 0, 0, types[x]);
        chunks.rebuildAll();
        root.updateGeometricState();
        WoodBevel.Surface surface = (x, y, z) -> y == 0 && z == 0 && x >= 0 && x < types.length ? types[x]
                                                                                                : 0;
        Random random = new Random(932108);
        for (int i = 0; i < 1200; i++) {
            int x = random.nextInt(types.length);
            Vector3f point = new Vector3f(x * .5f + random.nextFloat() * .5f, random.nextFloat() * .5f,
                    random.nextFloat() * .5f);
            assertEquals(meshContains(root, point),
                    BevelOccupancy.contains(types[x], x, 0, 0, point, surface),
                    "type " + types[x] + " point " + point);
        }
    }

    @Test
    void recessedAndDiagonalCornersAgreeWithMesh() {
        checkCorner(253, new Vector3f(.4812571f, .0017988664f, .55346584f));
        checkCorner(132, new Vector3f(.7504582f, .5806479f, .9706561f));
    }

    private static void checkCorner(int mask, Vector3f point) {
        DesktopAssetManager assets = TestAssets.ASSETS;
        Material material = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        Node root = new Node();
        VoxelChunks chunks = new VoxelChunks(assets, root,
                new Material[] { material, material, material, material, material });
        for (int z = 0; z < 2; z++)
            for (int y = 0; y < 2; y++)
                for (int x = 0; x < 2; x++) if (present(mask, x, y, z)) chunks.set(x, y, z, 1);
        chunks.rebuildAll();
        root.updateGeometricState();
        int x = VoxelScale.cell(point.x), y = VoxelScale.cell(point.y), z = VoxelScale.cell(point.z);
        WoodBevel.Surface surface = (a, b, c) -> present(mask, a, b, c) ? 1 : 0;
        assertEquals(meshContains(root, point), BevelOccupancy.contains(1, x, y, z, point, surface));
    }

    @Test
    void translatedShapesAgreeAcrossChunkBoundaries() {
        DesktopAssetManager assets = TestAssets.ASSETS;
        Material material = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        int[][] origins = { { -17, 31, 15 }, { 111, 28, -113 }, { -113, 48, 111 } };
        int[] shapes = { 1, 3, 77, 132, 253, 255 };
        Random random = new Random(932107);
        for (int[] origin : origins) for (int shape : shapes) {
            Node root = new Node();
            VoxelChunks chunks = new VoxelChunks(assets, root,
                    new Material[] { material, material, material, material, material });
            List<int[]> cells = new ArrayList<>();
            for (int z = 0; z < 2; z++) for (int y = 0; y < 2; y++) for (int x = 0; x < 2; x++) {
                if (!present(shape, x, y, z)) continue;
                chunks.set(origin[0] + x, origin[1] + y, origin[2] + z, 1);
                cells.add(new int[] { origin[0] + x, origin[1] + y, origin[2] + z });
            }
            chunks.rebuildAll();
            root.updateGeometricState();
            WoodBevel.Surface surface = (x, y,
                    z) -> present(shape, x - origin[0], y - origin[1], z - origin[2]) ? 1 : 0;
            for (int i = 0; i < 400; i++) {
                int[] cell = cells.get(random.nextInt(cells.size()));
                Vector3f point = new Vector3f(VoxelScale.min(cell[0]) + random.nextFloat() * .5f,
                        VoxelScale.min(cell[1]) + random.nextFloat() * .5f,
                        VoxelScale.min(cell[2]) + random.nextFloat() * .5f);
                assertEquals(meshContains(root, point),
                        BevelOccupancy.contains(1, cell[0], cell[1], cell[2], point, surface), "origin "
                                + java.util.Arrays.toString(origin) + " shape " + shape + " point " + point);
            }
        }
    }

    @Test
    void pointOccupancyMatchesGeneratedSurfaceForEverySmallArrangement() {
        DesktopAssetManager assets = TestAssets.ASSETS;
        Material material = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        Random random = new Random(98765);
        for (int mask = 1; mask < 256; mask++) {
            final int shape = mask;
            Node root = new Node();
            VoxelChunks chunks = new VoxelChunks(assets, root,
                    new Material[] { material, material, material, material, material });
            List<int[]> cells = new ArrayList<>();
            for (int z = 0; z < 2; z++) for (int y = 0; y < 2; y++) for (int x = 0; x < 2; x++) {
                if (present(mask, x, y, z)) {
                    chunks.set(x, y, z, 1);
                    cells.add(new int[] { x, y, z });
                }
            }
            chunks.rebuildAll();
            WoodBevel.Surface surface = (x, y, z) -> present(shape, x, y, z) ? 1 : 0;
            root.updateGeometricState();
            for (int i = 0; i < 400; i++) {
                int[] cell = cells.get(random.nextInt(cells.size()));
                float[] position = new float[3];
                for (int axis = 0; axis < 3; axis++) {
                    float choice = random.nextFloat();
                    position[axis] = choice < .4f ? random.nextFloat() * .09f
                                                  : choice < .8f ? .5f - random.nextFloat() * .09f
                                                                 : random.nextFloat() * .5f;
                }
                Vector3f point = new Vector3f(cell[0] * .5f + position[0], cell[1] * .5f + position[1],
                        cell[2] * .5f + position[2]);
                assertEquals(meshContains(root, point),
                        BevelOccupancy.contains(1, cell[0], cell[1], cell[2], point, surface),
                        "shape " + mask + " point " + point);
            }
        }
    }
}
