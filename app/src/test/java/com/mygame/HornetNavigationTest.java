package com.mygame;

import static org.junit.jupiter.api.Assertions.*;

import com.jme3.math.Vector3f;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

class HornetNavigationTest {
    @Test
    void pursuesTargetInOpenAir() {
        HornetNavigation nav = new HornetNavigation();
        Vector3f moved = nav.next(new Vector3f(), new Vector3f(5, 0, 0), 3f, .05f, p -> false, 1);
        assertEquals(.15f, moved.x, .0001f);
        assertEquals(0f, moved.z, .0001f);
    }

    @Test
    void fliesAroundWallWithoutEnteringIt() {
        HornetNavigation nav = new HornetNavigation();
        Predicate<Vector3f> wall = p -> p.x >= 1 && p.x <= 1.5f && Math.abs(p.z) < 1f && Math.abs(p.y) < 2f;
        Vector3f at = new Vector3f(), target = new Vector3f(4, 0, 0);
        float furthestSide = 0;
        for (int i = 0; i < 180; i++) {
            at = nav.next(at, target, 3f, .05f, wall, 1);
            assertFalse(wall.test(at), "entered wall at " + at);
            furthestSide = Math.max(furthestSide, Math.abs(at.z));
        }
        assertTrue(furthestSide >= 1f, "did not steer around wall");
        assertTrue(at.distance(target) < 1f, "did not reach target: " + at);
    }

    @Test
    void escapesWideWallAndOpenUWithoutCrossingObstacles() {
        Predicate<Vector3f> wall = p -> p.x >= 1 && p.x <= 1.5f && Math.abs(p.z) < 6 && Math.abs(p.y) < 3;
        Predicate<Vector3f> openU = p -> (p.x >= 1 && p.x <= 1.5f && Math.abs(p.z) < 3 && Math.abs(p.y) < 3)
                || (p.z >= 2.5f && p.z <= 3 && p.x >= -3 && p.x <= 1.5f && Math.abs(p.y) < 3)
                || (p.z <= -2.5f && p.z >= -3 && p.x >= -3 && p.x <= 1.5f && Math.abs(p.y) < 3);
        for (Predicate<Vector3f> obstacle : java.util.Arrays.asList(wall, openU)) {
            HornetNavigation nav = new HornetNavigation();
            Vector3f at = new Vector3f(), target = new Vector3f(5, 0, 0);
            for (int i = 0; i < 800 && at.distance(target) > .3f; i++) {
                Vector3f next = nav.next(at, target, 3f, .05f, obstacle, 1);
                Vector3f delta = next.subtract(at);
                for (int sample = 1; sample <= 10; sample++)
                    assertFalse(obstacle.test(at.add(delta.mult(sample / 10f))), "crossed obstacle");
                at = next;
            }
            assertTrue(at.distance(target) < .3f, "failed to route around obstacle: " + at);
        }
    }

    @Test
    void reroutesWhenVoxelsChangeDuringFlight() {
        Predicate<Vector3f> first = p -> p.x >= 1 && p.x <= 1.5f && Math.abs(p.z) < 6 && Math.abs(p.y) < 3;
        Predicate<Vector3f> changed = p -> first.test(p)
                || (p.x >= 3.5f && p.x <= 4 && Math.abs(p.z) < 6 && Math.abs(p.y) < 5);
        HornetNavigation nav = new HornetNavigation();
        Vector3f at = new Vector3f(), target = new Vector3f(6, 0, 0);
        boolean changedWorld = false;
        for (int i = 0; i < 1800 && at.distance(target) > .3f; i++) {
            if (at.x > 2 && !changed.test(at)) changedWorld = true;
            Predicate<Vector3f> obstacles = changedWorld ? changed : first;
            Vector3f next = nav.next(at, target, 3f, .05f, obstacles, 1);
            Vector3f delta = next.subtract(at);
            for (int sample = 1; sample <= 10; sample++)
                assertFalse(obstacles.test(at.add(delta.mult(sample / 10f))), "crossed changed voxel");
            at = next;
        }
        assertTrue(changedWorld, "fixture did not change world");
        assertTrue(at.distance(target) < .3f, "failed to reroute: " + at);
    }

    @Test
    void pathSearchHasAFrameBudgetAndStopsWhenEnclosed() {
        FlightPathSearch search = new FlightPathSearch(new Vector3f(), new Vector3f(5, 0, 0));
        int[] checks = { 0 };
        Predicate<Vector3f> enclosed = p -> {
            checks[0]++;
            return p.lengthSquared() > .36f;
        };
        assertTrue(search.advance(8, enclosed));
        assertNull(search.result());
        assertTrue(checks[0] <= 240, "search exceeded work budget");
    }

    @Test
    void sweepDoesNotTunnelThroughThinObstacleOnLargeStep() {
        HornetNavigation nav = new HornetNavigation();
        Predicate<Vector3f> wall = p -> p.x >= .6f && p.x <= .9f;
        Vector3f at = nav.next(new Vector3f(), new Vector3f(5, 0, 0), 20f, .1f, wall, 1);
        assertTrue(at.x < .6f, "crossed wall: " + at);
    }
}
