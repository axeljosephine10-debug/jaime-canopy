package com.mygame;

import com.mygame.terrain.VoxelGeometry;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.math.Quaternion;
import com.jme3.math.Vector3f;
import org.junit.jupiter.api.Test;

class DynamicLanternPhysicsTest {
    @Test
    void bodyLandsOnEditableCubeThenFallsWhenItIsRemoved() {
        boolean[] floor = { true };
        DynamicLanternPhysics physics = new DynamicLanternPhysics(
                (x, y, z) -> floor[0] && y == 0 && Math.abs(x) <= 2 && Math.abs(z) <= 2 ? 1 : 0);
        physics.add(1, new Vector3f(.25f, 2f, .25f), new Quaternion(), new Vector3f(), new Vector3f());
        for (int i = 0; i < 360; i++) physics.update(1f / 120f, new Vector3f(20, 20, 20));
        float supported = physics.body(1).getPhysicsLocation().y;
        assertTrue(supported > .74f && supported < .86f, "cube landing: " + supported);
        floor[0] = false;
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) physics.terrainChanged(x, 0, z);
        for (int i = 0; i < 120; i++) physics.update(1f / 120f, new Vector3f(20, 20, 20));
        assertTrue(physics.body(1).getPhysicsLocation().y < -1f);
        physics.cleanup();
    }

    @Test
    void bodyLandsOnHalfSlabAtItsActualHeight() {
        DynamicLanternPhysics physics = new DynamicLanternPhysics(
                (x, y, z) -> y == 0 && Math.abs(x) <= 2 && Math.abs(z) <= 2 ? VoxelGeometry.WOOD_SLAB : 0);
        physics.add(1, new Vector3f(.25f, 2f, .25f), new Quaternion(), new Vector3f(), new Vector3f());
        for (int i = 0; i < 360; i++) physics.update(1f / 120f, new Vector3f(20, 20, 20));
        float supported = physics.body(1).getPhysicsLocation().y;
        assertTrue(supported > .49f && supported < .61f, "slab landing: " + supported);
        physics.cleanup();
    }

    @Test
    void movingPlayerPushesALanternWithoutMovingThePlayer() {
        DynamicLanternPhysics physics = new DynamicLanternPhysics(
                (x, y, z) -> y == 0 && Math.abs(x) <= 6 && Math.abs(z) <= 6 ? 1 : 0);
        physics.add(1, new Vector3f(.25f, .8f, .25f), new Quaternion(), new Vector3f(), new Vector3f());
        for (int i = 0; i < 180; i++) physics.update(1f / 120f, new Vector3f(-2, .5f, .25f));
        float initialX = physics.body(1).getPhysicsLocation().x;
        for (int i = 0; i < 240; i++) {
            float x = -2f + 2.4f * i / 239f;
            physics.update(1f / 120f, new Vector3f(x, .5f, .25f));
        }
        assertTrue(physics.body(1).getPhysicsLocation().x > initialX + .1f, "player did not push lantern");
        physics.cleanup();
    }

    @Test
    void fallingBodyLoadsNearbyFloorBeforeReachingIt() {
        DynamicLanternPhysics physics = new DynamicLanternPhysics(
                (x, y, z) -> y == 0 && Math.abs(x) <= 4 && Math.abs(z) <= 4 ? 1 : 0);
        physics.add(1, new Vector3f(.25f, 6f, .25f), new Quaternion(), new Vector3f(), new Vector3f());
        for (int i = 0; i < 80; i++) physics.update(.05f, new Vector3f(20, 20, 20));
        float height = physics.body(1).getPhysicsLocation().y;
        assertTrue(height > .65f && height < .95f, "fast landing: " + height);
        physics.cleanup();
    }

    @Test
    void allRampOrientationsCatchAFallingLantern() {
        for (int type = VoxelGeometry.WOOD_RAMP; type < VoxelGeometry.WOOD_RAMP + 4; type++) {
            final int rampType = type;
            DynamicLanternPhysics physics = new DynamicLanternPhysics(
                    (x, y, z) -> x == 0 && y == 0 && z == 0 ? rampType : 0);
            float x = type == VoxelGeometry.WOOD_RAMP + 1 ? .10f
                                                          : type == VoxelGeometry.WOOD_RAMP + 3 ? .40f : .25f;
            float z = type == VoxelGeometry.WOOD_RAMP ? .10f
                                                      : type == VoxelGeometry.WOOD_RAMP + 2 ? .40f : .25f;
            physics.add(1, new Vector3f(x, 2f, z), new Quaternion(), new Vector3f(), new Vector3f());
            for (int i = 0; i < 50; i++) physics.update(1f / 120f, new Vector3f(20, 20, 20));
            float height = physics.body(1).getPhysicsLocation().y;
            assertTrue(height > .6f, "ramp " + type + " did not catch lantern: " + height);
            physics.cleanup();
        }
    }

    @Test
    void repeatedImpulsesRemainWithinTheLocalCollisionBudget() {
        DynamicLanternPhysics physics = new DynamicLanternPhysics((x, y, z) -> 0);
        Vector3f center = new Vector3f(0, 3, 0);
        physics.add(1, center, new Quaternion(), new Vector3f(), new Vector3f());
        for (int i = 0; i < 50; i++) physics.impulse(1, new Vector3f(100, 0, 0), new Vector3f(0, 3.2f, 0));
        assertTrue(physics.body(1).getLinearVelocity().length() <= 20.001f);
        assertTrue(physics.body(1).getAngularVelocity().length() <= 30.001f);
        physics.cleanup();
    }
}
