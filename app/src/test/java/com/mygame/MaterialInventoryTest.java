package com.mygame;

import com.mygame.terrain.WorldState;
import com.mygame.terrain.VoxelGeometry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.app.SimpleApplication;
import com.jme3.asset.DesktopAssetManager;
import com.jme3.material.Material;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Box;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;

class MaterialInventoryTest {
    private static Field field(String name) throws Exception {
        Field f = MonkeyGame.class.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }

    @Test
    void distinctTreeMaterialsCanBeCollectedPlacedAndSpentSeparately() throws Exception {
        MonkeyGame game = new MonkeyGame(new WorldState());
        Method collect = MonkeyGame.class.getDeclaredMethod("collectBlock", int.class);
        Method selectedType = MonkeyGame.class.getDeclaredMethod("selectedBlockType");
        Method spend = MonkeyGame.class.getDeclaredMethod("spendSelectedBlock");
        Class<?> cellClass = Class.forName("com.mygame.terrain.Cell");
        Constructor<?> cellConstructor = cellClass.getDeclaredConstructor(int.class, int.class, int.class);
        Method canPlace = MonkeyGame.class.getDeclaredMethod("canPlace", cellClass, int.class);
        collect.setAccessible(true);
        selectedType.setAccessible(true);
        spend.setAccessible(true);
        cellConstructor.setAccessible(true);
        canPlace.setAccessible(true);
        Object cell = cellConstructor.newInstance(200, 30, 200);
        collect.invoke(game, 1);
        collect.invoke(game, 2);
        collect.invoke(game, 3);
        collect.invoke(game, 4);
        collect.invoke(game, VoxelGeometry.PALE_PLANKS);
        collect.invoke(game, VoxelGeometry.THATCH);
        assertEquals(1, field("logs").getInt(game));
        assertEquals(1, field("paleLogs").getInt(game));
        assertEquals(1, field("leaves").getInt(game));
        assertEquals(1, field("warmLeaves").getInt(game));
        assertEquals(1, field("palePlanks").getInt(game));
        assertEquals(1, field("thatch").getInt(game));
        for (int[] selection : new int[][] { { 5, 2 }, { 6, 4 }, { 7, VoxelGeometry.PALE_PLANKS },
                { 8, VoxelGeometry.THATCH } }) {
            field("selected").setInt(game, selection[0]);
            assertEquals(selection[1], selectedType.invoke(game));
            assertTrue((Boolean) canPlace.invoke(game, cell, selection[1]));
            spend.invoke(game);
            assertFalse((Boolean) canPlace.invoke(game, cell, selection[1]));
        }
        assertEquals(1, field("logs").getInt(game));
        assertEquals(1, field("leaves").getInt(game));
    }

    @Test
    void placementRejectsSolidPropsWithoutSpendingInventory() throws Exception {
        MonkeyGame game = new MonkeyGame(new WorldState());
        SimpleApplication app = new SimpleApplication() {
            @Override
            public void simpleInitApp() {
            }
        };
        VillageDecor decor = new VillageDecor(app);
        decor.installTables(new Geometry("table", new Box(.5f, .4f, .35f)), point -> true);
        Material material = new Material(new DesktopAssetManager(true), "Common/MatDefs/Misc/Unshaded.j3md");
        JungleCranes cranes = new JungleCranes(new Node(), material, material, material);
        cranes.refresh(point -> true);
        field("villageDecor").set(game, decor);
        field("jungleCranes").set(game, cranes);
        field("selected").setInt(game, 2);
        field("logs").setInt(game, 1);
        Class<?> cellClass = Class.forName("com.mygame.terrain.Cell");
        Constructor<?> cell = cellClass.getDeclaredConstructor(int.class, int.class, int.class);
        Method canPlace = MonkeyGame.class.getDeclaredMethod("canPlace", cellClass, int.class);
        cell.setAccessible(true);
        canPlace.setAccessible(true);
        assertFalse((Boolean) canPlace.invoke(game, cell.newInstance(59, 28, 4), 1));
        assertFalse((Boolean) canPlace.invoke(game, cell.newInstance(57, 28, -7), 1));
        assertEquals(1, field("logs").getInt(game));
        assertTrue((Boolean) canPlace.invoke(game, cell.newInstance(200, 30, 200), 1));
        decor.refresh(point -> false);
        cranes.refresh(point -> false);
        assertTrue((Boolean) canPlace.invoke(game, cell.newInstance(59, 28, 4), 1));
        assertTrue((Boolean) canPlace.invoke(game, cell.newInstance(57, 28, -7), 1));
        decor.cleanup();
        cranes.cleanup();
    }
}
