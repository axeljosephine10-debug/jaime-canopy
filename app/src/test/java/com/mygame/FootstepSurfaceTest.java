package com.mygame;

import com.mygame.terrain.WorldState;
import com.mygame.terrain.Cell;
import com.mygame.terrain.VoxelGeometry;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.jme3.math.Vector3f;
import org.junit.jupiter.api.Test;

class FootstepSurfaceTest {
    @Test
    void usesClosestOccupiedSurfaceIncludingPartialBlocks() {
        WorldState world = new WorldState();
        Cell upper = new Cell(200, 27, 200);
        Cell lower = new Cell(200, 26, 200);
        Vector3f feet = new Vector3f(100.25f, 14.01f, 100.25f);
        assertEquals(0, AudioState.surfaceAt(world, feet));
        world.blocks().put(lower, 3);
        assertEquals(3, AudioState.surfaceAt(world, feet));
        world.blocks().put(upper, 1);
        assertEquals(1, AudioState.surfaceAt(world, feet));
        world.blocks().put(upper, VoxelGeometry.THATCH_SLAB);
        assertEquals(VoxelGeometry.THATCH_SLAB, AudioState.surfaceAt(world, feet));
    }
}
