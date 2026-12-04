package com.mygame.terrain;

import com.mygame.MonkeyGame;

import com.mygame.player.PlayerDimensions;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.material.Material;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.renderer.queue.RenderQueue;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Owns editable voxel data, the generated world and its chunk meshes.
 */
public final class WorldState extends BaseAppState {
    private final Map<Cell, Integer> blocks = new HashMap<>();
    private final Map<Cell, Integer> edits = new HashMap<>();
    private final boolean bevelEnabled = Boolean
            .parseBoolean(System.getProperty("jaimecanopy.bevel", "true"));
    private final WoodBevel.Surface bevelSurface = (x, y, z) -> blocks.getOrDefault(new Cell(x, y, z), 0);
    private final Node world = new Node("world");
    private SimpleApplication app;
    private VoxelChunks voxelChunks;
    private VoxelSelection selection;
    private int worldVersion;
    private final boolean cullFarFoliage = Boolean
            .parseBoolean(System.getProperty("jaimecanopy.cullFarFoliage", "true"));
    private float foliageCullTimer;
    private boolean suspendedGame;

    @Override
    protected void initialize(Application application) {
        app = (SimpleApplication) application;
    }

    public void configure(Material[] materials, Material ropeMaterial) {
        if (voxelChunks != null) throw new IllegalStateException("WorldState already configured");
        voxelChunks = new VoxelChunks(app.getAssetManager(), world, materials, ropeMaterial);
        selection = new VoxelSelection(app.getAssetManager(), app.getRootNode());
        world.setShadowMode(RenderQueue.ShadowMode.CastAndReceive);
        if (isEnabled()) app.getRootNode().attachChild(world);
    }

    public Map<Cell, Integer> blocks() {
        return blocks;
    }

    public Map<Cell, Integer> edits() {
        return edits;
    }

    public Node node() {
        return world;
    }

    public VoxelChunks chunks() {
        return voxelChunks;
    }

    public VoxelSelection selection() {
        return selection;
    }

    public void clear() {
        blocks.clear();
        edits.clear();
        world.detachAllChildren();
    }

    /**
     * Test the visible voxel shape at a world-space point, including exposed bevels.
     */
    public boolean isSolidAt(Vector3f point) {
        Cell cell = Cell.at(point);
        return shapeContains(blocks.getOrDefault(cell, 0), cell, point);
    }

    public boolean shapeContains(int type, Cell cell, Vector3f point) {
        if (type != 0 && bevelEnabled)
            return BevelOccupancy.contains(type, cell.x, cell.y, cell.z, point, bevelSurface);
        return VoxelGeometry.contains(type, cell.x, cell.y, cell.z, point);
    }

    /**
     * Test the player's collision volume against editable voxels.
     */
    public boolean collidesPlayer(Vector3f feet) {
        int minX = VoxelScale.cell(feet.x - PlayerDimensions.RADIUS),
                maxX = VoxelScale.cell(feet.x + PlayerDimensions.RADIUS), minY = VoxelScale.cell(feet.y),
                maxY = VoxelScale.cell(feet.y + PlayerDimensions.HEIGHT),
                minZ = VoxelScale.cell(feet.z - PlayerDimensions.RADIUS),
                maxZ = VoxelScale.cell(feet.z + PlayerDimensions.RADIUS);
        for (int x = minX; x <= maxX; x++)
            for (int y = minY; y <= maxY; y++) for (int z = minZ; z <= maxZ; z++) {
                int type = blocks.getOrDefault(new Cell(x, y, z), 0);
                if (VoxelGeometry.intersects(type, x, y, z, feet, PlayerDimensions.HEIGHT)) return true;
            }
        return false;
    }

    /**
     * Test the conservative hornet volume against editable voxels.
     */
    public boolean collidesHornet(Vector3f center) {
        float radius = .38f, halfHeight = .32f;
        int minX = VoxelScale.cell(center.x - radius), maxX = VoxelScale.cell(center.x + radius);
        int minY = VoxelScale.cell(center.y - halfHeight), maxY = VoxelScale.cell(center.y + halfHeight);
        int minZ = VoxelScale.cell(center.z - radius), maxZ = VoxelScale.cell(center.z + radius);
        for (int x = minX; x <= maxX; x++)
            for (int y = minY; y <= maxY; y++) for (int z = minZ; z <= maxZ; z++) {
                int type = blocks.getOrDefault(new Cell(x, y, z), 0);
                if (VoxelGeometry.intersectsHornet(type, x, y, z, center)) return true;
            }
        return false;
    }

    /**
     * Check that a decorative object's axis-aligned volume is free of voxels.
     */
    public boolean isBoxClear(Vector3f anchor, float halfX, float height, float halfZ) {
        float minX = anchor.x - halfX, minY = anchor.y, minZ = anchor.z - halfZ;
        float maxX = anchor.x + halfX, maxY = anchor.y + height, maxZ = anchor.z + halfZ;
        for (int x = VoxelScale.cell(minX); x <= VoxelScale.cell(maxX); x++)
            for (int y = VoxelScale.cell(minY); y <= VoxelScale.cell(maxY); y++)
                for (int z = VoxelScale.cell(minZ); z <= VoxelScale.cell(maxZ); z++) {
                    int type = blocks.getOrDefault(new Cell(x, y, z), 0);
                    if (VoxelGeometry.intersectsBox(type, x, y, z, minX, minY, minZ, maxX, maxY, maxZ))
                        return false;
                }
        return true;
    }

    /**
     * Select the first occupied shape and the last empty cell along a ray.
     */
    public RaySelection traceSelection(Vector3f origin, Vector3f direction, float distance, float step) {
        Vector3f sample = new Vector3f();
        Cell previous = null;
        for (float t = .25f; t < distance; t += step) {
            sample.set(direction).multLocal(t).addLocal(origin);
            Cell cell = Cell.at(sample);
            int type = blocks.getOrDefault(cell, 0);
            if (shapeContains(type, cell, sample)) return new RaySelection(cell, previous, t);
            if (type == 0) previous = cell;
        }
        return null;
    }

    public static final class RaySelection {
        public final Cell target, previous;
        public final float distance;

        RaySelection(Cell target, Cell previous, float distance) {
            this.target = target;
            this.previous = previous;
            this.distance = distance;
        }
    }

    @Override
    public void update(float tpf) {
        MonkeyGame game = getState(MonkeyGame.class);
        if (voxelChunks == null || game == null || !game.isInitialized() || !game.isEnabled()) return;
        float dt = Math.min(tpf, .05f);
        if (cullFarFoliage && game.isRoundActive()) {
            foliageCullTimer -= dt;
            if (foliageCullTimer <= 0f) {
                FarFoliageCulling.update(world, app.getCamera().getLocation());
                foliageCullTimer = .25f;
            }
        }
    }

    public void generate(int generatorVersion, int[][] trees, int[][] outerTrees) {
        worldVersion = generatorVersion;
        for (int[] t : trees) tree(t[0], t[1], t[2]);
        if (worldVersion >= 10) for (int[] t : outerTrees) tree(t[0], t[1], t[2]);
        branch(0, 13, 0, 13, 13, 0, 2);
        branch(-22, 13, 0, -12, 13, 0, 2);
        branch(0, 13, 0, 0, 13, 13, 2);
        branch(26, 13, 25, 42, 13, 25, 2);
        branch(0, 13, 24, 0, 13, 40, 2);
        hut(22, 0);
        hut(-25, -24);
        hut(0, 24);
        hut(48, 25);
        bridge(12, 18);
        if (worldVersion >= 6) marketPavilion(0, -24);
        if (worldVersion >= 10) {
            branch(48, 13, 0, 80, 13, 0, 2);
            branch(0, 13, 48, 0, 13, 74, 2);
            branch(0, 13, 74, 6, 13, 74, 2);
            // Clear the walkable passages through both connected tree trunks.
            for (int x = 88; x <= 158; x++)
                for (int y = 28; y <= 34; y++) for (int z = -2; z <= 2; z++) blocks.remove(new Cell(x, y, z));
            for (int z = 88; z <= 150; z++)
                for (int y = 28; y <= 34; y++) for (int x = -2; x <= 2; x++) blocks.remove(new Cell(x, y, z));
            ExplorationLandmarks.Sink sink = new ExplorationLandmarks.Sink() {
                @Override
                public void put(int x, int y, int z, int type) {
                    setVoxel(x, y, z, type);
                }

                @Override
                public void clear(int x, int y, int z) {
                    blocks.remove(new Cell(x, y, z));
                }
            };
            ExplorationLandmarks.workshop(74, 0, sink);
            ExplorationLandmarks.sanctuary(0, 74, sink);
            if (worldVersion >= 11) ExplorationLandmarks.observatory(-74, 0, sink);
        }
        if (worldVersion >= 3) {
            // The main boardwalk meets the east tree's porch: open a walkable passage
            // through the trunk, aligned with the existing door and above the floor.
            for (int x = 36; x <= 54; x++)
                for (int z = -1; z <= 2; z++) for (int y = 28; y <= 33; y++) blocks.remove(new Cell(x, y, z));
        }
        // Clear the player's entire starting volume and a route to the branch edge.
        for (int x = 4; x <= 11; x++) for (int z = -2; z <= 2; z++) {
            put(x, 13, z, 1);
            for (int y = 14; y <= 21; y++) clearMetre(x, y, z);
        }
    }

    /**
     * A treehouse assembled at voxel scale, with a porch and stepped gable roof.
     */
    private void hut(int cx, int cz) {
        int x0 = (cx + 5) * 2, x1 = (cx + 12) * 2 - 1;
        int z0 = (cz - 3) * 2, z1 = (cz + 4) * 2 - 1;
        int centerZ = cz * 2;
        boolean variants = worldVersion >= 9;
        int wall = variants && (cx == 22 || cx == -25) ? VoxelGeometry.PALE_PLANKS : 6;
        int roof = variants && (cx == 0 || cx == 48) ? VoxelGeometry.PALE_PLANKS : 6;
        for (int x = x0 - 2; x <= x1 + 2; x++) for (int z = z0 - 2; z <= z1 + 2; z++) {
            for (int y = 28; y <= 48; y++) blocks.remove(new Cell(x, y, z));
            setVoxel(x, 27, z, 6);
        }
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            if (x != x0 && x != x1 && z != z0 && z != z1) continue;
            for (int y = 28; y <= 37; y++) {
                boolean door = x == x0 && z >= centerZ - 1 && z <= centerZ + 2 && y <= 33;
                boolean window = (z == z0 || z == z1) && x >= x0 + 4 && x <= x0 + 9 && y >= 32 && y <= 35;
                boolean corner = (x == x0 || x == x1) && (z == z0 || z == z1);
                if (!door && !window) setVoxel(x, y, z, corner ? 2 : wall);
            }
        }
        // Eaves advance one half-metre at a time instead of one-metre steps.
        for (int x = x0 - 2; x <= x1 + 2; x++) for (int z = z0 - 2; z <= z1 + 2; z++) {
            int distance = Math.min(z - (z0 - 2), (z1 + 2) - z);
            int y = 38 + Math.max(0, distance / 2);
            setVoxel(x, y, z, roof);
            if (variants) setVoxel(x, y - 1, z, roof);
            if (x == x0 - 2 || x == x1 + 2) setVoxel(x, y + 1, z, 2);
        }
        // Infill the gables under the roof, with small attic vents.
        for (int x : new int[] { x0, x1 }) for (int z = z0; z <= z1; z++) {
            int roofHeight = 38 + Math.min(z - (z0 - 2), (z1 + 2) - z) / 2;
            for (int y = 38; y < roofHeight; y++) {
                boolean vent = Math.abs(z - centerZ) <= 1 && y >= 39 && y <= 40;
                if (!vent) setVoxel(x, y, z, wall);
            }
        }
        // Frame the side windows and the entry without obstructing the doorway.
        for (int z : new int[] { z0, z1 }) {
            for (int x : new int[] { x0 + 3, x0 + 10 }) for (int y = 31; y <= 36; y++) setVoxel(x, y, z, 2);
            for (int x = x0 + 3; x <= x0 + 10; x++) {
                setVoxel(x, 31, z, 2);
                setVoxel(x, 36, z, 2);
            }
        }
        for (int z : new int[] { centerZ - 2, centerZ + 3 })
            for (int y = 28; y <= 34; y++) setVoxel(x0, y, z, 2);
        for (int z = centerZ - 2; z <= centerZ + 3; z++) setVoxel(x0, 34, z, 2);
        if (variants && (cx == 22 || cx == 0)) {
            for (int x = x0 - 3; x < x0; x++) for (int z = centerZ - 3; z <= centerZ + 4; z++) {
                setVoxel(x, 35, z, roof);
            }
        }
        // Corner supports and a narrow railing leave the entrance unobstructed.
        for (int x : new int[] { x0, x1 })
            for (int z : new int[] { z0, z1 }) for (int y = 24; y < 27; y++) setVoxel(x, y, z, 2);
        for (int x = x0 - 2; x <= x1 + 2; x += 3) for (int z : new int[] { z0 - 2, z1 + 2 }) {
            setVoxel(x, 28, z, 2);
            setVoxel(x, 29, z, 2);
        }
    }

    /**
     * Open-sided market above a branch; all its structural pieces are editable voxels.
     */
    private void marketPavilion(int cx, int cz) {
        int x0 = (cx + 5) * 2, x1 = (cx + 13) * 2;
        int z0 = (cz - 4) * 2, z1 = (cz + 4) * 2;
        int centerZ = cz * 2;
        // Clear headroom over the deck without altering the branch leading to it.
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            for (int y = 28; y <= 44; y++) blocks.remove(new Cell(x, y, z));
            setVoxel(x, 27, z, 6);
        }
        // Four posts support the roof and visually tie the deck to the tree.
        for (int x : new int[] { x0 + 1, x1 - 1 }) for (int z : new int[] { z0 + 1, z1 - 1 }) {
            for (int y = 24; y <= 37; y++) setVoxel(x, y, z, 2);
        }
        // Broad, shallow, stepped roof with darker bark ribs and a plank canopy.
        for (int x = x0 - 1; x <= x1 + 1; x++) for (int z = z0 - 1; z <= z1 + 1; z++) {
            int edge = Math.min(Math.min(x - (x0 - 1), (x1 + 1) - x), Math.min(z - (z0 - 1), (z1 + 1) - z));
            int height = 37 + edge / 3;
            boolean rib = x == x0 - 1 || x == x1 + 1 || z == z0 - 1 || z == z1 + 1;
            // Fill the stepped section so diagonally touching roof cells do not leave slits.
            for (int y = 37; y <= height; y++) setVoxel(x, y, z, rib ? 2 : 6);
        }
        // Low side posts mark the edge while leaving a wide western entrance.
        for (int x = x0 + 3; x <= x1 - 3; x += 4) for (int z : new int[] { z0, z1 }) {
            setVoxel(x, 28, z, 2);
            setVoxel(x, 29, z, 2);
        }
        for (int z = z0 + 3; z <= z1 - 3; z += 4) {
            setVoxel(x1, 28, z, 2);
            setVoxel(x1, 29, z, 2);
        }
        // A small counter sits off the central walkway.
        for (int x = x0 + 9; x <= x0 + 12; x++) for (int z = centerZ + 3; z <= centerZ + 5; z++) {
            if ((x == x0 + 9 || x == x0 + 12) && (z == centerZ + 3 || z == centerZ + 5))
                setVoxel(x, 28, z, 2);
            setVoxel(x, 29, z, 6);
        }
    }

    /**
     * Boardwalk and low rail posts connect two nearby tree branches.
     */
    private void bridge(int startX, int endX) {
        for (int x = startX; x <= endX; x++) {
            for (int z = -1; z <= 1; z++) put(x, 13, z, 6);
            if (x % 2 == 0) for (int z : new int[] { -2, 2 }) {
                put(x, 13, z, 6);
                put(x, 14, z, 2);
            }
        }
    }

    /**
     * Deterministic tree presets, with tapered stems and separated leaf crowns.
     */
    private void tree(int cx, int cz, int kind) {
        int trunk = (kind == 0 || kind == 3) ? 1 : 2;
        int foliage = kind == 1 ? 4 : 3;
        Random random = new Random(cx * 7349L + cz * 9176L + 137L);
        int height = kind == 1 ? 28 : kind == 2 ? 33 : kind == 3 ? 22 : 24;
        // Keep the original trunk for existing saved worlds.
        if (worldVersion >= 8)
            TreeTrunks.generate(cx, cz, kind, height, (x, y, z) -> setVoxel(x, y, z, trunk));
        else for (int y = -10; y <= height * 2; y++) {
            float progress = (y + 10f) / (height * 2f + 10f);
            float baseRadius = kind == 3 ? 6.8f : kind == 2 ? 4.8f : 5.8f;
            float radius = baseRadius - 3.2f * progress + .25f * (float) Math.sin(y * .17f + kind);
            int extent = (int) Math.ceil(radius);
            for (int x = -extent; x <= extent; x++) for (int z = -extent; z <= extent; z++) {
                if (x * x + z * z <= radius * radius) setVoxel(cx * 2 + x, y, cz * 2 + z, trunk);
            }
        }
        int branchCount = kind == 3 ? 9 : kind == 2 ? 5 : 7;
        for (int i = 0; i < branchCount; i++) {
            double angle = 2 * Math.PI * i / branchCount + random.nextDouble() * .35;
            int length = (kind == 3 ? 8 : 6) + random.nextInt(3);
            int ex = cx + (int) Math.round(Math.cos(angle) * length);
            int ez = cz + (int) Math.round(Math.sin(angle) * length);
            int sy = 17 + random.nextInt(5), ey = sy + 3 + random.nextInt(3);
            for (int step = 0; step <= length * 4; step++) {
                float f = step / (float) (length * 4);
                int x = Math.round((cx + (ex - cx) * f) * 2), y = Math.round((sy + (ey - sy) * f) * 2),
                        z = Math.round((cz + (ez - cz) * f) * 2);
                if (worldVersion == 1) {
                    int r = step < length * 2 ? 2 : 1;
                    for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                        if (dx * dx + dz * dz <= r * r) setVoxel(x + dx, y, z + dz, trunk);
                    }
                } else {
                    // A tapered, gently rising tube makes the branch a volume instead of a flat strip.
                    y += Math.round((float) Math.sin(Math.PI * f) * 1.5f);
                    float radius = 2.9f - 1.55f * f;
                    int extent = (int) Math.ceil(radius);
                    for (int dx = -extent; dx <= extent; dx++)
                        for (int dy = -extent; dy <= extent; dy++)
                            for (int dz = -extent; dz <= extent; dz++)
                                if (dx * dx + dy * dy + dz * dz <= radius * radius)
                                    setVoxel(x + dx, y + dy, z + dz, trunk);
                }
            }
            crown(ex, ey + 1, ez, kind == 0 ? 4 : 3, foliage, kind);
            if (worldVersion >= 7) {
                BranchForks.generate(cx, cz, ex, ez, sy, ey, kind, i, new BranchForks.Sink() {
                    @Override
                    public void wood(int x, int y, int z) {
                        setVoxel(x, y, z, trunk);
                    }

                    @Override
                    public void crown(int x, int y, int z) {
                        WorldState.this.crown(x, y, z, 1, foliage, kind);
                    }
                });
            }
        }
        crown(cx, height + 1, cz, kind == 0 || kind == 3 ? 5 : 4, foliage, kind);
        if (kind == 2) {
            crown(cx, height - 3, cz, 5, foliage, kind);
            crown(cx, height - 7, cz, 6, foliage, kind);
        }
        branch(cx, 13, cz, cx + 8, 13, cz, 2);
        branch(cx, 13, cz, cx - 8, 13, cz, 2);
        branch(cx, 13, cz, cx, 13, cz + 8, 2);
        branch(cx, 13, cz, cx, 13, cz - 8, 2);
    }

    /**
     * Fill irregular crowns directly on the half-metre grid without replacing wood.
     */
    private void crown(int cx, int cy, int cz, int radius, int type, int kind) {
        int scale = VoxelScale.PER_METRE;
        CanopyGenerator.VoxelSink sink = (x, y, z) -> blocks.putIfAbsent(new Cell(x, y, z), type);
        if (worldVersion >= 5)
            CanopyGenerator.generatePreset(cx * scale, cy * scale, cz * scale, radius * scale, kind, sink);
        else CanopyGenerator.generate(cx * scale, cy * scale, cz * scale, radius * scale, sink);
    }

    private void branch(int x, int y, int z, int ex, int ey, int ez, int width) {
        int steps = Math.max(Math.abs(ex - x), Math.abs(ez - z));
        float length = (float) Math.hypot(ex - x, ez - z);
        float tx = length == 0 ? 1 : (ex - x) / length, tz = length == 0 ? 0 : (ez - z) / length;
        for (int i = 0; i <= steps; i++) {
            float f = steps == 0 ? 0 : (float) i / steps;
            int bx = Math.round(x + (ex - x) * f), bz = Math.round(z + (ez - z) * f);
            for (int a = -width / 2; a <= width / 2; a++)
                for (int b = -width / 2; b <= width / 2; b++) put(bx + a, y, bz + b, 1);
            if (worldVersion >= 2) {
                // Preserve the traversable flat top; add a rounded wooden underside.
                for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
                    float along = dx * tx + dz * tz, across = -dx * tz + dz * tx;
                    for (int depth = 1; depth <= 3; depth++)
                        if (Math.abs(along) <= 1.5f && across * across + depth * depth <= 9)
                            setVoxel(bx * 2 + 1 + dx, y * 2 - depth, bz * 2 + 1 + dz, 1);
                }
            }
        }
    }

    private void setVoxel(int x, int y, int z, int type) {
        blocks.put(new Cell(x, y, z), type);
    }

    /**
     * Generate a metre-sized section from eight independently editable voxels.
     */
    private void put(int x, int y, int z, int type) {
        for (int dx = 0; dx < VoxelScale.PER_METRE; dx++)
            for (int dy = 0; dy < VoxelScale.PER_METRE; dy++)
                for (int dz = 0; dz < VoxelScale.PER_METRE; dz++)
                    blocks.put(new Cell(x * 2 + dx, y * 2 + dy, z * 2 + dz), type);
    }

    private void clearMetre(int x, int y, int z) {
        for (int dx = 0; dx < 2; dx++)
            for (int dy = 0; dy < 2; dy++)
                for (int dz = 0; dz < 2; dz++) blocks.remove(new Cell(x * 2 + dx, y * 2 + dy, z * 2 + dz));
    }

    public void rebuild() {
        voxelChunks.clear();
        for (Map.Entry<Cell, Integer> entry : blocks.entrySet()) {
            Cell c = entry.getKey();
            voxelChunks.set(c.x, c.y, c.z, entry.getValue());
        }
        voxelChunks.rebuildAll();
    }

    @Override
    protected void onEnable() {
        if (voxelChunks != null) app.getRootNode().attachChild(world);
        if (voxelChunks != null && suspendedGame) {
            MonkeyGame game = getState(MonkeyGame.class);
            if (game != null && game.isInitialized()) game.setEnabled(true);
            suspendedGame = false;
        }
    }

    @Override
    protected void onDisable() {
        MonkeyGame game = getState(MonkeyGame.class);
        suspendedGame = game != null && game.isInitialized() && game.isEnabled();
        if (suspendedGame) game.setEnabled(false);
        if (selection != null) selection.hide();
        world.removeFromParent();
    }

    @Override
    protected void cleanup(Application application) {
        world.removeFromParent();
        if (selection != null) selection.cleanup();
        selection = null;
        if (voxelChunks != null) voxelChunks.clear();
        blocks.clear();
        edits.clear();
        voxelChunks = null;
    }
}
