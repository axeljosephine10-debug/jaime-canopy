package com.mygame;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.util.SkyFactory;
import com.jme3.math.Vector3f;

/**
 * Owns the HDR sky, its baked environment probe and decorative wildlife.
 */
final class SkyState extends BaseAppState {
    // Direction of the moon in the 4K HDR panorama, accounting for the inverted sky sphere and texture flip.
    static final Vector3f MOON_DIRECTION = new Vector3f(-.777f, .293f, -.556f).normalizeLocal();
    private final boolean night = Boolean.parseBoolean(System.getProperty("jaimecanopy.night", "true"));
    private Node root;
    private Spatial sky;
    private AmbientSkyProbe skyProbe;
    private DecorativeBirds birds;

    String texturePath() {
        return night ? "Textures/Sky/kloppenheim-night-4k.hdr" : "Textures/Sky/kloppenheim.hdr";
    }

    @Override
    protected void initialize(Application application) {
        SimpleApplication app = (SimpleApplication) application;
        root = app.getRootNode();
        sky = SkyFactory.createSky(app.getAssetManager(), texturePath(), SkyFactory.EnvMapType.EquirectMap);
        root.attachChild(sky);
        birds = new DecorativeBirds(app.getAssetManager(), root);
        skyProbe = new AmbientSkyProbe(app.getAssetManager(), 128, night ? .38f : 1f, night ? .55f : 1f);
        skyProbe.tag(sky);
        skyProbe.getArea().setRadius(256f);
        root.addControl(skyProbe);
    }

    @Override
    public void update(float tpf) {
        MonkeyGame game = getState(MonkeyGame.class);
        if (game != null && game.isInitialized() && game.isEnabled() && !game.isSimulationPaused())
            birds.update(Math.min(tpf, .05f));
    }

    @Override
    protected void onEnable() {
        sky.setCullHint(Spatial.CullHint.Inherit);
        birds.setVisible(true);
        skyProbe.setEnabled(true);
        if (skyProbe.isReady()) root.addLight(skyProbe);
    }

    @Override
    protected void onDisable() {
        skyProbe.setEnabled(false);
        root.removeLight(skyProbe);
        birds.setVisible(false);
        sky.setCullHint(Spatial.CullHint.Always);
    }

    @Override
    protected void cleanup(Application application) {
        root.removeControl(skyProbe);
        root.removeLight(skyProbe);
        sky.removeFromParent();
        birds.cleanup();
    }
}
