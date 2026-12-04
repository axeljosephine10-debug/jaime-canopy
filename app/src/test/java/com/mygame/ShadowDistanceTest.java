package com.mygame;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ShadowDistanceTest {
    @Test
    void directionalShadowUsesSingleWorldSnapshotWithoutFade() {
        com.jme3.shadow.DirectionalLightShadowRenderer renderer = GraphicsState
                .createSunShadows(TestAssets.ASSETS, new com.jme3.light.DirectionalLight(), true, 512);
        assertEquals(0f, renderer.getShadowZExtend());
        assertEquals(0f, renderer.getShadowZFadeLength());
        assertEquals(1, renderer.getNumShadowMaps());
        assertEquals(512, renderer.getShadowMapSize());
        assertEquals(com.jme3.shadow.EdgeFilteringMode.Bilinear, renderer.getEdgeFilteringMode());
    }

    @Test
    void optionalIntensityClampsAndRejectsInvalidValues() {
        assertEquals(.32f, GraphicsState.shadowIntensity(null, .32f));
        assertEquals(.32f, GraphicsState.shadowIntensity("NaN", .32f));
        assertEquals(.32f, GraphicsState.shadowIntensity("not-a-number", .32f));
        assertEquals(0f, GraphicsState.shadowIntensity("-5", .32f));
        assertEquals(1f, GraphicsState.shadowIntensity("7", .32f));
        assertEquals(.42f, GraphicsState.shadowIntensity(".42", .32f));
    }
}
