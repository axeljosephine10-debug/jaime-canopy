package com.mygame.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

/**
 * World-to-grid conversion must handle the negative side of an edge.
 */
class VoxelScaleTest {
    @Test
    void convertsPositionsAroundZeroAndNegativeBoundaries() {
        assertEquals(0, VoxelScale.cell(0));
        assertEquals(1, VoxelScale.cell(.5f));
        assertEquals(-1, VoxelScale.cell(-.001f));
        assertEquals(-1, VoxelScale.cell(-.5f));
        assertEquals(-2, VoxelScale.cell(-.501f));
        assertEquals(-.25f, VoxelScale.center(-1), .00001f);
        assertEquals(-.5f, VoxelScale.min(-1), .00001f);
    }
}
