package com.mygame;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.jme3.light.PointLight;
import com.mygame.render.CachedPointShadowRenderer;
import org.junit.jupiter.api.Test;

/**
 * Verifies that changing shadow-map resolution preserves the selected lantern light.
 */
class LanternShadowRebindTest {
    @Test
    void preservesActiveLightWhenReplacingRenderer() {
        CachedPointShadowRenderer oldRenderer = new CachedPointShadowRenderer(TestAssets.ASSETS, 256);
        CachedPointShadowRenderer replacement = new CachedPointShadowRenderer(TestAssets.ASSETS, 512);
        try {
            PointLight selected = new PointLight();
            oldRenderer.setLight(selected);
            LanternLighting lighting = new LanternLighting(null, oldRenderer);
            lighting.replaceShadowRenderer(replacement);
            assertNull(oldRenderer.getLight());
            assertSame(selected, replacement.getLight());
        } finally {
            oldRenderer.disposeShadowMaps();
            replacement.disposeShadowMaps();
        }
    }
}
