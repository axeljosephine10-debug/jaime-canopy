package com.mygame;

import com.mygame.terrain.WorldState;
import com.mygame.terrain.Cell;
import com.mygame.terrain.VoxelGeometry;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;

/**
 * Owns sound resources, playback lifecycle and audio preferences.
 */
final class AudioState extends BaseAppState {
    private GameAudio sounds;
    private boolean playbackRequested;
    private final FootstepCadence footsteps = new FootstepCadence();
    private int stepNumber;

    @Override
    protected void initialize(Application application) {
        sounds = new GameAudio((SimpleApplication) application);
    }

    @Override
    public void update(float tpf) {
        sounds.updateSettings(Math.min(tpf, .05f));
    }

    void start() {
        playbackRequested = true;
        if (isEnabled()) sounds.start();
    }

    void pause() {
        playbackRequested = false;
        sounds.pause();
    }

    void play(GameAudio.Cue cue) {
        if (isEnabled()) sounds.play(cue);
    }

    /**
     * Play a footstep after enough actual grounded travel has accumulated.
     */
    void advanceFootsteps(float distance, boolean grounded, boolean walking, Vector3f position) {
        if (footsteps.advance(distance, grounded, walking)) playFootstep(position);
    }

    void resetFootsteps() {
        footsteps.reset();
    }

    private void playFootstep(Vector3f position) {
        WorldState world = getState(WorldState.class);
        int surface = surfaceAt(world, position);
        boolean onLeaves = surface == 3 || surface == 4 || surface == VoxelGeometry.THATCH
                || surface == VoxelGeometry.THATCH_SLAB;
        int index = stepNumber++;
        if (onLeaves) play(index % 2 == 0 ? GameAudio.Cue.STEP_LEAVES_1 : GameAudio.Cue.STEP_LEAVES_2);
        else if (index % 3 == 0) play(GameAudio.Cue.STEP_WOOD_1);
        else if (index % 3 == 1) play(GameAudio.Cue.STEP_WOOD_2);
        else play(GameAudio.Cue.STEP_WOOD_3);
    }

    /**
     * Find the closest occupied voxel beneath the player's collision footprint.
     */
    static int surfaceAt(WorldState world, Vector3f position) {
        int surface = 0;
        for (float dy = .04f; dy <= .54f && surface == 0; dy += .1f) {
            for (float dx : new float[] { 0, -.2f, .2f }) {
                for (float dz : new float[] { 0, -.2f, .2f }) {
                    Vector3f sample = position.add(dx, -dy, dz);
                    Cell cell = Cell.at(sample);
                    int type = world.blocks().getOrDefault(cell, 0);
                    if (VoxelGeometry.contains(type, cell.x, cell.y, cell.z, sample)) {
                        surface = type;
                        break;
                    }
                }
                if (surface != 0) break;
            }
        }
        return surface;
    }

    void stopHornet() {
        sounds.stopHornet();
    }

    void updateHornet(Vector3f position, float distance, float dt) {
        if (isEnabled()) sounds.updateHornet(position, distance, dt);
    }

    void toggleMute() {
        sounds.toggleMute();
    }

    void adjustVolume(float change) {
        sounds.adjustVolume(change);
    }

    void setVolume(float value) {
        sounds.setVolume(value);
    }

    float volume() {
        return sounds.volume();
    }

    String status() {
        return sounds.status();
    }

    @Override
    protected void onEnable() {
        if (playbackRequested) sounds.start();
    }

    @Override
    protected void onDisable() {
        sounds.pause();
    }

    @Override
    protected void cleanup(Application application) {
        sounds.stop();
    }
}
