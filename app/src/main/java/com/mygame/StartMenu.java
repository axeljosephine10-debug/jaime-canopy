package com.mygame;

import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.scene.Spatial;
import com.simsilica.lemur.Button;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.HAlignment;
import com.simsilica.lemur.Label;
import com.simsilica.lemur.component.QuadBackgroundComponent;
import java.nio.file.Files;
import java.util.function.Consumer;

/**
 * Entry screen for starting a round or restoring a local save.
 */
final class StartMenu {
    private static final ColorRGBA TEXT = new ColorRGBA(.95f, .95f, .84f, 1);
    private static final ColorRGBA GOLD = new ColorRGBA(1, .80f, .32f, 1);
    private final Container panel = new Container();
    private final Container expansionSection = new Container();
    private final Button resume, recover, previous, expansionBackup;
    private final Button[] choices = new Button[8];
    private final String[] names = { "startNew", "startContinue", "startRecover", "startPreviousSave",
            "startExpansionBackup", "help", "graphicsOpen", "startExit" };
    private final String[] captions = { "NEW GAME", "CONTINUE", "RECOVER AUTOSAVE", "PREVIOUS SAVE",
            "PRE-EXPANSION BACKUP", "CONTROLS  [F1]", "GRAPHICS SETTINGS", "EXIT" };
    private final Label feedback;
    private int selected;
    private boolean gamepadHints;
    private boolean showingDefaultHint = true;

    StartMenu(Consumer<String> action) {
        panel.setName("start-menu");
        panel.setBackground(new QuadBackgroundComponent(new ColorRGBA(.025f, .055f, .035f, .96f)));
        UiPadding.apply(panel, 18, 20, 18, 20);
        panel.addChild(label("JAIME'S CANOPY", 30, GOLD));
        panel.addChild(label("THE CANOPY IS YOURS", 13, TEXT));
        PauseMenu.space(panel, 12);
        choices[0] = button(captions[0], names[0], action);
        panel.addChild(choices[0]);
        PauseMenu.space(panel, 4);
        resume = button("CONTINUE", "startContinue", action);
        choices[1] = resume;
        panel.addChild(resume);
        PauseMenu.space(panel, 4);
        recover = button("RECOVER AUTOSAVE", "startRecover", action);
        choices[2] = recover;
        panel.addChild(recover);
        PauseMenu.space(panel, 4);
        previous = button(captions[3], names[3], action);
        choices[3] = previous;
        panel.addChild(previous);
        PauseMenu.space(panel, 4);
        expansionSection.setBackground(null);
        panel.addChild(expansionSection);
        expansionBackup = button(captions[4], names[4], action);
        choices[4] = expansionBackup;
        choices[5] = button(captions[5], names[5], action);
        panel.addChild(choices[5]);
        PauseMenu.space(panel, 4);
        choices[6] = button(captions[6], names[6], action);
        panel.addChild(choices[6]);
        PauseMenu.space(panel, 4);
        choices[7] = button(captions[7], names[7], action);
        panel.addChild(choices[7]);
        PauseMenu.space(panel, 8);
        feedback = label("UP / DOWN  |  ENTER", 12, TEXT);
        panel.addChild(feedback);
        refreshSlots();
        panel.setCullHint(Spatial.CullHint.Always);
    }

    private static Label label(String text, float size, ColorRGBA color) {
        Label label = new Label(text);
        label.setBackground(null);
        label.setFontSize(size);
        label.setColor(color);
        label.setTextHAlignment(HAlignment.Center);
        return label;
    }

    private static Button button(String text, String name, Consumer<String> action) {
        Button button = new Button(text);
        button.setName("start-" + name);
        button.setPreferredSize(new Vector3f(280, 36, 0));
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

    void refreshSlots() {
        setSlotAvailable(resume, Files.isRegularFile(SaveStore.defaultPath()));
        setSlotAvailable(recover, Files.isRegularFile(SaveStore.autosavePath()));
        setSlotAvailable(previous, Files.isRegularFile(SaveStore.previousManualPath()));
        boolean hasExpansionBackup;
        try {
            hasExpansionBackup = SaveStore.latestExpansionBackup() != null;
        } catch (java.io.IOException | SecurityException inaccessible) {
            hasExpansionBackup = false;
        }
        setSlotAvailable(expansionBackup, hasExpansionBackup);
        if (hasExpansionBackup && expansionBackup.getParent() == null) {
            expansionSection.addChild(expansionBackup);
            PauseMenu.space(expansionSection, 4);
        } else if (!hasExpansionBackup && expansionBackup.getParent() != null) {
            expansionSection.clearChildren();
            if (selected == 4) selected = 0;
        }
        updateSelection();
    }

    void moveSelection(int direction) {
        do {
            selected = (selected + direction + choices.length) % choices.length;
        } while (!choices[selected].isEnabled());
        updateSelection();
    }

    String selectedAction() {
        return names[selected];
    }

    private void updateSelection() {
        for (int i = 0; i < choices.length; i++) {
            choices[i].setText((i == selected ? ">  " : "   ") + captions[i]);
            if (choices[i].isEnabled()) {
                choices[i].setBackground(
                        new QuadBackgroundComponent(i == selected ? new ColorRGBA(.24f, .32f, .14f, .98f)
                                                                  : new ColorRGBA(.12f, .18f, .10f, .96f)));
            }
        }
    }

    private static void setSlotAvailable(Button button, boolean available) {
        button.setEnabled(available);
        button.setColor(available ? TEXT : new ColorRGBA(.52f, .56f, .49f, 1));
        button.setBackground(new QuadBackgroundComponent(
                available ? new ColorRGBA(.12f, .18f, .10f, .96f) : new ColorRGBA(.065f, .085f, .06f, .96f)));
    }

    void setMessage(String message) {
        showingDefaultHint = false;
        feedback.setText(message);
    }

    void setGamepadHints(boolean enabled) {
        if (gamepadHints == enabled) return;
        gamepadHints = enabled;
        captions[5] = enabled ? "CONTROLS" : "CONTROLS  [F1]";
        if (showingDefaultHint) feedback.setText(enabled ? "DPAD UP / DOWN  |  A" : "UP / DOWN  |  ENTER");
        updateSelection();
    }

    Spatial spatial() {
        return panel;
    }

    void setVisible(boolean visible) {
        panel.setCullHint(visible ? Spatial.CullHint.Inherit : Spatial.CullHint.Always);
    }

    void update(float width, float height, float parentScale) {
        Vector3f size = panel.getPreferredSize();
        float scale = Math.min(1f / parentScale,
                Math.min(Math.max(1f, width - 16f) / size.x, Math.max(1f, height - 16f) / size.y));
        panel.setLocalScale(scale);
        panel.setLocalTranslation((width - size.x * scale) * .5f, (height + size.y * scale) * .5f, 5);
    }
}
