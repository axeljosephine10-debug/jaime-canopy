package com.mygame;

import static org.junit.jupiter.api.Assertions.*;

import com.jme3.math.Vector3f;
import org.junit.jupiter.api.Test;

class AmbientSkyProbeTest {
    @Test
    void rebakesAddFillWithoutMutatingOrAccumulatingInput() {
        AmbientSkyProbe probe = new AmbientSkyProbe(null, 128);
        Vector3f[] baked = { new Vector3f(1, 2, 3), new Vector3f(4, 5, 6) };
        probe.setShCoeffs(baked);
        assertEquals(new Vector3f(2, 3, 4), probe.getShCoeffs()[0]);
        assertEquals(new Vector3f(4, 5, 6), probe.getShCoeffs()[1]);
        assertEquals(new Vector3f(1, 2, 3), baked[0]);
        probe.setShCoeffs(baked);
        assertEquals(new Vector3f(2, 3, 4), probe.getShCoeffs()[0]);
    }

    @Test
    void nightProbeReducesDirectionalSkyAndAddsOnlyTheRequestedFill() {
        AmbientSkyProbe probe = new AmbientSkyProbe(null, 128, .38f, .55f);
        Vector3f[] baked = { new Vector3f(1, 2, 3), new Vector3f(4, 5, 6) };
        probe.setShCoeffs(baked);
        assertEquals(.93f, probe.getShCoeffs()[0].x, .0001f);
        assertEquals(1.48f, probe.getShCoeffs()[0].y, .0001f);
        assertEquals(2.2f, probe.getShCoeffs()[1].x, .0001f);
        assertEquals(new Vector3f(1, 2, 3), baked[0]);
    }
}
