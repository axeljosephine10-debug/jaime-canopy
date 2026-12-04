package com.mygame;

import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.scene.Spatial;
import com.simsilica.lemur.Button;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.HAlignment;
import com.simsilica.lemur.Label;
import com.simsilica.lemur.Panel;
import com.simsilica.lemur.Slider;
import com.simsilica.lemur.Axis;
import com.simsilica.lemur.DefaultRangedValueModel;
import com.simsilica.lemur.component.QuadBackgroundComponent;
import java.util.function.Consumer;

/**
 * Mouse-operated pause controls. Gameplay state and actions remain owned by MonkeyGame.
 */
final class PauseMenu {
    private static final ColorRGBA TEXT = new ColorRGBA(.95f, .95f, .84f, 1f);
    private static final ColorRGBA GOLD = new ColorRGBA(1f, .80f, .32f, 1f);
    private final Container panel = new Container();
    private final Container expansionSection = new Container();
    private final Button[] choices = new Button[8];
    private final String[] actions = { "pause", "help", "save", "mute", "volumeFocus", "graphicsOpen",
            "expandWorld", "pauseExit" };
    private final DefaultRangedValueModel volumeModel = new DefaultRangedValueModel(0, 1, .7);
    private final Slider volumeSlider = new Slider(volumeModel, Axis.X);
    private final Consumer<String> action;
    private double lastVolume = .7;
    private final Label hint;
    private int selected;
    private boolean gamepadHints;
    private boolean navigationUsed;
    private String currentSound = "", expansionMessage;
    private boolean expansionAvailable;

    PauseMenu(Consumer<String> action) {
        this.action = action;
        panel.setName("pause-menu");
        panel.setBackground(new QuadBackgroundComponent(new ColorRGBA(.025f, .055f, .035f, .96f)));
        UiPadding.apply(panel, 12, 14, 12, 14);
        Label title = new Label("PAUSED");
        title.setBackground(null);
        title.setFontSize(22);
        title.setColor(GOLD);
        title.setTextHAlignment(HAlignment.Center);
        panel.addChild(title);
        Label subtitle = new Label("CANOPY / TAKE A BREATH");
        subtitle.setBackground(null);
        subtitle.setFontSize(12);
        subtitle.setColor(TEXT);
        subtitle.setTextHAlignment(HAlignment.Center);
        panel.addChild(subtitle);
        space(panel, 8);
        choices[0] = button("RESUME  [P / ESC]", "pause", action);
        panel.addChild(choices[0]);
        space(panel, 4);
        choices[1] = button("CONTROLS  [F1]", "help", action);
        panel.addChild(choices[1]);
        space(panel, 4);
        choices[2] = button("SAVE GAME  [F5]", "save", action);
        panel.addChild(choices[2]);
        space(panel, 4);
        choices[3] = button("SOUND", "mute", action);
        panel.addChild(choices[3]);
        space(panel, 4);
        choices[4] = button("VOLUME", "volumeFocus", action);
        panel.addChild(choices[4]);
        volumeSlider.setName("pause-volume-slider");
        volumeSlider.setPreferredSize(new Vector3f(260, 25, 0));
        volumeSlider.setDelta(.05);
        volumeSlider.getRangePanel()
                .setBackground(new QuadBackgroundComponent(new ColorRGBA(.14f, .20f, .12f, 1f)));
        volumeSlider.getThumbButton().setText("");
        volumeSlider.getThumbButton().setPreferredSize(new Vector3f(18, 20, 0));
        volumeSlider.getThumbButton().setBackground(new QuadBackgroundComponent(GOLD));
        volumeSlider.getDecrementButton().setText("-");
        volumeSlider.getIncrementButton().setText("+");
        volumeSlider.getDecrementButton()
                .setBackground(new QuadBackgroundComponent(new ColorRGBA(.12f, .18f, .10f, .96f)));
        volumeSlider.getIncrementButton()
                .setBackground(new QuadBackgroundComponent(new ColorRGBA(.12f, .18f, .10f, .96f)));
        panel.addChild(volumeSlider);
        space(panel, 4);
        choices[5] = button("GRAPHICS SETTINGS", "graphicsOpen", action);
        panel.addChild(choices[5]);
        expansionSection.setBackground(null);
        panel.addChild(expansionSection);
        choices[6] = button("EXPAND WORLD", "expandWorld", action);
        choices[6].setEnabled(false);
        space(panel, 4);
        choices[7] = button("EXIT GAME", "pauseExit", action);
        panel.addChild(choices[7]);
        space(panel, 8);
        hint = new Label("F9 TWICE: LOAD  |  ESC: RESUME");
        hint.setBackground(null);
        hint.setFontSize(12);
        hint.setColor(TEXT);
        hint.setTextHAlignment(HAlignment.Center);
        panel.addChild(hint);
        panel.setCullHint(Spatial.CullHint.Always);
    }

    static void space(Container parent, float height) {
        Panel gap = new Panel();
        gap.setBackground(null);
        gap.setPreferredSize(new Vector3f(1, height, 0));
        parent.addChild(gap);
    }

    private static Button button(String text, String name, Consumer<String> action) {
        Button button = new Button(text);
        button.setName("pause-" + name);
        button.setPreferredSize(new Vector3f(260, 34, 0));
        UiPadding.apply(button, 5, 10, 5, 10);
        button.setBackground(new QuadBackgroundComponent(new ColorRGBA(.12f, .18f, .10f, .96f)));
        button.setColor(TEXT);
        button.setHighlightColor(GOLD);
        button.setFontSize(15);
        button.addClickCommands(source -> {
            if (source.isEnabled()) action.accept(name);
        });
        return button;
    }

    Spatial spatial() {
        return panel;
    }

    void setVisible(boolean visible) {
        panel.setCullHint(visible ? Spatial.CullHint.Inherit : Spatial.CullHint.Always);
    }

    void moveSelection(int direction) {
        do {
            selected = Math.floorMod(selected + direction, choices.length);
        } while (!choices[selected].isEnabled());
        navigationUsed = true;
        updateLabels();
    }

    String selectedAction() {
        return actions[selected];
    }

    void setExpansionAvailable(boolean available) {
        if (expansionAvailable == available) return;
        expansionAvailable = available;
        choices[6].setEnabled(available);
        if (available) {
            space(expansionSection, 4);
            expansionSection.addChild(choices[6]);
        } else {
            expansionSection.clearChildren();
            if (selected == 6) selected = 0;
        }
        updateLabels();
    }

    void setExpansionMessage(String message) {
        expansionMessage = message;
        updateLabels();
    }

    private void updateLabels() {
        String[] labels = gamepadHints ? new String[] { "RESUME  [START / BACK]", "CONTROLS", "SAVE GAME",
                "SOUND: " + currentSound,
                "VOLUME: " + Math.round(volumeModel.getValue() * 100) + "%  [LEFT / RIGHT]",
                "GRAPHICS SETTINGS", "EXPAND WORLD", "EXIT GAME" }
                                       : new String[] { "RESUME  [P / ESC]", "CONTROLS  [F1]",
                                               "SAVE GAME  [F5]", "SOUND: " + currentSound + "  [M]",
                                               "VOLUME: " + Math.round(volumeModel.getValue() * 100) + "%",
                                               "GRAPHICS SETTINGS", "EXPAND WORLD", "EXIT GAME" };
        for (int i = 0; i < choices.length; i++) {
            boolean highlighted = (gamepadHints || navigationUsed) && selected == i;
            choices[i].setText((highlighted ? ">  " : "") + labels[i]);
            choices[i].setBackground(
                    new QuadBackgroundComponent(highlighted ? new ColorRGBA(.24f, .32f, .14f, .98f)
                                                            : new ColorRGBA(.12f, .18f, .10f, .96f)));
        }
        hint.setText(expansionMessage != null ? expansionMessage
                                              : gamepadHints ? "DPAD UP / DOWN  |  A SELECT"
                                                             : "F9 TWICE: LOAD  |  ESC: RESUME");
    }

    void update(float width, float height, float parentScale, String audioStatus, float volume,
            boolean gamepad) {
        double sliderValue = volumeModel.getValue();
        if (Math.abs(sliderValue - lastVolume) > .0001) {
            lastVolume = sliderValue;
            action.accept("volumeSet:" + sliderValue);
            updateLabels();
        } else if (Math.abs(volume - lastVolume) > .0001) {
            lastVolume = volume;
            volumeModel.setValue(volume);
            updateLabels();
        }
        String sound = audioStatus.toUpperCase(java.util.Locale.ROOT);
        if (gamepadHints != gamepad || !sound.equals(currentSound)) {
            gamepadHints = gamepad;
            currentSound = sound;
            updateLabels();
        }
        Vector3f size = panel.getPreferredSize();
        float scale = Math.min(1f / parentScale,
                Math.min(Math.max(1f, width - 16f) / size.x, Math.max(1f, height - 16f) / size.y));
        panel.setLocalScale(scale);
        panel.setLocalTranslation((width - size.x * scale) * .5f, (height + size.y * scale) * .5f, 5);
    }
}
