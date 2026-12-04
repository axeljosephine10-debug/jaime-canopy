package com.mygame.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.math.Vector3f;
import org.junit.jupiter.api.Test;

class WorldSelectionTest {
    @Test
    void rayUsesTheActualSlabAndReturnsThePreviousEmptyCell() {
        WorldState world = new WorldState();
        Cell slab = new Cell(2, 0, 0);
        world.blocks().put(slab, VoxelGeometry.WOOD_SLAB);
        assertNull(world.traceSelection(new Vector3f(0, .4f, .25f), Vector3f.UNIT_X, 3f, .05f));
        WorldState.RaySelection hit = world.traceSelection(new Vector3f(0, .12f, .25f), Vector3f.UNIT_X, 3f,
                .05f);
        assertEquals(slab, hit.target);
        assertEquals(new Cell(1, 0, 0), hit.previous);
    }

    @Test
    void pointOccupancyTracksAnExposedAndConnectedBeveledCorner() {
        WorldState world = new WorldState();
        world.blocks().put(new Cell(200, 100, 200), 1);
        Vector3f corner = new Vector3f(100.02f, 50.25f, 100.02f);
        assertFalse(world.isSolidAt(corner));
        world.blocks().put(new Cell(199, 100, 200), 1);
        assertTrue(world.isSolidAt(corner));
    }
}
