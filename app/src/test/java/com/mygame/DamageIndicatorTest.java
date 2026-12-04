package com.mygame;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.jme3.math.Vector2f;
import com.jme3.math.Vector3f;
import org.junit.jupiter.api.Test;

class DamageIndicatorTest {
    @Test
    void bearingTracksCameraHeadingAndIgnoresHeight() {
        Vector3f eye = new Vector3f(2, 8, 3);
        assertBearing(0, 1, eye, Vector3f.UNIT_Z, new Vector3f(2, 90, 8));
        assertBearing(1, 0, eye, Vector3f.UNIT_Z, new Vector3f(7, 0, 3));
        assertBearing(0, -1, eye, Vector3f.UNIT_Z, new Vector3f(2, 8, -2));
        assertBearing(-1, 0, eye, Vector3f.UNIT_Z, new Vector3f(-3, 8, 3));
        assertBearing(0, 1, eye, new Vector3f(1, .7f, 0), new Vector3f(7, 0, 3));
        assertBearing(0, 1, eye, Vector3f.UNIT_Z, eye);
    }

    private static void assertBearing(float x, float y, Vector3f eye, Vector3f forward, Vector3f source) {
        Vector2f result = DamageIndicator.direction(eye, forward, source);
        assertEquals(x, result.x, .0001f);
        assertEquals(y, result.y, .0001f);
    }
}
