package com.mygame.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;
import org.junit.jupiter.api.Test;

class FirstPersonLookTest {
    @Test
    void rightAndUpRotateWithoutRollingOrMoving() {
        Vector3f start = Vector3f.UNIT_Z;
        Vector3f right = FirstPersonLook.rotate(start, .2f, 0f);
        Vector3f up = FirstPersonLook.rotate(start, 0f, .2f);
        assertTrue(right.x < 0f);
        assertEquals(0f, right.y, .0001f);
        assertTrue(up.y > 0f);
        assertEquals(1f, right.length(), .0001f);
        assertEquals(1f, up.length(), .0001f);
    }

    @Test
    void pitchIsClampedAndSavedDirectionIsPreserved() {
        Vector3f initial = new Vector3f(.4f, .3f, .8660254f).normalizeLocal();
        assertTrue(FirstPersonLook.rotate(initial, 0, 0).distance(initial) < .001f);
        assertEquals(FastMath.sin(85 * FastMath.DEG_TO_RAD), FirstPersonLook.rotate(initial, 0, 10).y,
                .0001f);
        assertEquals(-FastMath.sin(85 * FastMath.DEG_TO_RAD), FirstPersonLook.rotate(initial, 0, -10).y,
                .0001f);
    }

    @Test
    void nearPlaneCornersFitWithinCollisionVolumeAtUltrawideAspect() {
        float verticalHalf = PlayerDimensions.CAMERA_NEAR;
        float horizontalHalf = verticalHalf * (32f / 9f);
        float radialDistance = FastMath.sqrt(horizontalHalf * horizontalHalf + verticalHalf * verticalHalf
                + PlayerDimensions.CAMERA_NEAR * PlayerDimensions.CAMERA_NEAR);
        assertTrue(radialDistance < PlayerDimensions.RADIUS);
        assertTrue(PlayerDimensions.HEIGHT - PlayerDimensions.EYE_HEIGHT > radialDistance);
    }
}
