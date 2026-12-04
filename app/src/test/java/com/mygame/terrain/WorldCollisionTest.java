package com.mygame.terrain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.math.Vector3f;
import org.junit.jupiter.api.Test;

class WorldCollisionTest {
    @Test
    void playerHornetAndDecorationRespectVoxelBoundaries() {
        WorldState world = new WorldState();
        world.blocks().put(new Cell(0, 0, 0), 1);
        assertFalse(world.collidesPlayer(new Vector3f(.25f, .5f, .25f)));
        assertTrue(world.collidesPlayer(new Vector3f(.25f, .49f, .25f)));
        assertFalse(world.collidesHornet(new Vector3f(.25f, .85f, .25f)));
        assertTrue(world.collidesHornet(new Vector3f(.25f, .75f, .25f)));
        assertTrue(world.isBoxClear(new Vector3f(.25f, .5f, .25f), .1f, 1f, .1f));
        assertFalse(world.isBoxClear(new Vector3f(.25f, .49f, .25f), .1f, 1f, .1f));
    }

    @Test
    void playerCollisionUsesTheRealSlabHeight() {
        WorldState world = new WorldState();
        world.blocks().put(new Cell(0, 0, 0), VoxelGeometry.WOOD_SLAB);
        assertFalse(world.collidesPlayer(new Vector3f(.25f, .26f, .25f)));
        assertTrue(world.collidesPlayer(new Vector3f(.25f, .24f, .25f)));
    }
}
