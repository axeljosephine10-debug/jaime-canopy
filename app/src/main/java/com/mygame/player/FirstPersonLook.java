package com.mygame.player;

import com.jme3.input.InputManager;
import com.jme3.input.MouseInput;
import com.jme3.input.controls.AnalogListener;
import com.jme3.input.controls.MouseAxisTrigger;
import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;

/**
 * Owns mouse look without moving the player or changing the field of view.
 */
public final class FirstPersonLook implements AnalogListener {
    private static final float MAX_PITCH = 85f * FastMath.DEG_TO_RAD;
    private static final float SENSITIVITY = 1f;
    private static final String LEFT = "monkey-look-left", RIGHT = "monkey-look-right", UP = "monkey-look-up",
            DOWN = "monkey-look-down";
    private final InputManager input;
    private final Camera camera;
    private boolean enabled;
    private int settleFrames;

    public FirstPersonLook(InputManager input, Camera camera) {
        this.input = input;
        this.camera = camera;
        input.addMapping(LEFT, new MouseAxisTrigger(MouseInput.AXIS_X, true));
        input.addMapping(RIGHT, new MouseAxisTrigger(MouseInput.AXIS_X, false));
        input.addMapping(UP, new MouseAxisTrigger(MouseInput.AXIS_Y, false));
        input.addMapping(DOWN, new MouseAxisTrigger(MouseInput.AXIS_Y, true));
        input.addListener(this, LEFT, RIGHT, UP, DOWN);
    }

    public void setEnabled(boolean enabled) {
        if (enabled && !this.enabled) settleFrames = 2;
        this.enabled = enabled;
        input.setCursorVisible(!enabled);
    }

    public void update() {
        if (settleFrames > 0) settleFrames--;
    }

    boolean isEnabled() {
        return enabled;
    }

    public void lookStick(float horizontal, float vertical, float dt) {
        if (!enabled || (horizontal == 0f && vertical == 0f)) return;
        camera.lookAtDirection(rotate(camera.getDirection(), horizontal * 2.2f * dt, -vertical * 2.2f * dt),
                Vector3f.UNIT_Y);
    }

    @Override
    public void onAnalog(String name, float value, float tpf) {
        if (!enabled || settleFrames > 0) return;
        float horizontal = name.equals(RIGHT) ? value : name.equals(LEFT) ? -value : 0f;
        float vertical = name.equals(UP) ? value : name.equals(DOWN) ? -value : 0f;
        if (horizontal != 0f || vertical != 0f) camera.lookAtDirection(
                rotate(camera.getDirection(), horizontal * SENSITIVITY, vertical * SENSITIVITY),
                Vector3f.UNIT_Y);
    }

    /**
     * Keep world-up stable and retain the current orientation after loading or scripted camera moves.
     */
    static Vector3f rotate(Vector3f direction, float right, float up) {
        float yaw = FastMath.atan2(direction.x, direction.z) - right;
        float pitch = FastMath.asin(FastMath.clamp(direction.y, -1f, 1f));
        pitch = FastMath.clamp(pitch + up, -MAX_PITCH, MAX_PITCH);
        float horizontal = FastMath.cos(pitch);
        return new Vector3f(FastMath.sin(yaw) * horizontal, FastMath.sin(pitch),
                FastMath.cos(yaw) * horizontal);
    }

    public void cleanup() {
        input.removeListener(this);
        for (String name : new String[] { LEFT, RIGHT, UP, DOWN }) input.deleteMapping(name);
        input.setCursorVisible(true);
        enabled = false;
    }
}
