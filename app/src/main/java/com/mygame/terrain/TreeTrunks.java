package com.mygame.terrain;

/**
 * Deterministic trunk profiles, in half-metre cells, for new generated worlds.
 */
final class TreeTrunks {
    interface Sink {
        void wood(int x, int y, int z);
    }

    private TreeTrunks() {
    }

    /**
     * Build a continuous fluted trunk. The lower part reaches below the fall boundary; curvature is limited
     * to the upper trunk above player paths.
     */
    static void generate(int cx, int cz, int kind, int height, Sink sink) {
        float phase = (float) ((Math.floorMod(cx * 7349 + cz * 9176 + kind * 1879, 6283)) / 1000.0);
        int lobes = kind == 3 ? 5 : kind == 1 ? 4 : kind == 2 ? 3 : 6;
        float base = kind == 3 ? 6.8f : kind == 2 ? 4.8f : 5.8f;
        for (int y = -25; y <= height * 2; y++) {
            float originalProgress = Math.max(0, (y + 10f) / (height * 2f + 10f));
            float radius = base - 3.2f * originalProgress;
            float upper = Math.max(0, (y - 36f) / (height * 2f - 36f));
            float leanX = upper * 1.4f * (float) Math.cos(phase);
            float leanZ = upper * 1.4f * (float) Math.sin(phase);
            int extent = (int) Math.ceil(radius + 2.5f);
            for (int x = -extent; x <= extent; x++) for (int z = -extent; z <= extent; z++) {
                float dx = x - leanX, dz = z - leanZ;
                double angle = Math.atan2(dz, dx);
                float flute = .22f + .68f * (float) Math.cos(lobes * angle + phase);
                float lowerFlare = Math.max(0, Math.min(1, (12f - y) / 30f)) * .65f;
                float edge = radius + flute + lowerFlare;
                if (dx * dx + dz * dz <= edge * edge) sink.wood(cx * 2 + x, y, cz * 2 + z);
            }
        }
    }
}
