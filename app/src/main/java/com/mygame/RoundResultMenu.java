package com.mygame;

import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.scene.Spatial;
import com.simsilica.lemur.Button;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.HAlignment;
import com.simsilica.lemur.Label;
import com.simsilica.lemur.component.QuadBackgroundComponent;
import java.util.function.Consumer;

/**
 * Round outcome and non-destructive navigation back into play.
 */
final class RoundResultMenu {
    private static final ColorRGBA TEXT = new ColorRGBA(.95f, .95f, .84f, 1);
    private static final ColorRGBA GOLD = new ColorRGBA(1, .80f, .32f, 1);
    private final Container panel = new Container();
    private final Label title, description, hint;
    private final Button resume, restart, controls;

    RoundResultMenu(Consumer<String> action) {
        panel.setName("round-result");
        panel.setBackground(new QuadBackgroundComponent(new ColorRGBA(.025f, .055f, .035f, .96f)));
        UiPadding.apply(panel, 14, 16, 14, 16);
        title = label("", 23, GOLD);
        description = label("", 15, TEXT);
        panel.addChild(title);
        panel.addChild(description);
        PauseMenu.space(panel, 10);
        resume = button("CONTINUE EXPLORING  [ENTER]", "resultContinue", action);
        panel.addChild(resume);
        PauseMenu.space(panel, 4);
        restart = button("PLAY AGAIN  [R]", "resultRestart", action);
        panel.addChild(restart);
        PauseMenu.space(panel, 4);
        controls = button("CONTROLS  [F1]", "help", action);
        panel.addChild(controls);
        PauseMenu.space(panel, 8);
        hint = label("F9 TWICE: LOAD  |  ESC: MENU", 12, TEXT);
        panel.addChild(hint);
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
        button.setName("result-" + name);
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

    Spatial spatial() {
        return panel;
    }

    void setVisible(boolean visible) {
        panel.setCullHint(visible ? Spatial.CullHint.Inherit : Spatial.CullHint.Always);
    }

    void update(float width, float height, float parentScale, boolean victory, boolean gamepad) {
        title.setText(victory ? "CANOPY SECURED" : "DEFEATED");
        description.setText(victory ? "The canopy is safe" : "Try again when you are ready");
        resume.setEnabled(victory);
        resume.setCullHint(victory ? Spatial.CullHint.Inherit : Spatial.CullHint.Always);
        resume.setText(gamepad ? "CONTINUE EXPLORING  [A]" : "CONTINUE EXPLORING  [ENTER]");
        restart.setText(gamepad ? (victory ? "PLAY AGAIN  [X]" : "PLAY AGAIN  [A / X]") : "PLAY AGAIN  [R]");
        controls.setText(gamepad ? "CONTROLS" : "CONTROLS  [F1]");
        hint.setText(gamepad ? "START / BACK: MENU" : "F9 TWICE: LOAD  |  ESC: MENU");
        Vector3f size = panel.getPreferredSize();
        float scale = Math.min(1f / parentScale,
                Math.min(Math.max(1f, width - 16f) / size.x, Math.max(1f, height - 16f) / size.y));
        panel.setLocalScale(scale);
        panel.setLocalTranslation((width - size.x * scale) * .5f, (height + size.y * scale) * .5f, 5);
    }
}
