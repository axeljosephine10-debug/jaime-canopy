package com.mygame.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.jme3.math.Vector3f;
import org.junit.jupiter.api.Test;

/**
 * Verifies momentum and rope constraints independently of the renderer.
 */
class MovementPhysicsTest {
    @Test
    void releasePreservesMomentumWithoutAirInput() {
        Vector3f velocity = new Vector3f(13, 4, -2);
        MovementPhysics.steer(velocity, Vector3f.ZERO, false, false, .25f);
        assertEquals(13, velocity.x, .0001f);
        assertEquals(4, velocity.y, .0001f);
        assertEquals(-2, velocity.z, .0001f);
    }

    @Test
    void groundTractionStopsAndAirSteeringDoesNotDestroyExistingSpeed() {
        Vector3f ground = new Vector3f(12, 0, 0);
        MovementPhysics.steer(ground, Vector3f.ZERO, true, false, .25f);
        assertTrue(ground.x < 1);
        Vector3f air = new Vector3f(12, 0, 0);
        MovementPhysics.steer(air, Vector3f.UNIT_X, false, false, .25f);
        assertEquals(12, air.x, .0001f);
    }

    @Test
    void tautRopeRemovesOutwardVelocityButPreservesTangent() {
        Vector3f velocity = new Vector3f(5, 0, 3);
        MovementPhysics.constrainRope(new Vector3f(10, 0, 0), Vector3f.ZERO, 10, velocity, .001f);
        assertTrue(Math.abs(velocity.x) < .01f);
        assertEquals(3, velocity.z, .01f);
        Vector3f slack = new Vector3f(1, 0, 3);
        MovementPhysics.constrainRope(new Vector3f(2, 0, 0), Vector3f.ZERO, 10, slack, .01f);
        assertEquals(1, slack.x, .0001f);
    }

    @Test
    void correctionOnlyPullsWhenRopeIsTooLong() {
        Vector3f correction = MovementPhysics.ropeCorrection(new Vector3f(12, 0, 0), Vector3f.ZERO, 10);
        assertEquals(-2, correction.x, .0001f);
        assertEquals(Vector3f.ZERO, MovementPhysics.ropeCorrection(new Vector3f(5, 0, 0), Vector3f.ZERO, 10));
    }

    @Test
    void reelingShortensToMinimumAndAddsInwardVelocityOnlyWhenTaut() {
        assertEquals(9.6f, MovementPhysics.reelLength(10, 5, 4, .1f), .0001f);
        assertEquals(5f, MovementPhysics.reelLength(5.1f, 5, 4, .1f), .0001f);
        Vector3f velocity = new Vector3f(2, 0, 3);
        MovementPhysics.constrainRope(new Vector3f(10, 0, 0), Vector3f.ZERO, 10, velocity, .1f, 4);
        assertTrue(velocity.x < -3.8f);
        assertTrue(velocity.z > 2.8f);
        Vector3f slack = new Vector3f(0, 0, 3);
        MovementPhysics.constrainRope(new Vector3f(3, 0, 0), Vector3f.ZERO, 10, slack, .1f, 4);
        assertEquals(0f, slack.x, .0001f);
    }

    @Test
    void overheadVineCatchesAFallAndReelsStraightUp() {
        Vector3f attachment = new Vector3f(0, 0, 0);
        Vector3f anchor = new Vector3f(0, 10, 0);
        Vector3f velocity = new Vector3f(4, -15, 0);
        MovementPhysics.assistVineAttach(attachment, anchor, velocity);
        assertEquals(3.5f, velocity.y, .0001f);
        assertEquals(4f, velocity.x, .0001f);
        float length = MovementPhysics.reelLength(10, 1.5f, 5.5f, .1f);
        MovementPhysics.constrainRope(attachment, anchor, length, velocity, .1f, 5.5f);
        assertTrue(velocity.y >= 5.4f);
        assertTrue(velocity.x > 3.9f);
        assertEquals(1.5f, MovementPhysics.reelLength(1.6f, 1.5f, 5.5f, .1f), .0001f);
    }

    @Test
    void attachDoesNotBoostWhenAnchorIsBelowOrAlreadyMovingUpFast() {
        Vector3f falling = new Vector3f(2, -3, 0);
        MovementPhysics.assistVineAttach(Vector3f.ZERO, new Vector3f(3, -1, 0), falling);
        assertEquals(new Vector3f(2, -3, 0), falling);
        Vector3f rising = new Vector3f(0, 9, 0);
        MovementPhysics.assistVineAttach(Vector3f.ZERO, new Vector3f(0, 10, 0), rising);
        assertEquals(9, rising.y, .0001f);
    }

    @Test
    void automaticReelRaisesFallingPlayerBelowAnchorWithoutMovementInput() {
        Vector3f anchor = new Vector3f(0, 10, 0), attachment = new Vector3f();
        Vector3f velocity = new Vector3f(0, -12, 0);
        float length = attachment.distance(anchor), minimum = 1.5f, dt = .025f;
        MovementPhysics.assistVineAttach(attachment, anchor, velocity);
        for (int i = 0; i < 120; i++) {
            velocity.y -= 20 * dt;
            float next = MovementPhysics.reelLength(length, minimum, 5.5f, dt);
            MovementPhysics.constrainRope(attachment, anchor, next, velocity, dt, (length - next) / dt);
            length = next;
            attachment.addLocal(velocity.mult(dt));
            attachment.addLocal(MovementPhysics.ropeCorrection(attachment, anchor, length));
        }
        assertTrue(attachment.y > 8, "did not reel upward: " + attachment);
        assertTrue(attachment.y <= 10, "passed through the anchor: " + attachment);
    }

}
