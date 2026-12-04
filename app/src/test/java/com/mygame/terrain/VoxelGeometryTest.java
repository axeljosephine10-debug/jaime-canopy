package com.mygame.terrain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.jme3.math.Vector3f;
import org.junit.jupiter.api.Test;

/**
 * Test occupied volume for the half-height buildable shape.
 */
class VoxelGeometryTest {
    @Test
    void slabHasEmptyUpperHalfForAimAndMovement() {
        int slab = VoxelGeometry.WOOD_SLAB;
        assertTrue(VoxelGeometry.contains(slab, 0, 0, 0, new Vector3f(.1f, .24f, .1f)));
        assertFalse(VoxelGeometry.contains(slab, 0, 0, 0, new Vector3f(.1f, .26f, .1f)));
        assertTrue(VoxelGeometry.intersects(slab, 0, 0, 0, new Vector3f(.25f, .24f, .25f), 1.65f));
        assertFalse(VoxelGeometry.intersects(slab, 0, 0, 0, new Vector3f(.25f, .25f, .25f), 1.65f));
        assertTrue(VoxelGeometry.intersects(1, 0, 0, 0, new Vector3f(.25f, .25f, .25f), 1.65f));
    }

    @Test
    void craftedSlabsUseHalfHeightForMovementAndTargeting() {
        for (int slab : new int[] { VoxelGeometry.PALE_PLANK_SLAB, VoxelGeometry.THATCH_SLAB }) {
            assertTrue(VoxelGeometry.partial(slab));
            assertTrue(VoxelGeometry.contains(slab, 0, 0, 0, new Vector3f(.1f, .24f, .1f)));
            assertFalse(VoxelGeometry.contains(slab, 0, 0, 0, new Vector3f(.1f, .26f, .1f)));
            assertFalse(VoxelGeometry.intersects(slab, 0, 0, 0, new Vector3f(.25f, .25f, .25f), 1.65f));
        }
    }

    @Test
    void slabAtNegativeHeightHasCorrectWorldBounds() {
        assertTrue(VoxelGeometry.contains(VoxelGeometry.WOOD_SLAB, 0, -1, 0, new Vector3f(.1f, -.3f, .1f)));
        assertFalse(VoxelGeometry.contains(VoxelGeometry.WOOD_SLAB, 0, -1, 0, new Vector3f(.1f, -.2f, .1f)));
    }

    @Test
    void flyingEnemyVolumeMatchesBlockAndSlabPlacement() {
        Vector3f above = new Vector3f(.25f, .58f, .25f);
        assertTrue(VoxelGeometry.intersectsHornet(1, 0, 0, 0, above));
        assertFalse(VoxelGeometry.intersectsHornet(VoxelGeometry.WOOD_SLAB, 0, 0, 0, above));
        assertTrue(VoxelGeometry.intersectsHornet(VoxelGeometry.WOOD_RAMP, 0, 0, 0, above));
        assertFalse(VoxelGeometry.intersectsHornet(0, 0, 0, 0, above));
        assertFalse(VoxelGeometry.intersectsHornet(1, 5, 0, 0, above));
        assertTrue(VoxelGeometry.intersectsHornet(1, -1, 0, -1, new Vector3f(-.25f, .3f, -.25f)));
    }

    @Test
    void rampsMatchSlopingVolumeInAllFourDirections() {
        for (int facing = 0; facing < 4; facing++) {
            int type = VoxelGeometry.WOOD_RAMP + facing;
            Vector3f high = facing == 0 ? new Vector3f(.25f, .35f, .1f) : facing == 1 ? new Vector3f(.1f,
                    .35f, .25f) : facing == 2 ? new Vector3f(.25f, .35f, .4f) : new Vector3f(.4f, .35f, .25f);
            Vector3f low = new Vector3f(.5f - high.x, high.y, .5f - high.z);
            assertTrue(VoxelGeometry.contains(type, 0, 0, 0, high));
            assertFalse(VoxelGeometry.contains(type, 0, 0, 0, low));
        }
    }

    @Test
    void boxOverlapRespectsSlabsRampsAndTouchingFaces() {
        assertFalse(VoxelGeometry.intersectsBox(1, 0, 0, 0, 0, .5f, 0, .5f, 1, .5f));
        assertFalse(VoxelGeometry.intersectsBox(1, 0, 0, 0, .5f, 0, 0, 1, 1, .5f));
        assertFalse(VoxelGeometry.intersectsBox(VoxelGeometry.WOOD_SLAB, 0, 0, 0, 0, .25f, 0, .5f, 1, .5f));
        assertTrue(VoxelGeometry.intersectsBox(1, 0, 0, 0, 0, .25f, 0, .5f, 1, .5f));
        for (int facing = 0; facing < 4; facing++) {
            int type = VoxelGeometry.WOOD_RAMP + facing;
            float x = facing == 1 ? .4f : facing == 3 ? 0f : .2f;
            float z = facing == 0 ? .4f : facing == 2 ? 0f : .2f;
            assertFalse(VoxelGeometry.intersectsBox(type, 0, 0, 0, x, .2f, z, x + .1f, .4f, z + .1f));
            assertTrue(VoxelGeometry.intersectsBox(type, 0, 0, 0, x, .01f, z, x + .1f, .4f, z + .1f));
        }
    }
}
