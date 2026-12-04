package com.mygame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.system.AppSettings;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GraphicsSettingsTest {
    @TempDir
    Path directory;

    @Test
    void defaultsToCurrentSettingsAndPersistsFullscreenChoice() throws Exception {
        String old = System.getProperty("jaimecanopy.saveDir");
        System.setProperty("jaimecanopy.saveDir", directory.toString());
        try {
            Files.writeString(directory.resolve("graphics-preset.txt"), "LOW");
            GraphicsSettings settings = GraphicsSettings.load();
            assertTrue(settings.sun);
            assertFalse(settings.lantern);
            assertTrue(settings.bloom);
            assertFalse(settings.fxaa);
            assertEquals(1, settings.ambientOcclusion);
            assertFalse(settings.motionBlur);
            assertTrue(settings.vsync);
            assertEquals(1, settings.lightScattering);
            assertEquals(1, settings.shadowViewsPerFrame);
            assertEquals(256, settings.shadowMapSize);
            AppSettings display = new AppSettings(true);
            display.setFullscreen(true);
            settings.applyDisplay(display);
            assertFalse(display.isFullscreen());

            settings.fullscreen = true;
            settings.lantern = true;
            settings.motionBlur = false;
            settings.vsync = false;
            settings.ambientOcclusion = 2;
            settings.lightScattering = 2;
            settings.shadowViewsPerFrame = 4;
            settings.shadowMapSize = 1024;
            settings.save();
            GraphicsSettings loaded = GraphicsSettings.load();
            assertTrue(loaded.lantern);
            assertFalse(loaded.motionBlur);
            assertEquals(2, loaded.ambientOcclusion);
            assertEquals(2, loaded.lightScattering);
            assertEquals(4, loaded.shadowViewsPerFrame);
            assertEquals(1024, loaded.shadowMapSize);
            loaded.applyDisplay(display);
            assertTrue(display.isFullscreen(), "Fullscreen selection should persist");
            assertFalse(display.isVSync());
        } finally {
            if (old == null) System.clearProperty("jaimecanopy.saveDir");
            else System.setProperty("jaimecanopy.saveDir", old);
        }
    }

    @Test
    void invalidShadowAndScatteringPreferencesUseSafeDefaults() throws Exception {
        String old = System.getProperty("jaimecanopy.saveDir");
        System.setProperty("jaimecanopy.saveDir", directory.toString());
        try {
            Files.writeString(directory.resolve("graphics-settings.properties"),
                    "lightScattering=9\nshadowViewsPerFrame=0\nshadowMapSize=768\n");
            GraphicsSettings settings = GraphicsSettings.load();
            assertEquals(1, settings.lightScattering);
            assertEquals(1, settings.shadowViewsPerFrame);
            assertEquals(256, settings.shadowMapSize);
        } finally {
            if (old == null) System.clearProperty("jaimecanopy.saveDir");
            else System.setProperty("jaimecanopy.saveDir", old);
        }
    }

}
