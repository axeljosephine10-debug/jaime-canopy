package com.mygame.terrain;

import com.jme3.math.Vector3f;

/**
 * Point occupancy for the beveled full-voxel geometry.
 */
final class BevelOccupancy {
    private static final float B = WoodBevel.B, HALF = VoxelScale.SIZE * .5f;

    private BevelOccupancy() {
    }

    private static int type(WoodBevel.Surface s, int[] cell, int a, int sa, int b, int sb) {
        return s.type(cell[0] + (a == 0 ? sa : 0) + (b == 0 ? sb : 0),
                cell[1] + (a == 1 ? sa : 0) + (b == 1 ? sb : 0),
                cell[2] + (a == 2 ? sa : 0) + (b == 2 ? sb : 0));
    }

    private static boolean partial(WoodBevel.Surface s, int[] corner) {
        for (int x = corner[0] - 1; x <= corner[0]; x++)
            for (int y = corner[1] - 1; y <= corner[1]; y++)
                for (int z = corner[2] - 1; z <= corner[2]; z++) {
                    int type = s.type(x, y, z);
                    if (VoxelGeometry.partial(type)) return true;
                }
        return false;
    }

    static boolean contains(int type, int x, int y, int z, Vector3f point, WoodBevel.Surface surface) {
        if (!VoxelGeometry.contains(type, x, y, z, point)) return false;
        if (VoxelGeometry.partial(type)) return true;
        float px = point.x - VoxelScale.center(x), py = point.y - VoxelScale.center(y),
                pz = point.z - VoxelScale.center(z);
        int near = (Math.abs(px) > HALF - B ? 1 : 0) + (Math.abs(py) > HALF - B ? 1 : 0)
                + (Math.abs(pz) > HALF - B ? 1 : 0);
        if (near < 2) return true;
        int[] cell = { x, y, z };
        float[] local = { px, py, pz };
        for (int a = 0; a < 3; a++) for (int b = a + 1; b < 3; b++) {
            int c = 3 - a - b;
            for (int sa = -1; sa <= 1; sa += 2) for (int sb = -1; sb <= 1; sb += 2) {
                if (type(surface, cell, a, sa, -1, 0) != 0 || type(surface, cell, b, sb, -1, 0) != 0)
                    continue;
                float da = HALF - sa * local[a], db = HALF - sb * local[b];
                if (da >= B && db >= B) continue;
                int[] low = cell.clone(), high = cell.clone();
                if (sa > 0) {
                    low[a]++;
                    high[a]++;
                }
                if (sb > 0) {
                    low[b]++;
                    high[b]++;
                }
                high[c]++;
                boolean lowPartial = partial(surface, low), highPartial = partial(surface, high);
                boolean lowFree = type(surface, cell, c, -1, -1, 0) == 0,
                        highFree = type(surface, cell, c, 1, -1, 0) == 0;
                float lo = -HALF + (lowFree && !lowPartial ? B : 0),
                        hi = HALF - (highFree && !highPartial ? B : 0);
                float[] wa = { lowPartial ? 0 : B, highPartial ? 0 : B },
                        wb = { lowPartial ? 0 : B, highPartial ? 0 : B };
                for (int end = 0; end < 2; end++) {
                    int sc = end == 0 ? -1 : 1;
                    if (type(surface, cell, c, sc, -1, 0) != 0) {
                        if (type(surface, cell, c, sc, a, sa) != 0) wa[end] = 0;
                        if (type(surface, cell, c, sc, b, sb) != 0) wb[end] = 0;
                    }
                }
                float t = Math.max(0, Math.min(1, (local[c] - lo) / (hi - lo)));
                float endA = wa[0] * (1 - t) + wa[1] * t, midA = wa[1] * t, midB = wb[0] * (1 - t),
                        endB = wb[0] * (1 - t) + wb[1] * t;
                float boundary;
                if (da >= endA) boundary = 0;
                else if (da >= midA && endA > midA + 1e-7f) boundary = midB * (endA - da) / (endA - midA);
                else if (midA > 1e-7f) boundary = endB + (midB - endB) * da / midA;
                else boundary = endB;
                if (db < boundary - 1e-7f) return false;
            }
        }
        for (int sx = -1; sx <= 1; sx += 2)
            for (int sy = -1; sy <= 1; sy += 2) for (int sz = -1; sz <= 1; sz += 2) {
                if (type(surface, cell, 0, sx, -1, 0) != 0 || type(surface, cell, 1, sy, -1, 0) != 0
                        || type(surface, cell, 2, sz, -1, 0) != 0)
                    continue;
                int[] corner = { x + (sx > 0 ? 1 : 0), y + (sy > 0 ? 1 : 0), z + (sz > 0 ? 1 : 0) };
                if (partial(surface, corner)) continue;
                float sum = 3 * HALF - sx * local[0] - sy * local[1] - sz * local[2];
                if (sum < 2 * B - 1e-7f) return false;
            }
        return true;
    }
}
