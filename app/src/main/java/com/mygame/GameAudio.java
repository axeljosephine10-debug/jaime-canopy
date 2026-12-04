package com.mygame;

import com.jme3.app.SimpleApplication;
import com.jme3.audio.AudioData;
import com.jme3.audio.AudioNode;
import com.jme3.audio.AudioSource;
import com.jme3.math.Vector3f;
import java.util.EnumMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Player-facing cues and forest ambience, owned and invoked by the render thread.
 */
final class GameAudio {
    enum Cue {
        STEP_WOOD_1("step-wood01", .36f), STEP_WOOD_2("step-wood02", .36f), STEP_WOOD_3("step-wood03",
                .36f), STEP_LEAVES_1("step-leaves01", .42f), STEP_LEAVES_2("step-leaves02", .42f), VINE(
                        "air_03", .45f), THROW("air_03", .28f), PICKUP("items_01", .45f), EAT("items_01",
                                .28f), BREAK("wood_hit_01", .48f), PLACE("wood_04", .38f), SPLAT(
                                        "banana-splat", .55f), HIT("hit_01", .42f), HURT("hit_01", .55f);

        final String file;
        final float level;

        Cue(String file, float level) {
            this.file = file;
            this.level = level;
        }
    }

    private final Map<Cue, AudioNode> sounds = new EnumMap<>(Cue.class);
    private AudioNode ambience;
    private AudioNode music;
    private AudioNode hornetBuzz;
    private float hornetLevel;
    private float volume;
    private boolean muted;
    private boolean settingsDirty;
    private float settingsDelay;
    private final boolean available;

    GameAudio(SimpleApplication app) {
        AudioSettings settings = AudioSettings.load();
        volume = settings.volume;
        muted = settings.muted;
        if (app.getAudioRenderer() == null) {
            available = false;
            return;
        }
        for (Cue cue : Cue.values()) {
            try {
                AudioNode node = new AudioNode(app.getAssetManager(), "Audio/" + cue.file + ".ogg",
                        AudioData.DataType.Buffer);
                node.setPositional(false);
                sounds.put(cue, node);
            } catch (RuntimeException error) {
                Logger.getLogger(GameAudio.class.getName()).log(Level.WARNING,
                        "Audio cue unavailable: " + cue, error);
            }
        }
        try {
            ambience = new AudioNode(app.getAssetManager(), "Audio/forest-birds.ogg",
                    AudioData.DataType.Stream);
            ambience.setPositional(false);
            ambience.setLooping(true);
            updateAmbienceVolume();
        } catch (RuntimeException error) {
            ambience = null;
            Logger.getLogger(GameAudio.class.getName()).log(Level.WARNING, "Forest ambience unavailable",
                    error);
        }
        try {
            music = new AudioNode(app.getAssetManager(), "Audio/jungle-music.ogg", AudioData.DataType.Stream);
            music.setPositional(false);
            music.setLooping(true);
            updateAmbienceVolume();
        } catch (RuntimeException error) {
            music = null;
            Logger.getLogger(GameAudio.class.getName()).log(Level.WARNING, "Jungle music unavailable", error);
        }
        try {
            hornetBuzz = new AudioNode(app.getAssetManager(), "Audio/hornet-buzz.ogg",
                    AudioData.DataType.Buffer);
            hornetBuzz.setPositional(true);
            hornetBuzz.setLooping(true);
            hornetBuzz.setRefDistance(2f);
            hornetBuzz.setMaxDistance(16f);
            app.getRootNode().attachChild(hornetBuzz);
        } catch (RuntimeException error) {
            hornetBuzz = null;
            Logger.getLogger(GameAudio.class.getName()).log(Level.WARNING, "Hornet sound unavailable", error);
        }
        available = !sounds.isEmpty() || ambience != null || music != null || hornetBuzz != null;
    }

    void start() {
        if (ambience != null) ambience.play();
        if (music != null) music.play();
        if (hornetBuzz != null && hornetLevel > 0) hornetBuzz.play();
    }

    void pause() {
        if (ambience != null) ambience.pause();
        if (music != null) music.pause();
        if (hornetBuzz != null) hornetBuzz.pause();
    }

    void stop() {
        flushSettings();
        if (ambience != null) ambience.stop();
        if (music != null) music.stop();
        stopHornet();
        if (hornetBuzz != null) hornetBuzz.removeFromParent();
    }

    /**
     * One smoothly faded positional source follows the nearest relevant hornet.
     */
    void updateHornet(Vector3f position, float distance, float dt) {
        if (hornetBuzz == null) return;
        float target = position == null ? 0f : Math.max(0f, Math.min(1f, (16f - distance) / 4f));
        hornetLevel += Math.max(-dt * 2f, Math.min(dt * 2f, target - hornetLevel));
        if (position != null) hornetBuzz.setLocalTranslation(position);
        updateHornetVolume();
        if (hornetLevel > 0 && hornetBuzz.getStatus() != AudioSource.Status.Playing) hornetBuzz.play();
        else if (hornetLevel == 0 && hornetBuzz.getStatus() != AudioSource.Status.Stopped) hornetBuzz.stop();
    }

    void stopHornet() {
        hornetLevel = 0;
        if (hornetBuzz != null) hornetBuzz.stop();
    }

    private void updateHornetVolume() {
        if (hornetBuzz != null) hornetBuzz.setVolume(muted ? 0 : volume * .32f * hornetLevel);
    }

    private void updateAmbienceVolume() {
        if (ambience != null) ambience.setVolume(muted ? 0f : volume * .65f);
        if (music != null) music.setVolume(muted ? 0f : volume * .25f);
        updateHornetVolume();
    }

    void play(Cue cue) {
        AudioNode sound = sounds.get(cue);
        if (sound == null || muted || volume <= 0f) return;
        sound.setVolume(volume * cue.level);
        sound.playInstance();
    }

    void toggleMute() {
        muted = !muted;
        markSettingsDirty();
        updateAmbienceVolume();
    }

    void adjustVolume(float change) {
        setVolume(volume + change);
    }

    void setVolume(float value) {
        if (!Float.isFinite(value)) return;
        float next = Math.max(0f, Math.min(1f, value));
        if (next != volume || muted) {
            volume = next;
            muted = false;
            markSettingsDirty();
            updateAmbienceVolume();
        }
    }

    void updateSettings(float dt) {
        if (!settingsDirty) return;
        settingsDelay -= Math.max(0f, dt);
        if (settingsDelay <= 0f) flushSettings();
    }

    private void markSettingsDirty() {
        settingsDirty = true;
        settingsDelay = .5f;
    }

    private void flushSettings() {
        if (!settingsDirty) return;
        settingsDirty = false;
        new AudioSettings(volume, muted).save();
    }

    float volume() {
        return volume;
    }

    String status() {
        if (!available) return "unavailable";
        return muted ? "muted" : Math.round(volume * 100f) + "%";
    }
}
