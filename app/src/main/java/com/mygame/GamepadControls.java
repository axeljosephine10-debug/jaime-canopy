package com.mygame;

import com.jme3.input.InputManager;
import com.jme3.input.Joystick;
import com.jme3.input.JoystickAxis;
import com.jme3.input.JoystickButton;
import com.jme3.input.JoystickConnectionListener;
import com.jme3.input.RawInputListener;
import com.jme3.input.event.JoyAxisEvent;
import com.jme3.input.event.JoyButtonEvent;
import com.jme3.input.event.KeyInputEvent;
import com.jme3.input.event.MouseButtonEvent;
import com.jme3.input.event.MouseMotionEvent;
import com.jme3.input.event.TouchEvent;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;

/**
 * SDL-standard Xbox-layout controller input. The first active controller owns the session until disconnected.
 */
final class GamepadControls implements RawInputListener, JoystickConnectionListener {
    private static final float DEADZONE = .18f, TRIGGER_ON = .55f, TRIGGER_OFF = .35f;
    private final InputManager input;
    private final BiConsumer<String, Boolean> action;
    private final BooleanSupplier opening, help, ended, pauseMenu;
    private int active = -1;
    private float moveX, moveY, lookX, lookY;
    private boolean leftTrigger, rightTrigger;
    private boolean usingGamepad;
    private boolean enabled = true;
    private long lastGamepadInput;
    private int mouseMotion;

    GamepadControls(InputManager input, BiConsumer<String, Boolean> action, BooleanSupplier opening,
            BooleanSupplier help, BooleanSupplier ended, BooleanSupplier pauseMenu) {
        this.input = input;
        this.action = action;
        this.opening = opening;
        this.help = help;
        this.ended = ended;
        this.pauseMenu = pauseMenu;
        input.addRawInputListener(this);
        input.addJoystickConnectionListener(this);
    }

    @Override
    public void onJoyAxisEvent(JoyAxisEvent event) {
        if (!enabled) return;
        String id = event.getAxis().getLogicalId();
        if (!knownAxis(id)) return;
        if (active == -1 && Math.abs(event.getValue()) > DEADZONE) active = event.getJoyIndex();
        if (event.getJoyIndex() == active) {
            if (Math.abs(event.getValue()) > DEADZONE) {
                usingGamepad = true;
                lastGamepadInput = System.nanoTime();
                mouseMotion = 0;
            }
            axis(id, event.getValue());
        }
    }

    @Override
    public void onJoyButtonEvent(JoyButtonEvent event) {
        if (!enabled) return;
        String id = event.getButton().getLogicalId();
        if (!knownButton(id)) return;
        if (active == -1 && event.isPressed()) active = event.getJoyIndex();
        if (event.getJoyIndex() == active) {
            if (event.isPressed()) {
                usingGamepad = true;
                lastGamepadInput = System.nanoTime();
                mouseMotion = 0;
            }
            button(id, event.isPressed());
        }
    }

    void axis(String id, float value) {
        if (JoystickAxis.AXIS_XBOX_LEFT_THUMB_STICK_X.equals(id)) moveX = deadzone(value);
        else if (JoystickAxis.AXIS_XBOX_LEFT_THUMB_STICK_Y.equals(id)) moveY = deadzone(value);
        else if (JoystickAxis.AXIS_XBOX_RIGHT_THUMB_STICK_X.equals(id)) lookX = deadzone(value);
        else if (JoystickAxis.AXIS_XBOX_RIGHT_THUMB_STICK_Y.equals(id)) lookY = deadzone(value);
        else if (JoystickAxis.AXIS_XBOX_LEFT_TRIGGER.equals(id)) {
            boolean next = leftTrigger ? value > TRIGGER_OFF : value >= TRIGGER_ON;
            if (next != leftTrigger) action.accept("swing", next);
            leftTrigger = next;
        } else if (JoystickAxis.AXIS_XBOX_RIGHT_TRIGGER.equals(id)) {
            boolean next = rightTrigger ? value > TRIGGER_OFF : value >= TRIGGER_ON;
            if (next != rightTrigger) action.accept("use", next);
            rightTrigger = next;
        }
    }

    void button(String id, boolean pressed) {
        String name = null;
        if (JoystickButton.BUTTON_XBOX_A.equals(id))
            name = opening.getAsBoolean() || help.getAsBoolean() ? "startAccept" : pauseMenu
                    .getAsBoolean() ? "pauseAccept" : ended.getAsBoolean() ? "resultAccept" : "jump";
        else if (JoystickButton.BUTTON_XBOX_LB.equals(id)) name = "slotPrevious";
        else if (JoystickButton.BUTTON_XBOX_RB.equals(id)) name = "slotNext";
        else if (JoystickButton.BUTTON_XBOX_X.equals(id))
            name = ended.getAsBoolean() ? "resultRestart" : "place";
        else if (JoystickButton.BUTTON_XBOX_Y.equals(id)) name = "eat";
        else if (JoystickButton.BUTTON_XBOX_B.equals(id)) name = "craft";
        else if (JoystickButton.BUTTON_XBOX_START.equals(id)) name = "pause";
        else if (JoystickButton.BUTTON_XBOX_BACK.equals(id)) name = help.getAsBoolean() ? "help" : "pause";
        else if (JoystickButton.BUTTON_XBOX_DPAD_UP.equals(id)) name = "startPrevious";
        else if (JoystickButton.BUTTON_XBOX_DPAD_DOWN.equals(id)) name = "startNext";
        else if (JoystickButton.BUTTON_XBOX_DPAD_LEFT.equals(id)) name = "shape";
        else if (JoystickButton.BUTTON_XBOX_DPAD_RIGHT.equals(id)) name = "rotateShape";
        if (name != null) action.accept(name, pressed);
    }

    static float deadzone(float value) {
        float magnitude = Math.abs(value);
        if (magnitude <= DEADZONE) return 0;
        return Math.copySign(Math.min(1f, (magnitude - DEADZONE) / (1f - DEADZONE)), value);
    }

    float moveX() {
        return moveX;
    }

    float moveY() {
        return moveY;
    }

    float lookX() {
        return lookX;
    }

    float lookY() {
        return lookY;
    }

    boolean usingGamepad() {
        return usingGamepad;
    }

    void useMouseAndKeyboard() {
        usingGamepad = false;
        mouseMotion = 0;
    }

    void clearMotion() {
        moveX = moveY = lookX = lookY = 0;
    }

    /**
     * Ignore input while the owning AppState is disabled and clear held controls.
     */
    void setEnabled(boolean enabled) {
        if (this.enabled == enabled) return;
        if (!enabled) reset();
        this.enabled = enabled;
    }

    void reset() {
        clearMotion();
        if (leftTrigger) action.accept("swing", false);
        if (rightTrigger) action.accept("use", false);
        leftTrigger = rightTrigger = false;
    }

    @Override
    public void onConnected(Joystick joystick) {
    }

    @Override
    public void onDisconnected(Joystick joystick) {
        if (joystick.getJoyId() == active) {
            reset();
            active = -1;
        }
    }

    void cleanup() {
        reset();
        input.removeRawInputListener(this);
        input.removeJoystickConnectionListener(this);
    }

    private static boolean knownAxis(String id) {
        return JoystickAxis.AXIS_XBOX_LEFT_THUMB_STICK_X.equals(id)
                || JoystickAxis.AXIS_XBOX_LEFT_THUMB_STICK_Y.equals(id)
                || JoystickAxis.AXIS_XBOX_RIGHT_THUMB_STICK_X.equals(id)
                || JoystickAxis.AXIS_XBOX_RIGHT_THUMB_STICK_Y.equals(id)
                || JoystickAxis.AXIS_XBOX_LEFT_TRIGGER.equals(id)
                || JoystickAxis.AXIS_XBOX_RIGHT_TRIGGER.equals(id);
    }

    private static boolean knownButton(String id) {
        return JoystickButton.BUTTON_XBOX_A.equals(id) || JoystickButton.BUTTON_XBOX_B.equals(id)
                || JoystickButton.BUTTON_XBOX_X.equals(id) || JoystickButton.BUTTON_XBOX_Y.equals(id)
                || JoystickButton.BUTTON_XBOX_LB.equals(id) || JoystickButton.BUTTON_XBOX_RB.equals(id)
                || JoystickButton.BUTTON_XBOX_START.equals(id) || JoystickButton.BUTTON_XBOX_BACK.equals(id)
                || JoystickButton.BUTTON_XBOX_DPAD_UP.equals(id)
                || JoystickButton.BUTTON_XBOX_DPAD_DOWN.equals(id)
                || JoystickButton.BUTTON_XBOX_DPAD_LEFT.equals(id)
                || JoystickButton.BUTTON_XBOX_DPAD_RIGHT.equals(id);
    }

    @Override
    public void beginInput() {
    }

    @Override
    public void endInput() {
    }

    @Override
    public void onMouseMotionEvent(MouseMotionEvent event) {
        if (!enabled) return;
        if (event.getDeltaWheel() != 0) {
            useMouseAndKeyboard();
            return;
        }
        if (!usingGamepad || System.nanoTime() - lastGamepadInput <= 250_000_000L) return;
        // A slow physical mouse often produces several one-pixel events rather than one larger event.
        mouseMotion = Math.min(3, mouseMotion + Math.abs(event.getDX()) + Math.abs(event.getDY()));
        if (mouseMotion >= 3) {
            useMouseAndKeyboard();
        }
    }

    @Override
    public void onMouseButtonEvent(MouseButtonEvent event) {
        if (!enabled) return;
        if (event.isPressed()) {
            useMouseAndKeyboard();
        }
    }

    @Override
    public void onKeyEvent(KeyInputEvent event) {
        if (!enabled) return;
        if (event.isPressed()) {
            useMouseAndKeyboard();
        }
    }

    @Override
    public void onTouchEvent(TouchEvent event) {
    }
}
