package com.mygame;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import com.jme3.light.PointLight;
import com.jme3.math.Vector3f;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/**
 * Tests the bounded point-shadow selection used while moving around the world.
 */
class LanternLightingTest {
    @Test
    void selectsOnlyClosestLightWithinTheShadowRange() {
        PointLight first = new PointLight(new Vector3f(0, 0, 0));
        PointLight second = new PointLight(new Vector3f(20, 0, 0));
        assertSame(first,
                LanternLighting.closestShadowLight(Arrays.asList(first, second), new Vector3f(3, 0, 0), 12));
        assertSame(second,
                LanternLighting.closestShadowLight(Arrays.asList(first, second), new Vector3f(18, 0, 0), 12));
        assertNull(
                LanternLighting.closestShadowLight(Arrays.asList(first, second), new Vector3f(40, 0, 0), 12));
        first.setEnabled(false);
        assertNull(
                LanternLighting.closestShadowLight(Arrays.asList(first, second), new Vector3f(3, 0, 0), 12));
        assertSame(second,
                LanternLighting.closestShadowLight(Arrays.asList(first, second), new Vector3f(10, 0, 0), 12));
    }
}
