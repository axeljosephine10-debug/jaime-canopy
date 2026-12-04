package com.mygame;

import com.jme3.app.SimpleApplication;
import com.jme3.font.BitmapText;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.scene.Geometry;
import com.jme3.scene.VertexBuffer;
import com.jme3.scene.shape.Quad;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.Label;
import com.simsilica.lemur.component.QuadBackgroundComponent;

/**
 * A compact, resolution-aware HUD and an on-demand control guide.
 */
final class GameHud {
    private static final ColorRGBA PANEL = new ColorRGBA(.035f, .055f, .038f, .88f);
    private static final ColorRGBA SLOT = new ColorRGBA(.055f, .085f, .058f, .91f);
    private static final ColorRGBA SELECTED = new ColorRGBA(.22f, .30f, .12f, .97f);
    private static final ColorRGBA TEXT = new ColorRGBA(.94f, .94f, .82f, 1f);
    private static final ColorRGBA GOLD = new ColorRGBA(1f, .8f, .32f, 1f);
    private static final ColorRGBA VINE_READY = new ColorRGBA(.56f, 1f, .50f, 1f);
    private final SimpleApplication app;
    private final Node root = new Node("game-hud");
    private final Node gameplayOverlay = new Node("gameplay-overlay");
    private final Container help = new Container();
    private static final String[][] KEYBOARD_GUIDE = { { "W A S D", "Move", "MOUSE", "Look" },
            { "SPACE", "Jump", "RMB", "Vine / place" },
            { "BANANA + RMB", "Hold to swing", "GREEN +", "Vine in range" },
            { "WHEEL / 1-8", "Select", "C", "Craft" }, { "LEFT CLICK", "Throw / mine", "F", "Place (alt)" },
            { "E", "Eat banana", "Q / T", "Shape / turn" }, { "F5", "Save", "F9 TWICE", "Load save" },
            { "F8 TWICE", "Recover", "R TWICE", "Restart" }, { "P", "Pause", "F1", "Close guide" },
            { "F2 / UP", "Map", "M / [ ]", "Sound" }, { "ESC", "Pause / back", "F3", "Render stats" } };
    private static final String[][] GAMEPAD_GUIDE = { { "LEFT STICK", "Move", "RIGHT STICK", "Look" },
            { "A", "Jump", "LT", "Vine / place" },
            { "BANANA + LT", "Hold to swing", "GREEN +", "Vine in range" },
            { "LB / RB", "Select", "B", "Craft" }, { "RT", "Throw / mine", "X", "Place (alt)" },
            { "Y", "Eat banana", "DPAD L / R", "Shape / turn" },
            { "START / BACK", "Pause / back", "A", "Close guide" },
            { "DPAD / A", "Menu select", "DPAD UP", "Map" }, { "", "", "", "" }, { "", "", "", "" },
            { "", "", "", "" } };
    private final Label[][] guideItems = new Label[KEYBOARD_GUIDE.length][4];
    private final Label guideTitle;
    private boolean gamepadHints;
    private final Label message, selectedDescription;
    private final Label pauseLabel;
    private final PauseMenu pauseMenu;
    private final GraphicsMenu graphicsMenu;
    private boolean graphicsVisible;
    private final RoundResultMenu resultMenu;
    private final StartMenu startMenu;
    private final DamageIndicator damageIndicator;
    private final CanopyChart chart;
    private final HeartMeter hearts;
    private final Label[] slots = new Label[8];
    private final Geometry[] icons = new Geometry[8];
    private final Geometry[] selectionAccents = new Geometry[8];
    private final Geometry[] slotFrames = new Geometry[8];
    private final QuadBackgroundComponent[] slotBackgrounds = new QuadBackgroundComponent[8];
    private final BitmapText cross;
    private boolean helpVisible;
    private boolean opening;
    private boolean vineTarget;
    private boolean cursorEventsRequested;
    private boolean enabled = true;
    private float hitFeedback;

    GameHud(SimpleApplication app, java.util.function.Consumer<String> action,
            com.jme3.texture.Texture palePlankTexture, com.jme3.texture.Texture thatchTexture) {
        this.app = app;
        app.getGuiNode().attachChild(root);
        root.attachChild(gameplayOverlay);
        chart = new CanopyChart(app.getAssetManager(), root);
        damageIndicator = new DamageIndicator(app.getAssetManager(), root);
        pauseMenu = new PauseMenu(action);
        graphicsMenu = new GraphicsMenu(action);
        root.attachChild(pauseMenu.spatial());
        root.attachChild(graphicsMenu.spatial());
        resultMenu = new RoundResultMenu(action);
        root.attachChild(resultMenu.spatial());
        startMenu = new StartMenu(action);
        root.attachChild(startMenu.spatial());
        hearts = new HeartMeter(app.getAssetManager(), gameplayOverlay);
        message = label("", 17f, TEXT);
        message.setBackground(new QuadBackgroundComponent(PANEL));
        UiPadding.apply(message, 4, 6, 4, 6);
        gameplayOverlay.attachChild(message);
        selectedDescription = label("", 15f, TEXT);
        selectedDescription.setBackground(new QuadBackgroundComponent(PANEL));
        UiPadding.apply(selectedDescription, 3, 5, 3, 5);
        gameplayOverlay.attachChild(selectedDescription);
        pauseLabel = label("PAUSED  |  P PAUSE  |  F1 GUIDE", 18f, GOLD);
        pauseLabel.setBackground(new QuadBackgroundComponent(PANEL));
        pauseLabel.setCullHint(Spatial.CullHint.Always);
        root.attachChild(pauseLabel);
        com.jme3.asset.TextureKey iconKey = new com.jme3.asset.TextureKey(
                "Interface/Icons/inventory-atlas.png", true);
        com.jme3.texture.Texture atlas = app.getAssetManager().loadTexture(iconKey);
        atlas.setMinFilter(com.jme3.texture.Texture.MinFilter.Trilinear);
        Material iconMaterial = new Material(app.getAssetManager(), "Common/MatDefs/Misc/Unshaded.j3md");
        iconMaterial.setTexture("ColorMap", atlas);
        iconMaterial.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);
        Material accentMaterial = new Material(app.getAssetManager(), "Common/MatDefs/Misc/Unshaded.j3md");
        accentMaterial.setColor("Color", GOLD);
        Material frameMaterial = new Material(app.getAssetManager(), "Common/MatDefs/Misc/Unshaded.j3md");
        frameMaterial.setColor("Color", new ColorRGBA(.35f, .27f, .13f, 1f));
        for (int i = 0; i < slots.length; i++) {
            slotFrames[i] = new Geometry("inventory-frame-" + i, new Quad(74, 58));
            slotFrames[i].setMaterial(frameMaterial);
            gameplayOverlay.attachChild(slotFrames[i]);
            slots[i] = label("", 14f, TEXT);
            slots[i].setPreferredSize(new Vector3f(70, 54, 0));
            UiPadding.apply(slots[i], 3, 4, 3, 4);
            slotBackgrounds[i] = new QuadBackgroundComponent(SLOT.clone());
            slots[i].setBackground(slotBackgrounds[i]);
            gameplayOverlay.attachChild(slots[i]);
            Quad quad = new Quad(32, 32);
            if (i < 6) {
                int atlasIndex = i < 4 ? i : i == 4 ? 1 : 2;
                float u = (atlasIndex % 2) * .5f, v = atlasIndex < 2 ? .5f : 0f;
                quad.clearBuffer(VertexBuffer.Type.TexCoord);
                quad.setBuffer(VertexBuffer.Type.TexCoord, 2,
                        new float[] { u, v, u + .5f, v, u + .5f, v + .5f, u, v + .5f });
            }
            icons[i] = new Geometry("inventory-icon-" + i, quad);
            Material icon = iconMaterial;
            if (i == 4 || i == 5) {
                icon = iconMaterial.clone();
                icon.setColor("Color",
                        i == 4 ? new ColorRGBA(1f, .9f, .6f, 1f) : new ColorRGBA(1f, .6f, .2f, 1f));
            } else if (i >= 6) {
                icon = iconMaterial.clone();
                icon.setTexture("ColorMap", i == 6 ? palePlankTexture : thatchTexture);
                if (i == 7) icon.setColor("Color", new ColorRGBA(1f, .9f, .65f, 1f));
            }
            icons[i].setMaterial(icon);
            gameplayOverlay.attachChild(icons[i]);
            selectionAccents[i] = new Geometry("selected-slot-accent-" + i, new Quad(70, 3));
            selectionAccents[i].setMaterial(accentMaterial);
            gameplayOverlay.attachChild(selectionAccents[i]);
        }
        help.setBackground(new QuadBackgroundComponent(PANEL));
        UiPadding.apply(help, 8, 10, 8, 10);
        guideTitle = label("CONTROLS  /  F1, ESC OR ENTER TO CLOSE", 18f, GOLD);
        help.addChild(guideTitle);
        Container guide = new Container();
        guide.setBackground(null);
        for (int row = 0; row < KEYBOARD_GUIDE.length; row++) for (int column = 0; column < 4; column++) {
            Label item = label(KEYBOARD_GUIDE[row][column], 14f, column % 2 == 0 ? GOLD : TEXT);
            item.setPreferredSize(new Vector3f(column % 2 == 0 ? 85 : 103, 23, 0));
            UiPadding.apply(item, 3, 3, 3, 3);
            guide.addChild(item, row, column);
            guideItems[row][column] = item;
        }
        help.addChild(guide);
        help.setCullHint(Spatial.CullHint.Always);
        root.attachChild(help);
        cross = new BitmapText(app.getAssetManager().loadFont("Interface/Fonts/Default.fnt"));
        cross.setText("+");
        cross.setSize(23);
        cross.setColor(TEXT);
        gameplayOverlay.attachChild(cross);
    }

    private static Label label(String text, float size, ColorRGBA color) {
        Label label = new Label(text);
        label.setBackground(null);
        label.setFontSize(size);
        label.setColor(color);
        return label;
    }

    void toggleHelp() {
        helpVisible = !helpVisible;
        help.setCullHint(helpVisible ? Spatial.CullHint.Inherit : Spatial.CullHint.Always);
    }

    boolean isHelpVisible() {
        return helpVisible;
    }

    boolean isChartVisible() {
        return chart.isVisible();
    }

    void setChartVisible(boolean visible) {
        chart.setVisible(visible);
    }

    void updateChart(int version, Vector3f position, Vector3f direction) {
        float scale = root.getLocalScale().x;
        chart.update(app.getCamera().getWidth() / scale, app.getCamera().getHeight() / scale, scale, version,
                position, direction, gamepadHints);
    }

    void setOpening(boolean opening) {
        this.opening = opening;
        gameplayOverlay.setCullHint(opening ? Spatial.CullHint.Always : Spatial.CullHint.Inherit);
    }

    void setStartMessage(String text) {
        startMenu.setMessage(text);
    }

    void moveStartSelection(int direction) {
        startMenu.moveSelection(direction);
    }

    String selectedStartAction() {
        return startMenu.selectedAction();
    }

    void movePauseSelection(int direction) {
        pauseMenu.moveSelection(direction);
    }

    String selectedPauseAction() {
        return pauseMenu.selectedAction();
    }

    void setGraphicsSettings(GraphicsSettings settings) {
        graphicsMenu.setSettings(settings);
    }

    void setGraphicsVisible(boolean visible) {
        graphicsVisible = visible;
    }

    boolean graphicsVisible() {
        return graphicsVisible;
    }

    void moveGraphicsSelection(int direction) {
        graphicsMenu.moveSelection(direction);
    }

    String selectedGraphicsAction() {
        return graphicsMenu.selectedAction();
    }

    void setExpansionAvailable(boolean available) {
        pauseMenu.setExpansionAvailable(available);
    }

    void setExpansionMessage(String message) {
        pauseMenu.setExpansionMessage(message);
    }

    void setPauseState(boolean manuallyPaused, boolean paused, boolean ended) {
        boolean startVisible = opening && !helpVisible && !graphicsVisible;
        boolean menuVisible = manuallyPaused && !helpVisible && !opening && !graphicsVisible;
        boolean graphicsMenuVisible = (opening || manuallyPaused) && !helpVisible && graphicsVisible;
        boolean resultVisible = ended && !paused;
        startMenu.setVisible(startVisible);
        pauseMenu.setVisible(menuVisible);
        graphicsMenu.setVisible(graphicsMenuVisible);
        resultMenu.setVisible(resultVisible);
        attachWhenVisible(startMenu.spatial(), root, startVisible);
        attachWhenVisible(pauseMenu.spatial(), root, menuVisible);
        attachWhenVisible(graphicsMenu.spatial(), root, graphicsMenuVisible);
        attachWhenVisible(resultMenu.spatial(), root, resultVisible);
        attachWhenVisible(cross, gameplayOverlay, !paused && !ended);
        cross.setCullHint(paused || ended ? Spatial.CullHint.Always : Spatial.CullHint.Inherit);
        pauseLabel.setCullHint(paused && !menuVisible && !graphicsMenuVisible && !opening
                && !chart.isVisible() ? Spatial.CullHint.Inherit : Spatial.CullHint.Always);
        setCursorEvents(startVisible || menuVisible || graphicsMenuVisible || resultVisible);
    }

    private void attachWhenVisible(Spatial spatial, Node parent, boolean visible) {
        if (visible && spatial.getParent() == null) parent.attachChild(spatial);
        else if (!visible) spatial.removeFromParent();
    }

    void setEnabled(boolean enabled, boolean manuallyPaused, boolean paused, boolean ended) {
        this.enabled = enabled;
        root.setCullHint(enabled ? Spatial.CullHint.Inherit : Spatial.CullHint.Always);
        if (enabled) setPauseState(manuallyPaused, paused, ended);
        else setCursorEvents(false);
    }

    private void setCursorEvents(boolean enabled) {
        enabled = enabled && this.enabled;
        if (cursorEventsRequested == enabled) return;
        com.simsilica.lemur.GuiGlobals.getInstance().setCursorEventsEnabled(enabled);
        cursorEventsRequested = enabled;
    }

    void showHit() {
        hitFeedback = .22f;
        cross.setText("X");
        cross.setColor(GOLD);
    }

    void showDamage(Vector3f source) {
        damageIndicator.show(source);
    }

    void clearDamage() {
        damageIndicator.clear();
    }

    void setVineTarget(boolean available) {
        vineTarget = available;
        if (hitFeedback <= 0) {
            cross.setColor(available ? VINE_READY : TEXT);
        }
    }

    void updateFeedback(float dt) {
        damageIndicator.advance(dt);
        if (hitFeedback <= 0) return;
        hitFeedback = Math.max(0, hitFeedback - dt);
        if (hitFeedback == 0) {
            cross.setText("+");
            setVineTarget(vineTarget);
        }
    }

    void update(int hp, int enemies, int bananas, int wood, int leaves, int planks, int paleWood,
            int warmLeaves, int palePlanks, int thatch, int selected, String shape, String notice,
            boolean ended, String audioStatus, float audioVolume, boolean gamepad) {
        float scale = Math.min(1f,
                Math.min(app.getCamera().getWidth() / 1024f, app.getCamera().getHeight() / 600f));
        scale = Math.max(.45f, scale);
        root.setLocalScale(scale);
        float width = app.getCamera().getWidth() / scale, height = app.getCamera().getHeight() / scale;
        damageIndicator.layout(app.getCamera(), width, height);
        startMenu.setGamepadHints(gamepad);
        startMenu.update(width, height, scale);
        pauseMenu.update(width, height, scale, audioStatus, audioVolume, gamepad);
        graphicsMenu.update(width, height, scale, gamepad);
        resultMenu.update(width, height, scale, hp > 0, gamepad);
        if (gamepadHints != gamepad) {
            gamepadHints = gamepad;
            guideTitle.setText(
                    gamepad ? "CONTROLS  /  BACK OR A TO CLOSE" : "CONTROLS  /  F1, ESC OR ENTER TO CLOSE");
            String[][] rows = gamepad ? GAMEPAD_GUIDE : KEYBOARD_GUIDE;
            for (int row = 0; row < rows.length; row++)
                for (int column = 0; column < 4; column++) guideItems[row][column].setText(rows[row][column]);
        }
        hearts.update(hp, width * .5f);
        pauseLabel.setText(helpVisible ? "PAUSED" : "PAUSED  |  P RESUME");
        pauseLabel.setLocalTranslation(width * .5f - (helpVisible ? 35 : 100), height - 75, 4);
        help.setLocalTranslation(Math.max(18, width - 18 - help.getPreferredSize().x), height - 60, 2);
        String[] names = { "BANANAS", "WOOD", "LEAVES", "PLANKS", "PALE WOOD", "AMBER LEAF", "PALE PLANK",
                "THATCH" };
        int[] counts = { bananas, wood, leaves, planks, paleWood, warmLeaves, palePlanks, thatch };
        float barLeft = (width - (slots.length * 76 - 4)) * .5f;
        for (int i = 0; i < slots.length; i++) {
            slots[i].setText((i + 1) + "\n" + counts[i]);
            slotFrames[i].setLocalTranslation(barLeft + i * 76 - 2, 39, .5f);
            slots[i].setLocalTranslation(barLeft + i * 76, 95, 1);
            icons[i].setLocalTranslation(barLeft + i * 76 + 34, 49, 3);
            selectionAccents[i].setLocalTranslation(barLeft + i * 76, 92, 4);
            selectionAccents[i]
                    .setCullHint(i + 1 == selected ? Spatial.CullHint.Inherit : Spatial.CullHint.Always);
            slotBackgrounds[i].setColor(i + 1 == selected ? SELECTED : SLOT);
        }
        String action = selected == 1 ? (gamepad ? "RT: THROW  |  HOLD LT: VINE  |  Y: EAT"
                                                 : "LMB: THROW  |  HOLD RMB: VINE  |  E: EAT")
                                      : (gamepad ? "HOLD RT: MINE  |  LT / X: PLACE"
                                                 : "HOLD LMB: MINE  |  RMB / F: PLACE");
        if (selected == 2) action += gamepad ? "  |  DPAD: SHAPE / TURN" : "  |  Q: SHAPE  |  T: ROTATE";
        else if (selected == 7 || selected == 8)
            action += gamepad ? "  |  DPAD LEFT: SHAPE" : "  |  Q: SHAPE";
        String craft = gamepad ? "  |  B: " : "  |  C: ";
        if (selected == 2 || selected == 4) action += craft + "1 WOOD > 2 PLANKS";
        else if (selected == 5 || selected == 7) action += craft + "1 PALE WOOD > 2 PLANKS";
        else if (selected == 3 || selected == 6 || selected == 8) action += craft + "2 LEAVES > 1 THATCH";
        selectedDescription.setText(names[selected - 1] + "  |  "
                + (selected == 2 || selected == 7 || selected == 8 ? shape.toUpperCase() + "  |  " : "")
                + action);
        float hintWidth = selectedDescription.getPreferredSize().x;
        float hintScale = hintWidth > 0 ? Math.min(1f, Math.max(1f, width - 16f) / hintWidth) : 1f;
        selectedDescription.setLocalScale(hintScale);
        float hintLeft = Math.max(8f, Math.min(barLeft, width - hintWidth * hintScale - 8f));
        selectedDescription.setLocalTranslation(hintLeft, 121, 1);
        message.setText(notice.isEmpty() ? "" : notice);
        message.setCullHint(notice.isEmpty() || ended ? Spatial.CullHint.Always : Spatial.CullHint.Inherit);
        message.setLocalTranslation((width - message.getPreferredSize().x) * .5f, height - 18, 3);
        cross.setLocalTranslation(width * .5f - 5, height * .5f + 8, 2);
    }

    void cleanup() {
        setCursorEvents(false);
        root.removeFromParent();
    }
}
