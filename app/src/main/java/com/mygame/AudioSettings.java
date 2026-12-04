package com.mygame;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Master-volume preferences are separate from world snapshots.
 */
final class AudioSettings {
    final float volume;
    final boolean muted;

    AudioSettings(float volume, boolean muted) {
        this.volume = volume;
        this.muted = muted;
    }

    static AudioSettings load() {
        Path path = path();
        if (!Files.isRegularFile(path)) return new AudioSettings(.7f, false);
        Properties data = new Properties();
        try (InputStream input = Files.newInputStream(path)) {
            data.load(input);
            float volume = Float.parseFloat(data.getProperty("volume", "0.7"));
            if (!Float.isFinite(volume) || volume < 0 || volume > 1) volume = .7f;
            String muteValue = data.getProperty("muted", "false");
            boolean muted = "true".equalsIgnoreCase(muteValue);
            return new AudioSettings(volume, muted);
        } catch (IOException | IllegalArgumentException error) {
            Logger.getLogger(AudioSettings.class.getName()).log(Level.WARNING,
                    "Could not read audio settings", error);
            return new AudioSettings(.7f, false);
        }
    }

    void save() {
        Path destination = path();
        try {
            Files.createDirectories(destination.getParent());
            Path temporary = Files.createTempFile(destination.getParent(), "audio-settings-", ".tmp");
            try {
                Properties data = new Properties();
                data.setProperty("volume", Float.toString(volume));
                data.setProperty("muted", Boolean.toString(muted));
                try (OutputStream output = Files.newOutputStream(temporary)) {
                    data.store(output, "Jaime's Canopy audio settings");
                }
                try {
                    Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE,
                            StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException unsupported) {
                    Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
                }
            } finally {
                Files.deleteIfExists(temporary);
            }
        } catch (IOException error) {
            Logger.getLogger(AudioSettings.class.getName()).log(Level.WARNING,
                    "Could not save audio settings", error);
        }
    }

    private static Path path() {
        return SaveStore.defaultPath().toAbsolutePath().resolveSibling("audio-settings.properties");
    }
}
