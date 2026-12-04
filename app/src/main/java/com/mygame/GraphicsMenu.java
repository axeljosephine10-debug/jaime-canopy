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
 * Graphics options, usable with mouse or controller navigation.
 */
final class GraphicsMenu {
    private static final ColorRGBA TEXT = new ColorRGBA(.95f, .95f, .84f, 1f);
    private static final ColorRGBA GOLD = new ColorRGBA(1f, .80f, .32f, 1f);
    private final Container panel = new Container();
    private final String[] actions = { "graphicsSun", "graphicsLantern", "graphicsBloom", "graphicsFxaa",
            "graphicsAo", "graphicsScattering", "graphicsShadowBudget", "graphicsShadowResolution",
            "graphicsVsync", "graphicsFullscreen", "graphicsMotionBlur", "graphicsBack" };
    private final Button[] buttons = new Button[actions.length];
    private final Label hint = new Label("");
    private String[] labels = new String[actions.length];
    private int selected;
    private boolean gamepad, navigationUsed;

    GraphicsMenu(Consumer<String> action) {
        panel.setName("graphics-menu");
        panel.setBackground(new QuadBackgroundComponent(new ColorRGBA(.025f, .055f, .035f, .97f)));
        UiPadding.apply(panel, 12, 14, 12, 14);
        Label title = new Label("GRAPHICS SETTINGS");
        title.setBackground(null);
        title.setFontSize(22);
        title.setColor(GOLD);
        title.setTextHAlignment(HAlignment.Center);
        panel.addChild(title);
        Label subtitle = new Label("CUSTOMIZE YOUR VIEW");
        subtitle.setBackground(null);
        subtitle.setFontSize(12);
        subtitle.setColor(TEXT);
        subtitle.setTextHAlignment(HAlignment.Center);
        panel.addChild(subtitle);
        PauseMenu.space(panel, 8);
        for (int i = 0; i < buttons.length; i++) {
            final String command = actions[i];
            Button button = new Button("");
            button.setName("settings-" + command);
            button.setPreferredSize(new Vector3f(300, 34, 0));
            UiPadding.apply(button, 5, 10, 5, 10);
            button.setColor(TEXT);
            button.setHighlightColor(GOLD);
            button.setFontSize(15);
            button.addClickCommands(source -> action.accept(command));
            buttons[i] = button;
            panel.addChild(button);
            PauseMenu.space(panel, 4);
        }
        hint.setBackground(null);
        hint.setFontSize(12);
        hint.setColor(TEXT);
        hint.setTextHAlignment(HAlignment.Center);
        panel.addChild(hint);
        panel.setCullHint(Spatial.CullHint.Always);
    }

    Spatial spatial() {
        return panel;
    }

    void setVisible(boolean visible) {
        panel.setCullHint(visible ? Spatial.CullHint.Inherit : Spatial.CullHint.Always);
    }

    void moveSelection(int direction) {
        selected = Math.floorMod(selected + direction, buttons.length);
        navigationUsed = true;
        refresh();
    }

    String selectedAction() {
        return actions[selected];
    }

    void setSettings(GraphicsSettings settings) {
        labels = new String[] { "SUN SHADOWS: " + on(settings.sun),
                "LANTERN SHADOWS: " + on(settings.lantern), "BLOOM: " + on(settings.bloom),
                "ANTI-ALIASING (FXAA): " + on(settings.fxaa),
                "AMBIENT OCCLUSION: " + new String[] { "OFF", "SOFT", "STRONG" }[settings.ambientOcclusion],
                "LIGHT SCATTERING: " + new String[] { "OFF", "SOFT", "STRONG" }[settings.lightScattering],
                "SHADOW VIEWS / FRAME: " + settings.shadowViewsPerFrame,
                "SHADOW MAP: " + settings.shadowMapSize + " x " + settings.shadowMapSize,
                "V-SYNC: " + on(settings.vsync), "FULLSCREEN: " + on(settings.fullscreen),
                "MOTION BLUR: " + on(settings.motionBlur), "BACK" };
        refresh();
    }

    private static String on(boolean value) {
        return value ? "ON" : "OFF";
    }

    private void refresh() {
        for (int i = 0; i < buttons.length; i++) {
            boolean highlighted = (gamepad || navigationUsed) && selected == i;
            buttons[i].setText((highlighted ? ">  " : "") + (labels[i] == null ? "" : labels[i]));
            buttons[i].setBackground(
                    new QuadBackgroundComponent(highlighted ? new ColorRGBA(.24f, .32f, .14f, .98f)
                                                            : new ColorRGBA(.12f, .18f, .10f, .96f)));
        }
        hint.setText(gamepad ? "DPAD UP / DOWN  |  A SELECT" : "CLICK TO CHANGE  |  ESC: BACK");
    }

    void update(float width, float height, float parentScale, boolean usingGamepad) {
        if (gamepad != usingGamepad) {
            gamepad = usingGamepad;
            refresh();
        }
        Vector3f size = panel.getPreferredSize();
        float scale = Math.min(1f / parentScale,
                Math.min(Math.max(1f, width - 16f) / size.x, Math.max(1f, height - 16f) / size.y));
        panel.setLocalScale(scale);
        panel.setLocalTranslation((width - size.x * scale) * .5f, (height + size.y * scale) * .5f, 5);
    }
}
