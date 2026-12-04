package com.mygame;

import com.mygame.terrain.VoxelGeometry;

import com.mygame.player.PlayerDimensions;

import com.jme3.app.SimpleApplication;
import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import java.util.ArrayList;
import java.util.List;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Decorative village props that disappear when their supporting block is removed.
 */
final class VillageDecor {
    private final Node root = new Node("village-decor");
    private final List<Spatial> crates = new ArrayList<>();
    private final List<Spatial> plants = new ArrayList<>();
    private final List<Spatial> baskets = new ArrayList<>();
    private final List<Spatial> tables = new ArrayList<>();
    private final Map<Spatial, Boolean> tableColliders = new IdentityHashMap<>();
    private boolean marketEnabled, expansionEnabled, observatoryEnabled;
    private final Predicate<Vector3f> newFurnitureClear;

    VillageDecor(SimpleApplication app) {
        this(app, point -> true);
    }

    VillageDecor(SimpleApplication app, Predicate<Vector3f> newFurnitureClear) {
        this.newFurnitureClear = newFurnitureClear;
        app.getRootNode().attachChild(root);
    }

    void setMarketEnabled(boolean enabled) {
        marketEnabled = enabled;
    }

    void setExpansionEnabled(boolean enabled) {
        expansionEnabled = enabled;
    }

    void setObservatoryEnabled(boolean enabled) {
        observatoryEnabled = enabled;
    }

    void installTables(Spatial prototype, Predicate<Vector3f> support) {
        int i = 0;
        for (int[] center : new int[][] { { 22, 0 }, { -25, -24 }, { 0, 24 }, { 48, 25 } }) {
            Spatial table = prototype.clone(true);
            table.setName("house-table");
            table.setLocalTranslation(center[0] + 7.5f, 14f, center[1] + 2.25f);
            table.rotate(0, (i++ % 2) * FastMath.PI, 0);
            table.setShadowMode(RenderQueue.ShadowMode.Receive);
            root.attachChild(table);
            tables.add(table);
            tableColliders.put(table, false);
        }
        Spatial workshopTable = prototype.clone(true);
        workshopTable.setName("workshop-table");
        workshopTable.setLocalTranslation(82.5f, 14f, 3.25f);
        workshopTable.setShadowMode(RenderQueue.ShadowMode.Receive);
        root.attachChild(workshopTable);
        tables.add(workshopTable);
        tableColliders.put(workshopTable, false);
        Spatial observatoryTable = prototype.clone(true);
        observatoryTable.setName("observatory-table");
        observatoryTable.setLocalTranslation(-63f, 14f, 4f);
        observatoryTable.setShadowMode(RenderQueue.ShadowMode.Receive);
        root.attachChild(observatoryTable);
        tables.add(observatoryTable);
        tableColliders.put(observatoryTable, false);
        refresh(support);
    }

    void installBaskets(Spatial prototype, Predicate<Vector3f> support) {
        for (int i = 0; i < 2; i++) {
            Spatial basket = prototype.clone(false);
            basket.setName("market-basket");
            basket.setLocalTranslation(10.0f + i * .65f, 15f, -21.75f);
            basket.rotate(0, i * .35f, 0);
            basket.setShadowMode(RenderQueue.ShadowMode.Receive);
            root.attachChild(basket);
            baskets.add(basket);
        }
        refresh(support);
    }

    void installFerns(Spatial prototype, Predicate<Vector3f> support) {
        if (!(prototype instanceof Node)) throw new IllegalArgumentException("Fern scene must be a node");
        Node scene = (Node) prototype;
        String[] varieties = { "fern_02_a", "fern_02_b", "fern_02_c", "fern_02_d" };
        int i = 0;
        for (int[] center : new int[][] { { 22, 0 }, { -25, -24 }, { 0, 24 }, { 48, 25 } }) {
            for (float[] position : new float[][] { { 6.25f, -3.25f }, { 10.25f, 2.75f } }) {
                Spatial source = scene.getChild(varieties[i % varieties.length]);
                if (source == null) throw new IllegalArgumentException("Missing fern variety");
                Spatial plant = source.clone(true);
                plant.setName("decorative-fern");
                plant.setLocalTranslation(center[0] + position[0], 14f, center[1] + position[1]);
                plant.rotate(0, i * FastMath.HALF_PI, 0);
                plant.setLocalScale(1.4f + (i % 3) * .2f);
                plant.setShadowMode(RenderQueue.ShadowMode.Off);
                root.attachChild(plant);
                plants.add(plant);
                i++;
            }
        }
        refresh(support);
    }

    void install(Spatial prototype, Predicate<Vector3f> support) {
        for (int[] center : new int[][] { { 22, 0 }, { -25, -24 }, { 0, 24 }, { 48, 25 } }) {
            Spatial crate = prototype.clone(true);
            crate.setName("decorative-crate");
            crate.setLocalTranslation(center[0] + 8.25f, 14f, center[1] + 4.25f);
            crate.rotate(0, FastMath.HALF_PI, 0);
            crate.setShadowMode(RenderQueue.ShadowMode.Receive);
            root.attachChild(crate);
            crates.add(crate);
        }
        Spatial workshopCrate = prototype.clone(true);
        workshopCrate.setName("workshop-crate");
        workshopCrate.setLocalTranslation(84.5f, 14f, 2.7f);
        workshopCrate.rotate(0, FastMath.HALF_PI, 0);
        workshopCrate.setShadowMode(RenderQueue.ShadowMode.Receive);
        root.attachChild(workshopCrate);
        crates.add(workshopCrate);
        Spatial observatoryCrate = prototype.clone(true);
        observatoryCrate.setName("observatory-crate");
        observatoryCrate.setLocalTranslation(-59.75f, 14f, 4.75f);
        observatoryCrate.rotate(0, FastMath.HALF_PI, 0);
        observatoryCrate.setShadowMode(RenderQueue.ShadowMode.Receive);
        root.attachChild(observatoryCrate);
        crates.add(observatoryCrate);
        refresh(support);
    }

    void refresh(Predicate<Vector3f> support) {
        for (Spatial table : tables) {
            Vector3f anchor = table.getLocalTranslation();
            boolean supported = expansionEnabled || !"workshop-table".equals(table.getName());
            if ("observatory-table".equals(table.getName()))
                supported = observatoryEnabled && newFurnitureClear.test(anchor);
            for (float dx : new float[] { -.48f, .48f })
                for (float dz : new float[] { -.28f, .28f })
                    supported &= support.test(anchor.add(dx, -.02f, dz));
            if (!supported || table.getLocalCullHint() == Spatial.CullHint.Always)
                tableColliders.put(table, false);
            table.setCullHint(supported ? Spatial.CullHint.Inherit : Spatial.CullHint.Always);
        }
        for (Spatial basket : baskets) {
            Vector3f anchor = basket.getLocalTranslation();
            basket.setCullHint(
                    marketEnabled && support.test(anchor.add(0, -.02f, 0)) ? Spatial.CullHint.Inherit
                                                                           : Spatial.CullHint.Always);
        }
        for (Spatial crate : crates) {
            Vector3f anchor = crate.getLocalTranslation();
            boolean enabled = expansionEnabled || !"workshop-crate".equals(crate.getName());
            if ("observatory-crate".equals(crate.getName()))
                enabled = observatoryEnabled && newFurnitureClear.test(anchor);
            crate.setCullHint(enabled && support.test(anchor.add(0, -.02f, 0)) ? Spatial.CullHint.Inherit
                                                                               : Spatial.CullHint.Always);
        }
        for (Spatial plant : plants) {
            Vector3f anchor = plant.getLocalTranslation();
            plant.setCullHint(support.test(anchor.add(0, -.02f, 0)) ? Spatial.CullHint.Inherit
                                                                    : Spatial.CullHint.Always);
        }
    }

    /**
     * Allow a player already inside newly visible furniture to exit before enabling collision.
     */
    void updateTableColliders(Vector3f player, float height) {
        for (Spatial table : tables) {
            if (table.getLocalCullHint() == Spatial.CullHint.Always) tableColliders.put(table, false);
            else if (!tableIntersects(table, player, height)) tableColliders.put(table, true);
        }
    }

    /**
     * Invalidate colliders before loading an older save with an arbitrary player position.
     */
    void resetTableColliders() {
        for (Spatial table : tables) tableColliders.put(table, false);
    }

    boolean tableCollision(Vector3f feet, float height) {
        for (Spatial table : tables)
            if (Boolean.TRUE.equals(tableColliders.get(table)) && tableIntersects(table, feet, height))
                return true;
        return false;
    }

    boolean blocksPlacement(int type, int x, int y, int z) {
        for (Spatial table : tables) {
            if (table.getLocalCullHint() == Spatial.CullHint.Always) continue;
            Vector3f p = table.getLocalTranslation();
            if (VoxelGeometry.intersectsBox(type, x, y, z, p.x - .567f, p.y, p.z - .353f, p.x + .567f,
                    p.y + .8f, p.z + .353f))
                return true;
        }
        return false;
    }

    private static boolean tableIntersects(Spatial table, Vector3f feet, float height) {
        Vector3f p = table.getLocalTranslation();
        return feet.x + PlayerDimensions.RADIUS > p.x - .567f
                && feet.x - PlayerDimensions.RADIUS < p.x + .567f
                && feet.z + PlayerDimensions.RADIUS > p.z - .353f
                && feet.z - PlayerDimensions.RADIUS < p.z + .353f && feet.y + height > p.y
                && feet.y < p.y + .8f;
    }

    void cleanup() {
        root.removeFromParent();
        crates.clear();
        plants.clear();
        baskets.clear();
        tables.clear();
        tableColliders.clear();
    }
}
