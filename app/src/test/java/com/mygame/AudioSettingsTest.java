package com.mygame;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AudioSettingsTest {
    @TempDir
    Path directory;

    @Test
    void volumeAndMuteSurviveRestartWithoutChangingWorldSave() throws Exception {
        String previous = System.getProperty("jaimecanopy.saveDir");
        System.setProperty("jaimecanopy.saveDir", directory.toString());
        try {
            Path world = directory.resolve("world.save");
            byte[] original = { 1, 2, 3, 4 };
            Files.write(world, original);
            GameAudio audio = new GameAudio(new Main());
            assertEquals(.7f, audio.volume(), .001f);
            audio.setVolume(.35f);
            audio.toggleMute();
            audio.updateSettings(.2f);
            assertFalse(Files.exists(directory.resolve("audio-settings.properties")));
            audio.updateSettings(.31f);
            AudioSettings saved = AudioSettings.load();
            assertEquals(.35f, saved.volume, .001f);
            assertTrue(saved.muted);
            assertEquals(.35f, new GameAudio(new Main()).volume(), .001f);
            assertArrayEquals(original, Files.readAllBytes(world));
            audio.setVolume(.8f);
            audio.stop();
            saved = AudioSettings.load();
            assertEquals(.8f, saved.volume, .001f);
            assertFalse(saved.muted);
            assertArrayEquals(original, Files.readAllBytes(world));
        } finally {
            if (previous == null) System.clearProperty("jaimecanopy.saveDir");
            else System.setProperty("jaimecanopy.saveDir", previous);
        }
    }

    @Test
    void invalidVolumeFallsBackToSafeDefault() throws Exception {
        String previous = System.getProperty("jaimecanopy.saveDir");
        System.setProperty("jaimecanopy.saveDir", directory.toString());
        try {
            Path config = directory.resolve("audio-settings.properties");
            Files.writeString(config, "volume=NaN\nmuted=true\n");
            AudioSettings loaded = AudioSettings.load();
            assertEquals(.7f, loaded.volume, .001f);
            assertTrue(loaded.muted);
            Files.writeString(config, "volume=broken\n");
            loaded = AudioSettings.load();
            assertEquals(.7f, loaded.volume, .001f);
            assertFalse(loaded.muted);
        } finally {
            if (previous == null) System.clearProperty("jaimecanopy.saveDir");
            else System.setProperty("jaimecanopy.saveDir", previous);
        }
    }
}
