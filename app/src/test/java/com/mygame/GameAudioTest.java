package com.mygame;

import static org.junit.jupiter.api.Assertions.*;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.audio.AudioData;
import com.jme3.audio.AudioKey;
import org.junit.jupiter.api.Test;

class GameAudioTest {
    @Test
    void allCuesDecodeAsShortBufferedSounds() {
        DesktopAssetManager assets = new DesktopAssetManager(true);
        for (GameAudio.Cue cue : GameAudio.Cue.values()) {
            AudioData sound = assets.loadAudio(new AudioKey("Audio/" + cue.file + ".ogg", false));
            assertTrue(sound.getDuration() > 0f, cue.name());
            assertTrue(sound.getDuration() < 3f, cue.name());
        }
    }

    @Test
    void forestAmbienceLoadsAsAStream() {
        DesktopAssetManager assets = new DesktopAssetManager(true);
        AudioData sound = assets.loadAudio(new AudioKey("Audio/forest-birds.ogg", true));
        assertEquals(AudioData.DataType.Stream, sound.getDataType());
        com.jme3.audio.AudioStream stream = (com.jme3.audio.AudioStream) sound;
        assertTrue(stream.readSamples(new byte[4096]) > 0);
        stream.close();
    }

    @Test
    void hornetLoopIsMonoForPositionalPlayback() {
        DesktopAssetManager assets = new DesktopAssetManager(true);
        AudioData sound = assets.loadAudio(new AudioKey("Audio/hornet-buzz.ogg", false));
        assertEquals(1, sound.getChannels());
        assertTrue(sound.getDuration() > 1f && sound.getDuration() < 3f);
    }

    @Test
    void missingAudioDeviceIsReportedWhileControlsRemainSafe(
            @org.junit.jupiter.api.io.TempDir java.nio.file.Path directory) {
        String previous = System.getProperty("jaimecanopy.saveDir");
        System.setProperty("jaimecanopy.saveDir", directory.toString());
        try {
            GameAudio audio = new GameAudio(new Main());
            assertEquals("unavailable", audio.status());
            audio.toggleMute();
            assertEquals("unavailable", audio.status());
            audio.adjustVolume(.1f);
            audio.adjustVolume(10f);
            audio.adjustVolume(-10f);
            assertEquals("unavailable", audio.status());
            audio.play(GameAudio.Cue.THROW);
            audio.start();
            audio.pause();
            audio.stop();
        } finally {
            if (previous == null) System.clearProperty("jaimecanopy.saveDir");
            else System.setProperty("jaimecanopy.saveDir", previous);
        }
    }
}
