package com.mygame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import com.jme3.math.Vector3f;
import org.junit.jupiter.api.Test;

/**
 * Tests collision order and high-speed movement between simulation frames.
 */
class ProjectileSweepTest {
    @Test
    void thinWallBlocksAnEnemyBehindItEvenWhenEndpointIsPastBoth() {
        String hit = ProjectileSweep.firstHit(Vector3f.ZERO, new Vector3f(2, 0, 0), point -> {
            if (point.x >= .5f && point.x < .75f) return "wall";
            if (point.x >= 1.2f && point.x < 1.4f) return "enemy";
            return null;
        });
        assertEquals("wall", hit);
    }

    @Test
    void detectsAnEnemyCrossedBetweenFramesAndInitialObstacles() {
        assertEquals("enemy", ProjectileSweep.firstHit(Vector3f.ZERO, new Vector3f(2, 0, 0),
                point -> point.x >= .8f && point.x < 1f ? "enemy" : null));
        assertEquals("wall", ProjectileSweep.firstHit(Vector3f.ZERO, Vector3f.UNIT_X,
                point -> point.x < .1f ? "wall" : null));
        assertNull(ProjectileSweep.firstHit(Vector3f.ZERO, Vector3f.ZERO, point -> null));
    }
}
