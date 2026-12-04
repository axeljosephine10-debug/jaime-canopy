package com.mygame;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.app.SimpleApplication;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.shape.Box;
import org.junit.jupiter.api.Test;

class VillageDecorCollisionTest {
    @Test
    void furnitureBlocksAndSupportsPlayerOnlyWhilePresentAndArmed() {
        SimpleApplication app = new SimpleApplication() {
            @Override
            public void simpleInitApp() {
            }
        };
        VillageDecor decor = new VillageDecor(app);
        decor.installTables(new Geometry("table", new Box(.5f, .4f, .35f)), p -> true);
        Vector3f inside = new Vector3f(29.5f, 14f, 2.25f);
        Vector3f outside = new Vector3f(27f, 14f, 0f);
        decor.updateTableColliders(outside, 1.65f);
        assertTrue(decor.tableCollision(inside, 1.65f));
        assertFalse(decor.tableCollision(new Vector3f(29.5f, 14.81f, 2.25f), 1.65f));
        assertTrue(decor.tableCollision(new Vector3f(29.5f, 14.79f, 2.25f), 1.65f));
        decor.refresh(p -> false);
        assertFalse(decor.tableCollision(inside, 1.65f));
        decor.refresh(p -> true);
        decor.updateTableColliders(inside, 1.65f);
        assertFalse(decor.tableCollision(inside, 1.65f));
        decor.updateTableColliders(outside, 1.65f);
        assertTrue(decor.tableCollision(inside, 1.65f));
        decor.resetTableColliders();
        decor.updateTableColliders(inside, 1.65f);
        assertFalse(decor.tableCollision(inside, 1.65f));
        decor.cleanup();
    }

    @Test
    void expandedWorkshopFurnitureFollowsVersionAndSupport() {
        SimpleApplication app = new SimpleApplication() {
            @Override
            public void simpleInitApp() {
            }
        };
        VillageDecor decor = new VillageDecor(app);
        decor.installTables(new Geometry("table", new Box(.5f, .4f, .35f)), p -> true);
        Vector3f workshop = new Vector3f(82.5f, 14f, 3.25f);
        decor.updateTableColliders(new Vector3f(80, 14, 0), 1.65f);
        assertFalse(decor.tableCollision(workshop, 1.65f));
        decor.setExpansionEnabled(true);
        decor.refresh(p -> true);
        decor.updateTableColliders(new Vector3f(80, 14, 0), 1.65f);
        assertTrue(decor.tableCollision(workshop, 1.65f));
        decor.refresh(p -> p.x < 81);
        assertFalse(decor.tableCollision(workshop, 1.65f));
        decor.refresh(p -> true);
        decor.updateTableColliders(workshop, 1.65f);
        assertFalse(decor.tableCollision(workshop, 1.65f));
        decor.updateTableColliders(new Vector3f(80, 14, 0), 1.65f);
        assertTrue(decor.tableCollision(workshop, 1.65f));
        decor.setExpansionEnabled(false);
        decor.refresh(p -> true);
        assertFalse(decor.tableCollision(workshop, 1.65f));
        decor.cleanup();
    }

    @Test
    void visibleTableBlocksConstructionEvenBeforePlayerColliderArms() {
        SimpleApplication app = new SimpleApplication() {
            @Override
            public void simpleInitApp() {
            }
        };
        VillageDecor decor = new VillageDecor(app);
        decor.installTables(new Geometry("table", new Box(.5f, .4f, .35f)), p -> true);
        assertTrue(decor.blocksPlacement(1, 59, 28, 4));
        assertFalse(decor.blocksPlacement(1, 59, 27, 4));
        assertFalse(decor.blocksPlacement(1, 54, 28, 4));
        decor.refresh(p -> false);
        assertFalse(decor.blocksPlacement(1, 59, 28, 4));
        decor.cleanup();
    }

    @Test
    void observatoryFurnitureHidesForConstructionAndDoesNotTrapPlayer() {
        SimpleApplication app = new SimpleApplication() {
            @Override
            public void simpleInitApp() {
            }
        };
        boolean[] clear = { true };
        VillageDecor decor = new VillageDecor(app, point -> clear[0]);
        decor.installTables(new Geometry("table", new Box(.5f, .4f, .35f)), point -> true);
        Vector3f inside = new Vector3f(-63, 14, 4), outside = new Vector3f(-61, 14, 0);
        decor.setObservatoryEnabled(true);
        decor.refresh(point -> true);
        decor.updateTableColliders(outside, 1.65f);
        assertTrue(decor.tableCollision(inside, 1.65f));
        clear[0] = false;
        decor.refresh(point -> true);
        assertFalse(decor.tableCollision(inside, 1.65f));
        clear[0] = true;
        decor.refresh(point -> true);
        decor.updateTableColliders(inside, 1.65f);
        assertFalse(decor.tableCollision(inside, 1.65f));
        decor.updateTableColliders(outside, 1.65f);
        assertTrue(decor.tableCollision(inside, 1.65f));
        decor.setObservatoryEnabled(false);
        decor.refresh(point -> true);
        assertFalse(decor.tableCollision(inside, 1.65f));
    }
}
