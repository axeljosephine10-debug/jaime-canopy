package com.mygame.terrain;

import java.util.Random;

/**
 * Deterministic upper-branch forks in half-metre voxel coordinates.
 */
final class BranchForks {
    interface Sink {
        void wood(int x, int y, int z);

        void crown(int x, int y, int z);
    }

    private BranchForks() {
    }

    static void generate(int cx, int cz, int ex, int ez, int sy, int ey, int kind, int branch, Sink sink) {
        Random random = new Random(cx * 7349L ^ cz * 9176L ^ kind * 127L ^ branch * 31991L ^ 86143L);
        double mainAngle = Math.atan2(ez - cz, ex - cx);
        float baseX = cx + (ex - cx) * .68f;
        float baseZ = cz + (ez - cz) * .68f;
        float baseY = sy + (ey - sy) * .68f + .65f;
        for (int side : new int[] { -1, 1 }) {
            double angle = mainAngle + side * (.48 + random.nextDouble() * .30);
            float length = 4f + random.nextFloat() * 1.8f;
            float rise = .8f + random.nextFloat() * 1.4f;
            int steps = (int) Math.ceil(length * 4f);
            for (int step = 0; step <= steps; step++) {
                float t = step / (float) steps;
                int x = Math.round((baseX + (float) Math.cos(angle) * length * t) * 2f);
                int y = Math.round((baseY + rise * t) * 2f);
                int z = Math.round((baseZ + (float) Math.sin(angle) * length * t) * 2f);
                float radius = 1.6f - .6f * t;
                for (int dx = -2; dx <= 2; dx++)
                    for (int dy = -2; dy <= 2; dy++)
                        for (int dz = -2; dz <= 2; dz++)
                            if (dx * dx + dy * dy + dz * dz <= radius * radius)
                                sink.wood(x + dx, y + dy, z + dz);
            }
            sink.crown(Math.round(baseX + (float) Math.cos(angle) * length), Math.round(baseY + rise),
                    Math.round(baseZ + (float) Math.sin(angle) * length));
        }
    }
}
