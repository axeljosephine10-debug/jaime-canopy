package com.mygame;

import com.mygame.terrain.WorldState;

import com.jme3.app.SimpleApplication;
import com.jme3.app.StatsAppState;
import com.jme3.input.KeyInput;
import com.jme3.input.controls.KeyTrigger;
import com.jme3.input.controls.ActionListener;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import java.util.ArrayList;

/**
 * Entry point; gameplay lives in its own state.
 */
public class Main extends SimpleApplication {
    private final Node rendererStats = new Node("renderer-statistics");
    private StatsAppState statistics;
    private boolean statisticsAttached;

    @Override
    public void loseFocus() {
        super.loseFocus();
        MonkeyGame game = stateManager.getState(MonkeyGame.class);
        if (game != null && game.isInitialized()) game.pauseForFocusLoss();
    }

    @Override
    public void simpleInitApp() {
        com.simsilica.lemur.GuiGlobals.initialize(this);
        com.simsilica.lemur.GuiGlobals.getInstance().setCursorEventsEnabled(false);
        setDisplayFps(true);
        setDisplayStatView(true);
        statistics = stateManager.getState(StatsAppState.class);
        // Escape belongs to the game menu, not the engine's default quit action.
        inputManager.deleteMapping("SIMPLEAPP_Exit");
        // F5 is the game's save shortcut; give the engine's stats toggle its own key.
        inputManager.deleteMapping("SIMPLEAPP_HideStats");
        inputManager.addMapping("toggleRendererStats", new KeyTrigger(KeyInput.KEY_F3));
        inputManager.addListener((ActionListener) (name, pressed, tpf) -> {
            if (pressed) statistics.toggleStats();
        }, "toggleRendererStats");
        guiNode.attachChild(rendererStats);
        positionStatistics();
        stateManager.attach(new AudioState());
        stateManager.attach(new SkyState());
        stateManager.attach(new GraphicsState());
        stateManager.attach(new WorldState());
        stateManager.attach(new InputState());
        stateManager.attach(new HudState());
        stateManager.attach(new MonkeyGame());
    }

    @Override
    public void simpleUpdate(float tpf) {
        positionStatistics();
    }

    private void positionStatistics() {
        if (statistics == null || statistics.getFpsText() == null || statistics.getStatsView() == null)
            return;
        if (!statisticsAttached) {
            for (Spatial child : new ArrayList<>(guiNode.getChildren())) {
                if (child == statistics.getFpsText() || child == statistics.getStatsView()
                        || "StatsDarken".equals(child.getName()))
                    rendererStats.attachChild(child);
            }
            statisticsAttached = true;
        }
        float height = statistics.getFpsText().getLineHeight() + statistics.getStatsView().getHeight();
        rendererStats.setLocalTranslation(0, Math.max(0, cam.getHeight() - height - 8), 0);
    }
}
