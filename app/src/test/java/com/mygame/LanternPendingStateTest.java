package com.mygame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.app.SimpleApplication;
import com.jme3.math.Quaternion;
import com.jme3.math.Vector3f;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class LanternPendingStateTest {
    @Test
    void loadingAndSavingBeforeAssetsFinishRetainsDetachedAndLostStates() {
        SimpleApplication app = new SimpleApplication() {
            @Override
            public void simpleInitApp() {
            }
        };
        LanternLighting lights = new LanternLighting(app, null);
        SaveData.Lantern moving = new SaveData.Lantern(2, false, new Vector3f(1, 5, 2), new Quaternion(),
                new Vector3f(0, -2, 0), new Vector3f(1, 0, 0));
        SaveData.Lantern lost = new SaveData.Lantern(8, true, null, null, null, null);
        lights.restore(Arrays.asList(moving, lost));
        assertEquals(2, lights.snapshot().size());
        assertEquals(moving.center, lights.snapshot().get(0).center);
        assertTrue(lights.snapshot().get(1).lost);
        lights.reset();
        assertTrue(lights.snapshot().isEmpty());
    }
}
