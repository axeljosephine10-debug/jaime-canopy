package com.mygame;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.texture.Texture;

/**
 * Owns the round's interface and its cursor-event and feedback lifecycles.
 */
final class HudState extends BaseAppState {
    private SimpleApplication app;
    private MonkeyGame game;
    private GameHud hud;

    @Override
    protected void initialize(Application application) {
        app = (SimpleApplication) application;
    }

    /**
     * Create the interface once the round has prepared its inventory textures.
     */
    GameHud configure(MonkeyGame game, Texture palePlanks, Texture thatch) {
        if (hud != null) throw new IllegalStateException("HudState already configured");
        this.game = game;
        hud = new GameHud(app, action -> {
            if (isEnabled() && game.isEnabled()) game.onHudAction(action);
        }, palePlanks, thatch);
        if (!isEnabled()) hud.setEnabled(false, false, false, false);
        return hud;
    }

    /**
     * Synchronize interface visibility with the active round and this state.
     */
    void setGameVisible(boolean visible, boolean manuallyPaused, boolean paused, boolean ended) {
        if (hud != null) hud.setEnabled(isEnabled() && visible, manuallyPaused, paused, ended);
    }

    @Override
    public void update(float tpf) {
        if (isEnabled() && hud != null && game.isInitialized() && game.isEnabled()
                && !game.isSimulationPaused())
            hud.updateFeedback(Math.min(tpf, .05f));
    }

    @Override
    protected void onEnable() {
        if (hud != null && game.isInitialized()) setGameVisible(game.isEnabled(), game.isManuallyPaused(),
                game.isSimulationPaused(), game.isRoundEnded());
    }

    @Override
    protected void onDisable() {
        if (hud != null) hud.setEnabled(false, false, false, false);
    }

    @Override
    protected void cleanup(Application application) {
        if (hud != null) hud.cleanup();
        hud = null;
        game = null;
    }
}
