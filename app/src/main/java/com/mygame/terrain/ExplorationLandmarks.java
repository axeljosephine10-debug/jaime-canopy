package com.mygame.terrain;

/**
 * Editable landmarks for the expanded canopy. Coordinates are half-metre voxel cells.
 */
final class ExplorationLandmarks {
    interface Sink {
        void put(int x, int y, int z, int type);

        void clear(int x, int y, int z);
    }

    private ExplorationLandmarks() {
    }

    /**
     * Two switchback flights lead from a branch to sheltered upper observation platforms.
     */
    static void workshop(int treeX, int treeZ, Sink sink) {
        int x0 = (treeX + 5) * 2, x1 = x0 + 16, z0 = treeZ * 2 - 8, z1 = treeZ * 2 + 8;
        clear(sink, x0 - 2, x1 + 3, 28, 54, z0 - 2, z1 + 2);
        fill(sink, x0 - 2, x1 + 2, 27, z0 - 2, z1 + 2, 6);
        // Clear a human-height passage through the tree, retaining the branch floor below.
        clear(sink, (treeX - 4) * 2, x0, 28, 34, treeZ * 2 - 2, treeZ * 2 + 2);
        for (int x : new int[] { x0, x1 })
            for (int z : new int[] { z0, z1 }) for (int y = 22; y <= 46; y++) sink.put(x, y, z, 2);
        // Low side rails leave the western entrance and both stairs open.
        for (int x = x0 + 2; x < x1; x += 3) for (int z : new int[] { z0, z1 }) {
            sink.put(x, 28, z, 2);
            sink.put(x, 29, z, 2);
        }
        // Each pair of half-metre columns rises by 0.5 m, using slabs for the intermediate step.
        for (int i = 0; i < 16; i++) {
            int type = i % 2 == 0 ? VoxelGeometry.PALE_PLANK_SLAB : VoxelGeometry.PALE_PLANKS;
            for (int z = treeZ * 2 - 5; z <= treeZ * 2 - 3; z++) sink.put(x0 + i, 28 + i / 2, z, type);
            for (int z = treeZ * 2 + 2; z <= treeZ * 2 + 4; z++) sink.put(x0 + 15 - i, 36 + i / 2, z, type);
        }
        // Landings connect the flights and give the upper level a useful viewing platform.
        fill(sink, x0 + 15, x1 + 3, 35, treeZ * 2 - 5, treeZ * 2 + 4, VoxelGeometry.PALE_PLANKS);
        fill(sink, x0 - 2, x0 + 3, 43, treeZ * 2 + 1, z1 + 1, VoxelGeometry.PALE_PLANKS);
        // Leave headroom above the last steps instead of sealing them with the upper floor.
        for (int x = x0 + 1; x <= x0 + 3; x++)
            for (int z = treeZ * 2 + 2; z <= treeZ * 2 + 4; z++) sink.clear(x, 43, z);
        for (int z = treeZ * 2 + 2; z <= treeZ * 2 + 4; z++)
            sink.put(x0 + 1, 43, z, VoxelGeometry.PALE_PLANK_SLAB);
        for (int x : new int[] { x0 - 1, x0 + 3 })
            for (int z : new int[] { treeZ * 2 + 1, z1 + 1 })
                for (int y = 44; y <= 49; y++) sink.put(x, y, z, 2);
        // A broken sloping canopy and timber ridge make the workshop recognizable from afar.
        for (int x = x0 - 2; x <= x0 + 4; x++) for (int z = treeZ * 2 + 1; z <= z1 + 2; z++) {
            if ((x + z) % 9 == 0) continue;
            int y = 50 + Math.min(z - (treeZ * 2 + 1), z1 + 2 - z) / 2;
            sink.put(x, y, z, VoxelGeometry.THATCH);
        }
        for (int x = x0 - 2; x <= x0 + 4; x++) sink.put(x, 53, treeZ * 2 + 5, 2);
    }

    /**
     * A roofed sanctuary with a zigzag route and an open balcony at its far end.
     */
    static void sanctuary(int treeX, int treeZ, Sink sink) {
        int x0 = (treeX + 5) * 2, x1 = x0 + 20, z0 = (treeZ - 5) * 2, z1 = z0 + 20;
        clear(sink, x0 - 2, x1 + 7, 28, 42, z0 - 2, z1 + 2);
        fill(sink, x0 - 2, x1 + 7, 27, z0 - 2, z1 + 2, 6);
        clear(sink, treeX * 2 - 2, x0, 28, 34, treeZ * 2 - 2, treeZ * 2 + 2);
        // The three gates alternate, requiring a route through the chamber instead of a straight corridor.
        for (int wall = 0; wall < 3; wall++) {
            int x = x0 + 6 + wall * 5;
            for (int z = z0 + 1; z < z1; z++) {
                boolean opening = wall % 2 == 0 ? z >= z1 - 5 : z <= z0 + 5;
                if (!opening) for (int y = 28; y <= 33; y++) sink.put(x, y, z, y == 33 ? 2 : 11);
            }
        }
        for (int x = x0; x <= x1; x++) for (int z : new int[] { z0, z1 }) for (int y = 28; y <= 34; y++) {
            boolean window = x >= x0 + 3 && x <= x1 - 3 && x % 6 < 3 && y >= 31 && y <= 32;
            if (!window) sink.put(x, y, z, x % 5 == 0 ? 2 : 11);
        }
        for (int z = z0; z <= z1; z++) for (int y = 28; y <= 34; y++) {
            boolean entrance = Math.abs(z - treeZ * 2) <= 2 && y <= 33;
            boolean exit = z >= z1 - 5 && z <= z1 - 2 && y <= 33;
            if (!entrance) sink.put(x0, y, z, 2);
            if (!exit) sink.put(x1, y, z, 2);
        }
        // Partial roof ribs and gaps let daylight into the old sanctuary.
        for (int x = x0 - 1; x <= x1 + 1; x++) for (int z = z0 - 1; z <= z1 + 1; z++) {
            boolean rib = x % 5 == 0 || z == z0 - 1 || z == z1 + 1;
            boolean tile = (x + z) % 5 != 0 && (x < x0 + 5 || x > x1 - 5 || z % 4 == 0);
            if (rib || tile) sink.put(x, 36, z, rib ? 2 : 6);
        }
        // Balcony rails protect the open outer edge and leave the exit clear.
        for (int x = x1 + 2; x <= x1 + 6; x += 2) for (int z : new int[] { z0 + 1, z1 - 1 }) {
            sink.put(x, 28, z, 2);
            sink.put(x, 29, z, 2);
        }
    }

    /**
     * A three-level lookout reached from the western tree's branch.
     */
    static void observatory(int treeX, int treeZ, Sink sink) {
        int x0 = (treeX + 5) * 2, x1 = x0 + 24, z0 = treeZ * 2 - 12, z1 = treeZ * 2 + 12;
        clear(sink, x0 - 2, x1 + 3, 28, 57, z0 - 2, z1 + 2);
        fill(sink, x0 - 2, x1 + 2, 27, z0 - 2, z1 + 2, VoxelGeometry.PALE_PLANKS);
        // A passage through the tree connects to its existing branch, not to the distant village.
        clear(sink, (treeX - 4) * 2, x0, 28, 34, treeZ * 2 - 2, treeZ * 2 + 2);
        for (int x : new int[] { x0, x1 })
            for (int z : new int[] { z0, z1 }) for (int y = 22; y <= 39; y++) sink.put(x, y, z, 2);
        for (int x = x0 + 2; x < x1; x += 3) for (int z : new int[] { z0, z1 }) {
            sink.put(x, 28, z, 2);
            sink.put(x, 29, z, 2);
        }
        // Two opposing flights rise five metres each, with an open middle landing.
        for (int i = 0; i < 20; i++) {
            int type = i % 2 == 0 ? VoxelGeometry.PALE_PLANK_SLAB : VoxelGeometry.PALE_PLANKS;
            for (int z = treeZ * 2 - 5; z <= treeZ * 2 - 3; z++) sink.put(x0 + 2 + i, 28 + i / 2, z, type);
            for (int z = treeZ * 2 + 3; z <= treeZ * 2 + 5; z++) sink.put(x0 + 21 - i, 38 + i / 2, z, type);
        }
        // Timber supports sit outside the walking width of both flights.
        for (int x : new int[] { x0 + 8, x0 + 16 }) {
            for (int y = 22; y < 28 + (x - (x0 + 2)) / 2; y++) sink.put(x, y, treeZ * 2 - 6, 2);
            for (int y = 22; y < 38 + (x0 + 21 - x) / 2; y++) sink.put(x, y, treeZ * 2 + 6, 2);
        }
        fill(sink, x0 + 21, x1 + 2, 37, treeZ * 2 - 5, treeZ * 2 + 5, VoxelGeometry.PALE_PLANKS);
        // The small upper deck straddles the last steps without blocking their headroom.
        fill(sink, x0 - 2, x0 + 7, 47, treeZ * 2 + 1, treeZ * 2 + 11, VoxelGeometry.PALE_PLANKS);
        for (int x = x0 + 2; x <= x0 + 7; x++)
            for (int z = treeZ * 2 + 3; z <= treeZ * 2 + 5; z++) sink.clear(x, 47, z);
        for (int z = treeZ * 2 + 3; z <= treeZ * 2 + 5; z++) {
            sink.put(x0 + 2, 47, z, VoxelGeometry.PALE_PLANKS);
            sink.put(x0 + 3, 47, z, VoxelGeometry.PALE_PLANK_SLAB);
        }
        // Layered canopy and an offset mast give this lookout its own silhouette.
        for (int x : new int[] { x0 - 1, x0 + 7 })
            for (int z : new int[] { treeZ * 2 + 1, treeZ * 2 + 11 })
                for (int y = 48; y <= 54; y++) sink.put(x, y, z, 2);
        for (int x = x0 - 2; x <= x0 + 8; x++) for (int z = treeZ * 2; z <= treeZ * 2 + 12; z++) {
            int edge = Math.min(Math.min(x - (x0 - 2), x0 + 8 - x),
                    Math.min(z - treeZ * 2, treeZ * 2 + 12 - z));
            sink.put(x, 54 + Math.max(0, edge / 2), z, VoxelGeometry.THATCH);
        }
        for (int y = 49; y <= 61; y++) sink.put(x0 - 2, y, treeZ * 2 + 12, 2);
        for (int x = x0 - 2; x <= x0 + 7; x++) sink.put(x, 59, treeZ * 2 + 12, 2);
    }

    private static void fill(Sink sink, int x0, int x1, int y, int z0, int z1, int type) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) sink.put(x, y, z, type);
    }

    private static void clear(Sink sink, int x0, int x1, int y0, int y1, int z0, int z1) {
        for (int x = x0; x <= x1; x++)
            for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) sink.clear(x, y, z);
    }
}
