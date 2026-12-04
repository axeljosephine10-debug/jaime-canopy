package com.mygame;

import com.mygame.player.FirstPersonLook;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.input.KeyInput;
import com.jme3.input.MouseInput;
import com.jme3.input.controls.ActionListener;
import com.jme3.input.controls.KeyTrigger;
import com.jme3.input.controls.MouseAxisTrigger;
import com.jme3.input.controls.MouseButtonTrigger;
import java.util.function.BooleanSupplier;

/**
 * Owns keyboard, mouse, camera look and controller bindings for a round.
 */
final class InputState extends BaseAppState {
    private static final String[] MAPPINGS = { "forward", "back", "left", "right", "jump", "one", "two",
            "three", "four", "five", "six", "seven", "eight", "craft", "shape", "eat", "place", "restart",
            "use", "swing", "mute", "volumeDown", "volumeUp", "save", "load", "recover", "rotateShape",
            "help", "pause", "chart", "slotNext", "slotPrevious", "startAccept", "startPrevious",
            "startNext" };
    private SimpleApplication app;
    private MonkeyGame game;
    private FirstPersonLook cameraLook;
    private GamepadControls gamepad;
    private final ActionListener listener = this::dispatch;
    private boolean configured;

    @Override
    protected void initialize(Application application) {
        app = (SimpleApplication) application;
        app.getFlyByCamera().setEnabled(false);
        cameraLook = new FirstPersonLook(app.getInputManager(), app.getCamera());
        cameraLook.setEnabled(true);
    }

    void configure(MonkeyGame target, BooleanSupplier opening, BooleanSupplier help, BooleanSupplier ended,
            BooleanSupplier paused) {
        if (configured) throw new IllegalStateException("InputState already configured");
        game = target;
        bind("forward", KeyInput.KEY_W);
        bind("back", KeyInput.KEY_S);
        bind("left", KeyInput.KEY_A);
        bind("right", KeyInput.KEY_D);
        bind("jump", KeyInput.KEY_SPACE);
        bind("one", KeyInput.KEY_1);
        bind("two", KeyInput.KEY_2);
        bind("three", KeyInput.KEY_3);
        bind("four", KeyInput.KEY_4);
        bind("five", KeyInput.KEY_5);
        bind("six", KeyInput.KEY_6);
        bind("seven", KeyInput.KEY_7);
        bind("eight", KeyInput.KEY_8);
        bind("craft", KeyInput.KEY_C);
        bind("startAccept", KeyInput.KEY_RETURN);
        bind("startPrevious", KeyInput.KEY_UP);
        bind("startNext", KeyInput.KEY_DOWN);
        bind("shape", KeyInput.KEY_Q);
        bind("help", KeyInput.KEY_F1);
        bind("chart", KeyInput.KEY_F2);
        bind("pause", KeyInput.KEY_P);
        bind("pause", KeyInput.KEY_ESCAPE);
        bind("rotateShape", KeyInput.KEY_T);
        bind("save", KeyInput.KEY_F5);
        bind("load", KeyInput.KEY_F9);
        bind("recover", KeyInput.KEY_F8);
        bind("mute", KeyInput.KEY_M);
        bind("volumeDown", KeyInput.KEY_LBRACKET);
        bind("volumeUp", KeyInput.KEY_RBRACKET);
        bind("eat", KeyInput.KEY_E);
        bind("place", KeyInput.KEY_F);
        bind("restart", KeyInput.KEY_R);
        app.getInputManager().addMapping("use", new MouseButtonTrigger(MouseInput.BUTTON_LEFT));
        app.getInputManager().addMapping("swing", new MouseButtonTrigger(MouseInput.BUTTON_RIGHT));
        app.getInputManager().addMapping("slotNext", new MouseAxisTrigger(MouseInput.AXIS_WHEEL, true));
        app.getInputManager().addMapping("slotPrevious", new MouseAxisTrigger(MouseInput.AXIS_WHEEL, false));
        app.getInputManager().addListener(listener, "forward", "back", "left", "right", "jump", "one", "two",
                "three", "four", "five", "six", "seven", "eight", "craft", "shape", "eat", "place", "restart",
                "use", "swing", "mute", "volumeDown", "volumeUp", "save", "load", "recover", "rotateShape",
                "help", "chart", "pause", "slotNext", "slotPrevious", "startAccept", "startPrevious",
                "startNext");
        gamepad = new GamepadControls(app.getInputManager(), (name, down) -> dispatch(name, down, 0f),
                opening, help, ended, paused);
        gamepad.setEnabled(isEnabled());
        configured = true;
    }

    FirstPersonLook cameraLook() {
        return cameraLook;
    }

    GamepadControls gamepad() {
        return gamepad;
    }

    /**
     * Update camera capture without enabling it while input is suspended.
     */
    void setLookEnabled(boolean enabled) {
        cameraLook.setEnabled(isEnabled() && enabled);
    }

    private void bind(String name, int key) {
        app.getInputManager().addMapping(name, new KeyTrigger(key));
    }

    private void dispatch(String name, boolean pressed, float tpf) {
        if (isEnabled() && game != null && game.isEnabled()) game.onAction(name, pressed, tpf);
    }

    @Override
    public void update(float tpf) {
        if (!isEnabled() || !configured || !game.isInitialized() || !game.isEnabled()) return;
        cameraLook.update();
        if (game.isRoundActive()) cameraLook.lookStick(gamepad.lookX(), gamepad.lookY(), Math.min(tpf, .05f));
    }

    @Override
    protected void onEnable() {
        if (configured) {
            gamepad.reset();
            gamepad.setEnabled(true);
        }
        if (configured && game.isInitialized() && game.isEnabled())
            cameraLook.setEnabled(game.isRoundActive());
    }

    @Override
    protected void onDisable() {
        if (configured) {
            if (game.isInitialized()) game.pauseForFocusLoss();
            gamepad.setEnabled(false);
        }
        if (cameraLook != null) cameraLook.setEnabled(false);
    }

    @Override
    protected void cleanup(Application application) {
        if (configured) {
            gamepad.cleanup();
            for (String name : MAPPINGS) app.getInputManager().deleteMapping(name);
            app.getInputManager().removeListener(listener);
            configured = false;
        }
        cameraLook.cleanup();
    }
}
