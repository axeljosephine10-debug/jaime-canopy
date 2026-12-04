package com.mygame.player;

import com.jme3.math.Vector3f;

/**
 * Stateless movement rules. Positions and velocities are owned by the caller.
 */
public final class MovementPhysics {
    private static final float WALK_SPEED = 6f;
    private static final float AIR_SPEED = 9f;
    private static final float AIR_ACCELERATION = 8f;

    private MovementPhysics() {
    }

    /**
     * Apply ground traction or limited air steering without erasing airborne momentum.
     */
    public static void steer(Vector3f velocity, Vector3f wish, boolean grounded, boolean tethered, float dt) {
        if (grounded && !tethered) {
            float blend = 1f - (float) Math.exp(-10f * dt);
            velocity.x += (wish.x * WALK_SPEED - velocity.x) * blend;
            velocity.z += (wish.z * WALK_SPEED - velocity.z) * blend;
            return;
        }
        if (wish.lengthSquared() < 0.0001f) return;
        float along = velocity.x * wish.x + velocity.z * wish.z;
        float desired = Math.max(0f, AIR_SPEED - along);
        float acceleration = Math.min(desired, AIR_ACCELERATION * dt);
        velocity.x += wish.x * acceleration;
        velocity.z += wish.z * acceleration;
    }

    /**
     * Remove velocity that would stretch a taut rope while preserving tangent momentum.
     */
    static void constrainRope(Vector3f attachment, Vector3f anchor, float length, Vector3f velocity,
            float dt) {
        constrainRope(attachment, anchor, length, velocity, dt, 0f);
    }

    /**
     * Keep a taut rope within its length while reeling inward at the requested speed.
     */
    public static void constrainRope(Vector3f attachment, Vector3f anchor, float length, Vector3f velocity,
            float dt, float reelSpeed) {
        Vector3f predicted = attachment.add(velocity.mult(dt)).subtractLocal(anchor);
        float distance = predicted.length();
        if (distance <= length || distance < 0.0001f) return;
        predicted.divideLocal(distance);
        float outward = velocity.dot(predicted);
        float inwardTarget = -Math.max(0, reelSpeed);
        if (outward > inwardTarget) velocity.subtractLocal(predicted.mult(outward - inwardTarget));
    }

    /**
     * Shorten only while the player actively moves toward the anchor.
     */
    public static float reelLength(float length, float minimum, float speed, float dt) {
        return Math.max(minimum, length - Math.max(0, speed) * Math.max(0, dt));
    }

    /**
     * Give an overhead attachment a forgiving lift without destroying existing momentum.
     */
    public static void assistVineAttach(Vector3f attachment, Vector3f anchor, Vector3f velocity) {
        Vector3f direction = anchor.subtract(attachment);
        if (direction.y <= .5f || direction.lengthSquared() < .0001f) return;
        direction.normalizeLocal();
        velocity.x += direction.x * 2f;
        velocity.z += direction.z * 2f;
        velocity.y = Math.max(velocity.y, 3.5f);
    }

    /**
     * Return the shortest correction toward the rope sphere, or zero when slack.
     */
    public static Vector3f ropeCorrection(Vector3f attachment, Vector3f anchor, float length) {
        Vector3f radial = attachment.subtract(anchor);
        float distance = radial.length();
        if (distance <= length || distance < 0.0001f) return new Vector3f();
        return radial.multLocal((length - distance) / distance);
    }
}
