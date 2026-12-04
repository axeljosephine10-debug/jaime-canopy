package com.mygame;

import com.mygame.terrain.WorldState;
import com.mygame.terrain.VoxelGeometry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.jme3.math.Vector3f;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Tests collision-aware movement against the actual game world representation.
 */
class MonkeyMovementTest {
    @SuppressWarnings("unchecked")
    private MonkeyGame worldWithObstacle(int obstacleType) throws Exception {
        MonkeyGame game = new MonkeyGame(new WorldState());
        Field blocksField = MonkeyGame.class.getDeclaredField("blocks");
        blocksField.setAccessible(true);
        Map<Object, Integer> blocks = (Map<Object, Integer>) blocksField.get(game);
        Class<?> cellClass = Class.forName("com.mygame.terrain.Cell");
        Constructor<?> cell = cellClass.getDeclaredConstructor(int.class, int.class, int.class);
        cell.setAccessible(true);
        blocks.put(cell.newInstance(1, 0, 0), obstacleType);
        Field posField = MonkeyGame.class.getDeclaredField("pos");
        posField.setAccessible(true);
        posField.set(game, new Vector3f(.07f, 0, .25f));
        Field velocity = MonkeyGame.class.getDeclaredField("velocity");
        velocity.setAccessible(true);
        velocity.set(game, new Vector3f(2, 0, 0));
        Field step = MonkeyGame.class.getDeclaredField("stepAssist");
        step.setAccessible(true);
        step.setBoolean(game, true);
        return game;
    }

    private Vector3f moveRight(MonkeyGame game) throws Exception {
        Method move = MonkeyGame.class.getDeclaredMethod("moveAxis", int.class, float.class);
        move.setAccessible(true);
        move.invoke(game, 0, .45f);
        Field position = MonkeyGame.class.getDeclaredField("pos");
        position.setAccessible(true);
        return (Vector3f) position.get(game);
    }

    @Test
    void walksUpHalfSlab() throws Exception {
        Vector3f position = moveRight(worldWithObstacle(VoxelGeometry.WOOD_SLAB));
        assertTrue(position.x > .4f);
        assertTrue(position.y > .25f);
    }

    @Test
    void cannotWalkThroughFullCube() throws Exception {
        Vector3f position = moveRight(worldWithObstacle(1));
        assertEquals(.07f, position.x, .0001f);
        assertEquals(0, position.y, .0001f);
    }

    @Test
    void canClimbRampFromLowSide() throws Exception {
        MonkeyGame game = worldWithObstacle(VoxelGeometry.WOOD_RAMP);
        Field posField = MonkeyGame.class.getDeclaredField("pos");
        posField.setAccessible(true);
        posField.set(game, new Vector3f(.75f, 0f, .9f));
        Method move = MonkeyGame.class.getDeclaredMethod("moveAxis", int.class, float.class);
        move.setAccessible(true);
        move.invoke(game, 2, -.6f);
        Vector3f at = (Vector3f) posField.get(game);
        assertTrue(at.z < .6f, "could not climb ramp: " + at);
        assertTrue(at.y > 0f, "did not rise above the ramp: " + at);
    }

}
