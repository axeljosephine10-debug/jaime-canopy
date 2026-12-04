package com.mygame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.math.Vector3f;
import org.junit.jupiter.api.Test;

class HornetTerritoryTest {
    @Test
    void patrolsLocallyThenChasesAndReturnsAfterTimeout() {
        Vector3f home = new Vector3f(20, 17, -10);
        HornetTerritory territory = new HornetTerritory(home);
        Vector3f far = home.add(30, 0, 0);
        Vector3f first = territory.target(home, far, .1f);
        Vector3f second = territory.target(home, far, 2f);
        assertEquals(HornetTerritory.Mode.PATROL, territory.mode());
        assertTrue(first.distance(home) < 2.1f);
        assertTrue(first.distance(second) > .1f);
        Vector3f player = home.add(5, 0, 0);
        assertEquals(player, territory.target(home, player, .1f));
        assertTrue(territory.attacking());
        Vector3f outsideHome = home.add(7, 0, 0);
        assertEquals(home, territory.target(outsideHome, player, 12.1f));
        assertEquals(HornetTerritory.Mode.RETURN, territory.mode());
        assertFalse(territory.attacking());
        territory.target(home, player, .1f);
        assertEquals(HornetTerritory.Mode.PATROL, territory.mode());
        territory.target(home, player, 2.9f);
        assertEquals(HornetTerritory.Mode.PATROL, territory.mode());
        territory.target(home, player, .2f);
        assertEquals(HornetTerritory.Mode.CHASE, territory.mode());
    }

    @Test
    void leavingTerritoryForcesReturnAndPreventsInstantReacquisition() {
        Vector3f home = new Vector3f();
        HornetTerritory territory = new HornetTerritory(home);
        territory.target(home, new Vector3f(4, 0, 0), .1f);
        assertTrue(territory.attacking());
        Vector3f enemy = new Vector3f(8, 0, 0);
        assertEquals(home, territory.target(enemy, new Vector3f(15, 0, 0), .1f));
        assertEquals(HornetTerritory.Mode.RETURN, territory.mode());
        territory.target(enemy, new Vector3f(7, 0, 0), 1f);
        assertEquals(HornetTerritory.Mode.RETURN, territory.mode());
        territory.target(home, new Vector3f(1, 0, 0), .1f);
        assertEquals(HornetTerritory.Mode.PATROL, territory.mode());
    }
}
