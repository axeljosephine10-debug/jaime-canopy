package com.mygame;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class FootstepCadenceTest {
    @Test
    void stepsFollowGroundDistanceAndStopInAirOrWhenIdle() {
        FootstepCadence cadence = new FootstepCadence();
        assertFalse(cadence.advance(.7f, true, true));
        assertTrue(cadence.advance(.7f, true, true));
        assertFalse(cadence.advance(2, false, true));
        assertFalse(cadence.advance(.7f, true, true));
        assertFalse(cadence.advance(0, true, false));
        assertFalse(cadence.advance(.7f, true, true));
        assertTrue(cadence.advance(.7f, true, true));
        cadence.reset();
        assertFalse(cadence.advance(.7f, true, true));
    }
}
