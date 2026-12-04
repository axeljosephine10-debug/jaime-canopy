package com.mygame.terrain;

import java.util.Random;

/**
 * Produces overlapping leaf clusters in voxel coordinates, without touching existing wood.
 */
final class CanopyGenerator {
    interface VoxelSink {
        void add(int x, int y, int z);
    }

    private CanopyGenerator() {
    }

    static void generate(int cx, int cy, int cz, int radius, VoxelSink sink) {
        Random random = new Random(cx * 7349L ^ cy * 31991L ^ cz * 9176L ^ radius * 107L);
        float phase = random.nextFloat() * (float) Math.PI * 2f;
        ellipsoid(cx, cy, cz, radius * .68f, radius * .40f, radius * .68f, sink);
        for (int i = 0; i < 6; i++) {
            float angle = phase + i * (float) (Math.PI * 2 / 6) + (random.nextFloat() - .5f) * .32f;
            float offset = radius * (.40f + random.nextFloat() * .14f);
            int x = cx + Math.round((float) Math.cos(angle) * offset);
            int z = cz + Math.round((float) Math.sin(angle) * offset);
            int y = cy + Math.round((random.nextFloat() - .42f) * radius * .48f);
            float horizontal = radius * (.40f + random.nextFloat() * .15f);
            float vertical = radius * (.28f + random.nextFloat() * .14f);
            ellipsoid(x, y, z, horizontal, vertical, horizontal * (.85f + random.nextFloat() * .3f), sink);
        }
        // A raised centre breaks up the silhouette when viewed from nearby branches.
        ellipsoid(cx, cy + Math.round(radius * .30f), cz, radius * .43f, radius * .32f, radius * .45f, sink);
    }

    /**
     * Four deterministic crown profiles. Individual lobes remain voxel volumes, so normal mining, placement
     * and chunk rebuilding continue to apply.
     */
    static void generatePreset(int cx, int cy, int cz, int radius, int preset, VoxelSink sink) {
        Random random = new Random(cx * 7349L ^ cy * 31991L ^ cz * 9176L ^ radius * 107L ^ preset * 167L);
        float phase = random.nextFloat() * (float) Math.PI * 2f;
        float spread = preset == 3 ? 1.08f : preset == 1 ? .78f : preset == 2 ? .86f : .96f;
        float height = preset == 1 ? 1.18f : preset == 3 ? .78f : preset == 2 ? 1.08f : .95f;
        organicEllipsoid(cx, cy, cz, radius * .62f * spread, radius * .40f * height, radius * .62f * spread,
                sink);
        int count = preset == 3 ? 9 : preset == 2 ? 6 : 8;
        for (int i = 0; i < count; i++) {
            float angle = phase + i * (float) (Math.PI * 2 / count) + (random.nextFloat() - .5f) * .38f;
            float offset = radius * (.39f + random.nextFloat() * .24f) * spread;
            int x = cx + Math.round((float) Math.cos(angle) * offset);
            int z = cz + Math.round((float) Math.sin(angle) * offset);
            int y = cy + Math.round((random.nextFloat() - .48f) * radius * .65f * height);
            float horizontal = radius * (.31f + random.nextFloat() * .14f) * spread;
            float vertical = radius * (.28f + random.nextFloat() * .16f) * height;
            organicEllipsoid(x, y, z, horizontal, vertical, horizontal * (.78f + random.nextFloat() * .4f),
                    sink);
            if ((i & 1) == 0) {
                // Smaller low lobes give branches uneven, hanging foliage edges.
                float outer = offset + radius * .22f * spread;
                int ox = cx + Math.round((float) Math.cos(angle) * outer);
                int oz = cz + Math.round((float) Math.sin(angle) * outer);
                organicEllipsoid(ox, y - Math.round(radius * .22f * height), oz, radius * .23f * spread,
                        radius * .23f * height, radius * .24f * spread, sink);
            }
        }
        organicEllipsoid(cx, cy + Math.round(radius * .32f * height), cz, radius * .40f * spread,
                radius * .32f * height, radius * .42f * spread, sink);
    }

    private static void organicEllipsoid(int cx, int cy, int cz, float rx, float ry, float rz,
            VoxelSink sink) {
        int nx = (int) Math.ceil(rx * 1.05f), ny = (int) Math.ceil(ry * 1.05f),
                nz = (int) Math.ceil(rz * 1.05f);
        for (int x = -nx; x <= nx; x++) for (int y = -ny; y <= ny; y++) for (int z = -nz; z <= nz; z++) {
            float distance = x * x / (rx * rx) + y * y / (ry * ry) + z * z / (rz * rz);
            int hash = Math.floorDiv(cx + x, 2) * 73856093 ^ Math.floorDiv(cy + y, 2) * 19349663
                    ^ Math.floorDiv(cz + z, 2) * 83492791;
            hash ^= hash >>> 13;
            float edge = .90f + (hash & 255) / 255f * .20f;
            if (distance <= edge) sink.add(cx + x, cy + y, cz + z);
        }
    }

    private static void ellipsoid(int cx, int cy, int cz, float rx, float ry, float rz, VoxelSink sink) {
        int nx = (int) Math.ceil(rx), ny = (int) Math.ceil(ry), nz = (int) Math.ceil(rz);
        for (int x = -nx; x <= nx; x++) for (int y = -ny; y <= ny; y++) for (int z = -nz; z <= nz; z++) {
            float distance = x * x / (rx * rx) + y * y / (ry * ry) + z * z / (rz * rz);
            if (distance <= 1f) sink.add(cx + x, cy + y, cz + z);
        }
    }
}
