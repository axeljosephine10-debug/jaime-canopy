package com.mygame;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.jme3.math.Vector3f;
import org.junit.jupiter.api.Test;

class HornetLocatorTest {
    @Test
    void describesHorizontalBearingAndCameraRotation() {
        Vector3f origin = new Vector3f();
        assertEquals("NEAREST  AHEAD  ~10m",
                HornetLocator.describe(origin, Vector3f.UNIT_Z, new Vector3f(0, 0, 10)));
        assertEquals("NEAREST  RIGHT  ~10m",
                HornetLocator.describe(origin, Vector3f.UNIT_Z, new Vector3f(10, 0, 0)));
        assertEquals("NEAREST  BEHIND  ~10m",
                HornetLocator.describe(origin, Vector3f.UNIT_Z, new Vector3f(0, 0, -10)));
        assertEquals("NEAREST  LEFT  ~10m",
                HornetLocator.describe(origin, Vector3f.UNIT_Z, new Vector3f(-10, 0, 0)));
        assertEquals("NEAREST  AHEAD RIGHT  ~14m",
                HornetLocator.describe(origin, Vector3f.UNIT_Z, new Vector3f(10, 0, 10)));
        assertEquals("NEAREST  BEHIND RIGHT  ~14m",
                HornetLocator.describe(origin, Vector3f.UNIT_Z, new Vector3f(10, 0, -10)));
        assertEquals("NEAREST  BEHIND LEFT  ~14m",
                HornetLocator.describe(origin, Vector3f.UNIT_Z, new Vector3f(-10, 0, -10)));
        assertEquals("NEAREST  AHEAD LEFT  ~14m",
                HornetLocator.describe(origin, Vector3f.UNIT_Z, new Vector3f(-10, 0, 10)));
        assertEquals("NEAREST  AHEAD  ~10m",
                HornetLocator.describe(origin, new Vector3f(1, .7f, 0), new Vector3f(10, 0, 0)));
    }

    @Test
    void handlesVerticalAndMissingTargets() {
        Vector3f origin = new Vector3f();
        assertEquals("", HornetLocator.describe(origin, Vector3f.UNIT_Z, null));
        assertEquals("NEAREST  HERE  ~0m", HornetLocator.describe(origin, Vector3f.UNIT_Z, origin));
        assertEquals("NEAREST  ABOVE  ~6m",
                HornetLocator.describe(origin, Vector3f.UNIT_Z, new Vector3f(0, 6, 0)));
        assertEquals("NEAREST  BELOW  ~6m",
                HornetLocator.describe(origin, Vector3f.UNIT_Z, new Vector3f(0, -6, 0)));
        assertEquals("NEAREST  AHEAD / ABOVE  ~13m",
                HornetLocator.describe(origin, Vector3f.UNIT_Z, new Vector3f(0, 5, 12)));
        assertEquals("NEAREST  AHEAD  ~10m",
                HornetLocator.describe(origin, Vector3f.UNIT_Y, new Vector3f(0, 0, 10)));
    }

    @Test
    void sectorsChangeAtHalfwayBetweenCardinalDirections() {
        Vector3f origin = new Vector3f();
        assertEquals("NEAREST  AHEAD  ~11m",
                HornetLocator.describe(origin, Vector3f.UNIT_Z, new Vector3f(3.9f, 0, 10)));
        assertEquals("NEAREST  AHEAD RIGHT  ~11m",
                HornetLocator.describe(origin, Vector3f.UNIT_Z, new Vector3f(4.3f, 0, 10)));
        assertEquals("NEAREST  AHEAD LEFT  ~11m",
                HornetLocator.describe(origin, Vector3f.UNIT_Z, new Vector3f(-4.3f, 0, 10)));
    }
}
