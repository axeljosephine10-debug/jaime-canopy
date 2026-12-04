package com.mygame;

import com.jme3.system.AppSettings;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * User graphics preferences, independent of world saves.
 */
public final class GraphicsSettings {
    boolean sun = true, lantern, bloom = true, fxaa;
    boolean vsync = true, fullscreen;
    boolean motionBlur;
    int ambientOcclusion = 1, lightScattering = 1;
    int shadowViewsPerFrame = 1, shadowMapSize = 256;

    private GraphicsSettings() {
    }

    /**
     * Loads saved choices or their defaults; malformed values never prevent startup.
     *
     * @return the effective preferences for the current launch
     */
    public static GraphicsSettings load() {
        GraphicsSettings result = new GraphicsSettings();
        Path path = path();
        if (Files.isRegularFile(path)) {
            Properties values = new Properties();
            try (InputStream input = Files.newInputStream(path)) {
                values.load(input);
                result.sun = parse(values, "sun", result.sun);
                result.lantern = parse(values, "lantern", result.lantern);
                result.bloom = parse(values, "bloom", result.bloom);
                result.fxaa = parse(values, "fxaa", result.fxaa);
                result.vsync = parse(values, "vsync", result.vsync);
                result.fullscreen = parse(values, "fullscreen", result.fullscreen);
                result.motionBlur = parse(values, "motionBlur", result.motionBlur);
                try {
                    int ao = Integer.parseInt(values.getProperty("ambientOcclusion",
                            Integer.toString(result.ambientOcclusion)));
                    if (ao >= 0 && ao <= 2) result.ambientOcclusion = ao;
                } catch (NumberFormatException ignored) {
                    // Invalid preferences use the conservative default.
                }
                result.lightScattering = parseRange(values, "lightScattering", 0, 2, result.lightScattering);
                result.shadowViewsPerFrame = parseRange(values, "shadowViewsPerFrame", 1, 8,
                        result.shadowViewsPerFrame);
                int size = parseRange(values, "shadowMapSize", 256, 2048, result.shadowMapSize);
                if (size == 256 || size == 512 || size == 1024 || size == 2048) result.shadowMapSize = size;
            } catch (IOException | IllegalArgumentException error) {
                Logger.getLogger(GraphicsSettings.class.getName()).log(Level.WARNING,
                        "Could not read graphics settings", error);
            }
        }
        // Explicit launch switches set the initial state, but the menu may still change it.
        result.sun = override("jaimecanopy.sunShadows", result.sun);
        result.bloom = override("jaimecanopy.softBloom", result.bloom);
        result.fxaa = override("jaimecanopy.fxaa", result.fxaa);
        return result;
    }

    /**
     * Reads a bounded integer preference, retaining its default for malformed input.
     */
    private static int parseRange(Properties values, String name, int min, int max, int fallback) {
        try {
            int result = Integer.parseInt(values.getProperty(name, Integer.toString(fallback)));
            return result >= min && result <= max ? result : fallback;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static boolean parse(Properties values, String name, boolean fallback) {
        String value = values.getProperty(name);
        return "true".equalsIgnoreCase(value) ? true : "false".equalsIgnoreCase(value) ? false : fallback;
    }

    private static boolean override(String name, boolean fallback) {
        String value = System.getProperty(name);
        return "true".equalsIgnoreCase(value) ? true : "false".equalsIgnoreCase(value) ? false : fallback;
    }

    /**
     * Applies the persisted window mode and VSync to a desktop context configuration.
     *
     * @param settings
     *            mutable context settings to update
     */
    public void applyDisplay(AppSettings settings) {
        settings.setFullscreen(fullscreen);
        settings.setVSync(vsync);
    }

    /**
     * Atomically replaces the graphics preferences without changing world saves.
     */
    void save() {
        Path target = path();
        try {
            Files.createDirectories(target.getParent());
            Path temporary = Files.createTempFile(target.getParent(), "graphics-settings-", ".tmp");
            try {
                Properties values = new Properties();
                values.setProperty("sun", Boolean.toString(sun));
                values.setProperty("lantern", Boolean.toString(lantern));
                values.setProperty("bloom", Boolean.toString(bloom));
                values.setProperty("fxaa", Boolean.toString(fxaa));
                values.setProperty("vsync", Boolean.toString(vsync));
                values.setProperty("fullscreen", Boolean.toString(fullscreen));
                values.setProperty("motionBlur", Boolean.toString(motionBlur));
                values.setProperty("ambientOcclusion", Integer.toString(ambientOcclusion));
                values.setProperty("lightScattering", Integer.toString(lightScattering));
                values.setProperty("shadowViewsPerFrame", Integer.toString(shadowViewsPerFrame));
                values.setProperty("shadowMapSize", Integer.toString(shadowMapSize));
                try (OutputStream out = Files.newOutputStream(temporary)) {
                    values.store(out, "Jaime's Canopy graphics settings");
                }
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temporary);
            }
        } catch (IOException error) {
            Logger.getLogger(GraphicsSettings.class.getName()).log(Level.WARNING,
                    "Could not save graphics settings", error);
        }
    }

    private static Path path() {
        return SaveStore.defaultPath().toAbsolutePath().resolveSibling("graphics-settings.properties");
    }
}
