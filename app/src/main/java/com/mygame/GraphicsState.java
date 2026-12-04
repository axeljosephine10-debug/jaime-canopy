package com.mygame;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.mygame.render.CustomRenderPipeline;
import com.mygame.render.CachedDirectionalShadowRenderer;
import com.mygame.render.CachedPointShadowRenderer;

/**
 * Owns scene lights, shadow renderers, HDR post-processing and graphics settings.
 */
final class GraphicsState extends BaseAppState {
    private final boolean night = Boolean.parseBoolean(System.getProperty("jaimecanopy.night", "true"));
    private SimpleApplication app;
    private com.jme3.light.DirectionalLight sun, fill;
    private com.jme3.light.AmbientLight ambient;
    private CachedPointShadowRenderer lanternShadows;
    private CachedDirectionalShadowRenderer sunShadows;
    private CustomRenderPipeline customPipeline;
    private GraphicsSettings graphicsSettings;
    private int windowWidth = 1280, windowHeight = 720;

    /**
     * Parse an optional shadow intensity without allowing invalid renderer values.
     */
    static float shadowIntensity(String value, float fallback) {
        if (value == null) return fallback;
        try {
            float result = Float.parseFloat(value);
            if (Float.isFinite(result)) return Math.max(0f, Math.min(1f, result));
        } catch (NumberFormatException ignored) {
            // A malformed optional setting must not prevent startup.
        }
        return fallback;
    }

    /**
     * One world-space directional snapshot covers the voxel world without a distance fade.
     */
    static CachedDirectionalShadowRenderer createSunShadows(com.jme3.asset.AssetManager assets,
            com.jme3.light.DirectionalLight light, boolean night, int mapSize) {
        CachedDirectionalShadowRenderer shadows = new CachedDirectionalShadowRenderer(assets, mapSize);
        shadows.setLight(light);
        shadows.setShadowZExtend(0f);
        shadows.setShadowZFadeLength(0f);
        shadows.setShadowIntensity(
                shadowIntensity(System.getProperty("jaimecanopy.sunShadowIntensity"), night ? .60f : .32f));
        shadows.setEdgeFilteringMode(com.jme3.shadow.EdgeFilteringMode.Bilinear);
        return shadows;
    }

    @Override
    protected void initialize(Application application) {
        app = (SimpleApplication) application;
        customPipeline = new CustomRenderPipeline(app.getAssetManager(), night, SkyState.MOON_DIRECTION);
        SkyState skyState = getState(SkyState.class);
        if (skyState == null || !skyState.isInitialized())
            throw new IllegalStateException("SkyState must be attached before GraphicsState");
        sun = new com.jme3.light.DirectionalLight();
        sun.setDirection(
                night ? SkyState.MOON_DIRECTION.negate() : new Vector3f(-.5f, -1f, -.35f).normalizeLocal());
        sun.setColor(night ? new ColorRGBA(.52f, .73f, 1.20f, 1f).mult(1.45f)
                           : new ColorRGBA(1f, .92f, .80f, 1f).mult(.85f));
        ambient = new com.jme3.light.AmbientLight();
        ambient.setColor(night ? new ColorRGBA(.16f, .20f, .28f, 1f) : new ColorRGBA(.18f, .20f, .215f, 1f));
        fill = new com.jme3.light.DirectionalLight();
        fill.setDirection(new Vector3f(-.8f, .25f, -.4f).normalizeLocal());
        fill.setColor(night ? new ColorRGBA(.14f, .18f, .28f, 1f) : new ColorRGBA(.33f, .372f, .402f, 1f));
        graphicsSettings = GraphicsSettings.load();
        lanternShadows = createPointShadows(graphicsSettings.shadowMapSize);
        sunShadows = createSunShadows(app.getAssetManager(), sun, night, graphicsSettings.shadowMapSize);
        com.mygame.terrain.WorldState world = getState(com.mygame.terrain.WorldState.class);
        if (world != null) sunShadows.setVoxelWorld(world.node());
    }

    /**
     * Creates the local-light shadow maps using the same resolution as the directional maps.
     */
    private CachedPointShadowRenderer createPointShadows(int mapSize) {
        CachedPointShadowRenderer result = new CachedPointShadowRenderer(app.getAssetManager(), mapSize);
        com.mygame.terrain.WorldState world = getState(com.mygame.terrain.WorldState.class);
        if (world != null) result.setVoxelWorld(world.node());
        result.setShadowZExtend(18f);
        result.setShadowZFadeLength(5f);
        result.setShadowIntensity(
                shadowIntensity(System.getProperty("jaimecanopy.lanternShadowIntensity"), .30f));
        result.setEdgeFilteringMode(com.jme3.shadow.EdgeFilteringMode.Bilinear);
        return result;
    }

    /**
     * Recreates both lights' maps and preserves the currently selected lantern light.
     */
    private void replaceShadowMaps() {
        CachedDirectionalShadowRenderer oldSun = sunShadows;
        CachedPointShadowRenderer oldPoint = lanternShadows;
        sunShadows = createSunShadows(app.getAssetManager(), sun, night, graphicsSettings.shadowMapSize);
        sunShadows.setVoxelWorld(getState(com.mygame.terrain.WorldState.class).node());
        lanternShadows = createPointShadows(graphicsSettings.shadowMapSize);
        MonkeyGame game = getState(MonkeyGame.class);
        if (game != null && game.isInitialized()) game.replaceLanternShadowRenderer(lanternShadows);
        oldSun.disposeShadowMaps();
        oldPoint.disposeShadowMaps();
    }

    /**
     * Refreshes both lights' depth maps after editable world geometry changes.
     */
    void invalidateShadows() {
        if (sunShadows != null) sunShadows.invalidate();
        if (lanternShadows != null) lanternShadows.invalidate();
    }

    void setVoxelWorld(com.jme3.scene.Spatial world) {
        sunShadows.setVoxelWorld(world);
        lanternShadows.setVoxelWorld(world);
    }

    com.jme3.shadow.PointLightShadowRenderer lanternShadows() {
        return lanternShadows;
    }

    GraphicsSettings settings() {
        return graphicsSettings;
    }

    private void applyGraphicsSettings() {
        // Shadow maps must be rendered before the pipeline composites HDR effects.
        app.getViewPort().setPipeline(customPipeline);
        customPipeline.configureShadows(sunShadows, graphicsSettings.sun, lanternShadows,
                graphicsSettings.lantern, graphicsSettings.shadowViewsPerFrame);
        customPipeline.configureEffects(graphicsSettings.bloom, graphicsSettings.fxaa,
                graphicsSettings.motionBlur, graphicsSettings.ambientOcclusion,
                graphicsSettings.lightScattering);
    }

    void changeGraphicsSetting(String name) {
        switch (name) {
            case "graphicsSun":
                graphicsSettings.sun = !graphicsSettings.sun;
                break;
            case "graphicsLantern":
                graphicsSettings.lantern = !graphicsSettings.lantern;
                break;
            case "graphicsBloom":
                graphicsSettings.bloom = !graphicsSettings.bloom;
                break;
            case "graphicsFxaa":
                graphicsSettings.fxaa = !graphicsSettings.fxaa;
                break;
            case "graphicsAo":
                graphicsSettings.ambientOcclusion = (graphicsSettings.ambientOcclusion + 1) % 3;
                break;
            case "graphicsScattering":
                graphicsSettings.lightScattering = (graphicsSettings.lightScattering + 1) % 3;
                break;
            case "graphicsShadowBudget":
                graphicsSettings.shadowViewsPerFrame = graphicsSettings.shadowViewsPerFrame % 8 + 1;
                break;
            case "graphicsShadowResolution":
                graphicsSettings.shadowMapSize = graphicsSettings.shadowMapSize == 2048 ? 256
                                                                                        : graphicsSettings.shadowMapSize
                                                                                                * 2;
                replaceShadowMaps();
                break;
            case "graphicsMotionBlur":
                graphicsSettings.motionBlur = !graphicsSettings.motionBlur;
                customPipeline.resetHistory();
                break;
            case "graphicsFullscreen":
                if (!graphicsSettings.fullscreen) {
                    windowWidth = app.getContext().getSettings().getWindowWidth();
                    windowHeight = app.getContext().getSettings().getWindowHeight();
                }
                graphicsSettings.fullscreen = !graphicsSettings.fullscreen;
                break;
            case "graphicsVsync":
                graphicsSettings.vsync = !graphicsSettings.vsync;
                break;
            default:
                return;
        }
        if (name.equals("graphicsVsync") || name.equals("graphicsFullscreen")) {
            com.jme3.system.AppSettings syncDisplay = new com.jme3.system.AppSettings(true);
            syncDisplay.copyFrom(app.getContext().getSettings());
            graphicsSettings.applyDisplay(syncDisplay);
            if (name.equals("graphicsFullscreen") && !graphicsSettings.fullscreen)
                syncDisplay.setWindowSize(windowWidth, windowHeight);
            app.setSettings(syncDisplay);
            app.restart();
        } else if (isEnabled()) {
            applyGraphicsSettings();
        }
        graphicsSettings.save();
    }

    @Override
    protected void onEnable() {
        customPipeline.resetHistory();
        app.getRootNode().addLight(fill);
        app.getRootNode().addLight(sun);
        app.getRootNode().addLight(ambient);
        applyGraphicsSettings();
    }

    @Override
    protected void onDisable() {
        customPipeline.resetHistory();
        customPipeline.configureShadows(sunShadows, false, lanternShadows, false,
                graphicsSettings.shadowViewsPerFrame);
        app.getRootNode().removeLight(sun);
        app.getRootNode().removeLight(fill);
        app.getRootNode().removeLight(ambient);
    }

    @Override
    protected void cleanup(Application application) {
        app.getViewPort().setPipeline(null);
        customPipeline.dispose();
    }
}
