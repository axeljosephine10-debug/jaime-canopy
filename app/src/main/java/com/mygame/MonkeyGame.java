package com.mygame;

import com.mygame.terrain.WorldState;
import com.mygame.terrain.Cell;
import com.mygame.terrain.VoxelScale;
import com.mygame.terrain.VoxelGeometry;
import com.mygame.terrain.VoxelChunks;
import com.mygame.terrain.VoxelSelection;
import com.mygame.terrain.VineMesh;

import com.mygame.player.MovementPhysics;
import com.mygame.player.PlayerDimensions;
import com.mygame.player.FirstPersonLook;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.input.controls.ActionListener;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.shape.Box;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import com.mygame.terrain.WorldState.RaySelection;

/**
 * Owns one local round. All state and scene changes run on the render thread.
 */
public final class MonkeyGame extends BaseAppState implements ActionListener {
    private static final float HEIGHT = PlayerDimensions.HEIGHT;
    private static final Object WALL_HIT = new Object();
    private Map<Cell, Integer> blocks;
    private Map<Cell, Integer> edits;
    private final List<Enemy> enemies = new ArrayList<>();
    private final List<Pickup> pickups = new ArrayList<>();
    private final List<Shot> shots = new ArrayList<>();
    private Node world;
    private WorldState worldState;
    private final Node actors = new Node("actors");
    private SimpleApplication app;
    private VoxelChunks voxelChunks;
    private Material wood, leaf, paleWood, redLeaf, planksMaterial, palePlanksMaterial, thatchMaterial, gold,
            dark, wingMaterial, ropeMat, bananaMaterial, bananaStemMaterial;
    private final com.jme3.scene.shape.Sphere actorSphere = new com.jme3.scene.shape.Sphere(10, 14, 1f);
    private GameHud hud;
    private HudState hudState;
    private InputState inputState;
    private FirstPersonLook cameraLook;
    private GamepadControls gamepad;
    private Geometry rope;
    private final VineMesh vineMesh = new VineMesh();
    private ReleasedVines releasedVines;
    private BananaSplats bananaSplats;
    private final MiningProgress<Cell> mining = new MiningProgress<>();
    private boolean miningHeld, victoryContinued;
    private int miningSlot;
    private float miningSoundTimer;
    private int navigationRoundRobin;
    private com.jme3.scene.Mesh bananaMesh;
    private Node ripeBananasPrototype;
    private com.jme3.scene.Spatial hornetPrototype, bananaPlantPrototype;
    private com.jme3.scene.Spatial bananaShotPrototype;
    private SkyState skyState;
    private GraphicsState graphicsState;
    private LanternLighting lanternLighting;
    private JungleCranes jungleCranes;
    private VillageDecor villageDecor;
    private MarketCanopy marketCanopy;
    private VillageRopes villageRopes;
    private VoxelSelection voxelSelection;
    private AudioState audio;
    private Enemy buzzTarget;
    private java.util.concurrent.ExecutorService assetWorker;
    private java.util.concurrent.ExecutorService saveWorker;
    private boolean saveBusy, expandingWorld, expansionRestoreFailed;
    private long expandDeadline;
    private float autosaveTimer = 120f;
    private long recoveryDeadline;
    private boolean recoveryHeld;
    private long loadDeadline;
    private boolean loadHeld;
    private boolean restartHeld;
    private long restartDeadline;
    private int roundVersion;
    private volatile boolean closed;
    private Vector3f pos = new Vector3f(7.5f, 14.02f, .5f), velocity = new Vector3f();
    private Vector3f anchor;
    private float ropeLength, ropeMinimum, damageTimer, messageTime, vineTargetTimer;
    private String message = "Find bananas and defeat the hornets!";
    private boolean forward, back, left, right, grounded, ended, slabSelected, rampSelected, stepAssist;
    private boolean manualPause;

    private boolean opening = !Boolean.getBoolean("jaimecanopy.skipMenu");
    private int rampFacing;
    private int health = 100, bananas = 5, logs = 0, leaves = 0, planks = 0, selected = 1, kills;
    private int paleLogs, warmLeaves, palePlanks, thatch;
    private final Vector3f spawn = new Vector3f(7.5f, 14.02f, .5f);

    /**
     * Creates the gameplay state for attachment to the application.
     */
    public MonkeyGame() {
    }

    /**
     * Detached fixture using the same world data ownership as the attached state.
     */
    MonkeyGame(WorldState worldState) {
        this.worldState = worldState;
        blocks = worldState.blocks();
        edits = worldState.edits();
        world = worldState.node();
    }

    /**
     * Rebinds the active lantern light after graphics settings recreate its shadow maps.
     */
    void replaceLanternShadowRenderer(com.jme3.shadow.PointLightShadowRenderer renderer) {
        if (lanternLighting != null) lanternLighting.replaceShadowRenderer(renderer);
    }

    @Override
    protected void initialize(Application application) {
        app = (SimpleApplication) application;
        skyState = getStateManager().getState(SkyState.class);
        if (skyState == null || !skyState.isInitialized())
            throw new IllegalStateException("SkyState must be attached before MonkeyGame");
        worldState = getStateManager().getState(WorldState.class);
        if (worldState == null || !worldState.isInitialized())
            throw new IllegalStateException("WorldState must be attached before MonkeyGame");
        blocks = worldState.blocks();
        edits = worldState.edits();
        world = worldState.node();
        graphicsState = getStateManager().getState(GraphicsState.class);
        if (graphicsState == null || !graphicsState.isInitialized())
            throw new IllegalStateException("GraphicsState must be attached before MonkeyGame");
        inputState = getStateManager().getState(InputState.class);
        if (inputState == null || !inputState.isInitialized())
            throw new IllegalStateException("InputState must be attached before MonkeyGame");
        hudState = getStateManager().getState(HudState.class);
        if (hudState == null || !hudState.isInitialized())
            throw new IllegalStateException("HudState must be attached before MonkeyGame");
        cameraLook = inputState.cameraLook();
        app.getViewPort().setBackgroundColor(new ColorRGBA(.42f, .72f, .85f, 1));
        app.getCamera().setFrustumPerspective(90f,
                (float) app.getCamera().getWidth() / app.getCamera().getHeight(),
                PlayerDimensions.CAMERA_NEAR, 300f);
        lanternLighting = new LanternLighting(app, graphicsState.lanternShadows(),
                point -> decorClear(point, .3f, .7f, .3f),
                (x, y, z) -> blocks.getOrDefault(new Cell(x, y, z), 0));
        villageDecor = new VillageDecor(app, point -> decorClear(point, .65f, 1.2f, .65f));
        assetWorker = java.util.concurrent.Executors.newSingleThreadExecutor();
        saveWorker = java.util.concurrent.Executors.newSingleThreadExecutor();
        assetWorker.submit(() -> {
            try {
                Spatial model = app.getAssetManager().loadModel("Models/Banana/bananas_2k.gltf");
                Spatial fruit = findNamed(model, "bananas_a");
                if (fruit == null) throw new IllegalStateException("Banana model has no individual fruit");
                fruit.removeFromParent();
                fruit.rotate(0, 0, com.jme3.math.FastMath.HALF_PI);
                fruit.setLocalTranslation(0, -.032f, 0);
                com.jme3.util.mikktspace.MikktspaceTangentGenerator.generate(fruit);
                app.enqueue(() -> {
                    if (!closed) bananaShotPrototype = fruit;
                });
            } catch (RuntimeException error) {
                java.util.logging.Logger.getLogger(MonkeyGame.class.getName())
                        .log(java.util.logging.Level.WARNING, "Failed to load banana projectile", error);
            }
        });
        assetWorker.submit(() -> {
            try {
                MarketCanopy canopy = new MarketCanopy(app.getAssetManager());
                app.enqueue(() -> {
                    if (!closed) {
                        marketCanopy = canopy;
                        canopy.attach(app.getRootNode());
                        canopy.refresh(worldVersion >= 6, this::decorSupported);
                    }
                });
            } catch (RuntimeException error) {
                java.util.logging.Logger.getLogger(MonkeyGame.class.getName())
                        .log(java.util.logging.Level.WARNING, "Failed to load market canopy", error);
            }
        });
        assetWorker.submit(() -> {
            try {
                com.jme3.scene.Spatial model = app.getAssetManager()
                        .loadModel("Models/Lantern/wooden_lantern_01_2k.gltf");
                app.enqueue(() -> {
                    if (!closed) lanternLighting.install(model, this::decorSupported);
                });
            } catch (RuntimeException error) {
                java.util.logging.Logger.getLogger(MonkeyGame.class.getName())
                        .log(java.util.logging.Level.WARNING, "Failed to load lantern model", error);
            }
        });
        assetWorker.submit(() -> {
            try {
                com.jme3.scene.Spatial crate = app.getAssetManager()
                        .loadModel("Models/WoodenCrate/wooden_crate_02_2k.gltf");
                app.enqueue(() -> {
                    if (!closed) {
                        villageDecor.install(crate, this::decorSupported);
                    }
                });
            } catch (RuntimeException error) {
                java.util.logging.Logger.getLogger(MonkeyGame.class.getName())
                        .log(java.util.logging.Level.WARNING, "Failed to load village crate", error);
            }
        });
        assetWorker.submit(() -> {
            try {
                com.jme3.scene.Spatial basket = app.getAssetManager()
                        .loadModel("Models/WickerBasket/wicker_basket_01_2k.gltf");
                app.enqueue(() -> {
                    if (!closed) {
                        villageDecor.installBaskets(basket, this::decorSupported);
                        jungleCranes.installBasket(basket, bananaShotPrototype);
                    }
                });
            } catch (RuntimeException error) {
                java.util.logging.Logger.getLogger(MonkeyGame.class.getName())
                        .log(java.util.logging.Level.WARNING, "Failed to load market baskets", error);
            }
        });
        assetWorker.submit(() -> {
            try {
                com.jme3.scene.Spatial table = app.getAssetManager()
                        .loadModel("Models/WoodenTable/wooden_table_02_2k.gltf");
                app.enqueue(() -> {
                    if (!closed) {
                        villageDecor.installTables(table, this::decorSupported);
                    }
                });
            } catch (Exception error) {
                java.util.logging.Logger.getLogger(MonkeyGame.class.getName())
                        .log(java.util.logging.Level.WARNING, "Failed to load house table", error);
            }
        });
        assetWorker.submit(() -> {
            try {
                com.jme3.scene.Spatial fern = app.getAssetManager().loadModel("Models/Fern/fern_02_2k.gltf");
                app.enqueue(() -> {
                    if (!closed) villageDecor.installFerns(fern, this::decorSupported);
                });
            } catch (RuntimeException error) {
                java.util.logging.Logger.getLogger(MonkeyGame.class.getName())
                        .log(java.util.logging.Level.WARNING, "Failed to load village ferns", error);
            }
        });
        assetWorker.submit(() -> {
            try {
                com.jme3.scene.Spatial plant = app.getAssetManager()
                        .loadModel("Models/BananaPlant/banana-plant.glb");
                app.enqueue(() -> {
                    if (closed) return;
                    bananaPlantPrototype = plant;
                    for (Pickup pickup : pickups) installBananaPlant(pickup);
                });
            } catch (RuntimeException error) {
                java.util.logging.Logger.getLogger(MonkeyGame.class.getName())
                        .log(java.util.logging.Level.WARNING, "Failed to load banana plant", error);
            }
        });
        assetWorker.submit(() -> {
            try {
                com.jme3.scene.Spatial hornet = app.getAssetManager().loadModel("Models/Hornet/hornet.glb");
                app.enqueue(() -> {
                    if (closed) return;
                    hornetPrototype = hornet;
                    for (Enemy enemy : enemies) installHornetVisual(enemy.node);
                });
            } catch (RuntimeException error) {
                java.util.logging.Logger.getLogger(MonkeyGame.class.getName())
                        .log(java.util.logging.Level.WARNING, "Failed to load hornet model", error);
            }
        });
        audio = getStateManager().getState(AudioState.class);
        if (audio == null || !audio.isInitialized())
            throw new IllegalStateException("AudioState must be attached before MonkeyGame");
        wood = woodMaterial("Textures/Bark", 1f, 1f, 1f);
        paleWood = woodMaterial("Textures/PineBark", 1f, 1f, 1f);
        paleWood.setVector3("HSVOffset", new Vector3f(0, 0, .08f));
        paleWood.setFloat("Roughness", 1f);
        planksMaterial = woodMaterial("Textures/Planks", 1f, 1f, 1f);
        palePlanksMaterial = constructionMaterial("Textures/PalePlanks");
        thatchMaterial = constructionMaterial("Textures/Thatch");
        thatchMaterial.setVector3("HSVOffset", new Vector3f(-.06f, .23f, .24f));
        thatchMaterial.setFloat("NormalScale", .9f);
        leaf = foliageMaterial();
        redLeaf = foliageMaterial();
        redLeaf.setVector3("HSVOffset", new Vector3f(-.12f, .02f, 0));
        gold = pbrColor(1f, .68f, .025f, .7f);
        bananaMaterial = textured("Textures/banana-peel.png", 1f, 1f, 1f);
        bananaMaterial.setFloat("Roughness", .75f);
        bananaStemMaterial = pbrColor(.18f, .09f, .025f, .95f);
        dark = pbrColor(.06f, .035f, .016f, .8f);
        wingMaterial = pbrColor(.55f, .72f, .72f, .55f);
        ropeMat = woodMaterial("Textures/Bark", .45f, .75f, .32f);
        ropeMat.getAdditionalRenderState().setFaceCullMode(com.jme3.material.RenderState.FaceCullMode.Off);
        releasedVines = new ReleasedVines(app.getRootNode(), ropeMat);
        bananaSplats = new BananaSplats(actors, bananaMaterial, gold);
        villageRopes = new VillageRopes(app.getRootNode(), ropeMat);
        jungleCranes = new JungleCranes(app.getRootNode(), wood, ropeMat, dark);
        worldState.configure(new Material[] { wood, paleWood, leaf, redLeaf, planksMaterial,
                palePlanksMaterial, thatchMaterial }, ropeMat);
        graphicsState.setVoxelWorld(worldState.node());
        voxelChunks = worldState.chunks();
        voxelSelection = worldState.selection();
        actors.setShadowMode(com.jme3.renderer.queue.RenderQueue.ShadowMode.Receive);
        app.getRootNode().attachChild(actors);
        hud = hudState.configure(this, palePlanksMaterial.getTextureParam("BaseColorMap").getTextureValue(),
                thatchMaterial.getTextureParam("BaseColorMap").getTextureValue());
        hud.setGraphicsSettings(graphicsState.settings());
        hud.setOpening(opening);
        inputState.configure(this, () -> opening, () -> hud.isHelpVisible(), () -> ended, () -> manualPause);
        gamepad = inputState.gamepad();
        reset();
    }

    private Material pbrColor(float r, float g, float b, float roughness) {
        Material material = new Material(app.getAssetManager(), "Common/MatDefs/Light/PBRLighting.j3md");
        material.setColor("BaseColor", new ColorRGBA(r, g, b, 1));
        material.setFloat("Metallic", 0f);
        material.setFloat("Roughness", roughness);
        return material;
    }

    private Material textured(String path, float r, float g, float b) {
        Material m = new Material(app.getAssetManager(), "Common/MatDefs/Light/PBRLighting.j3md");
        m.setColor("BaseColor", new ColorRGBA(r, g, b, 1));
        m.setFloat("Metallic", 0f);
        m.setFloat("Roughness", .9f);
        com.jme3.texture.Texture texture = app.getAssetManager().loadTexture(path);
        texture.setWrap(com.jme3.texture.Texture.WrapMode.Repeat);
        texture.setMagFilter(com.jme3.texture.Texture.MagFilter.Bilinear);
        texture.setMinFilter(com.jme3.texture.Texture.MinFilter.Trilinear);
        m.setTexture("BaseColorMap", texture);
        return m;
    }

    /**
     * Material for editable leaf volumes, with an opt-in comparison against the older color-only map.
     */
    private Material foliageMaterial() {
        if (!Boolean.parseBoolean(System.getProperty("jaimecanopy.voxelLeafPbr", "true")))
            return textured("Textures/leaves-v2.png", 1f, 1f, 1f);
        Material material = textured("Textures/GreenTreeLeaves/color.jpg", .60f, .60f, .60f);
        com.jme3.texture.Texture normal = app.getAssetManager()
                .loadTexture("Textures/GreenTreeLeaves/normal-gl.jpg");
        normal.getImage().setColorSpace(com.jme3.texture.image.ColorSpace.Linear);
        normal.setWrap(com.jme3.texture.Texture.WrapMode.Repeat);
        normal.setMinFilter(com.jme3.texture.Texture.MinFilter.Trilinear);
        material.setTexture("NormalMap", normal);
        material.setFloat("NormalType", 1f);
        material.setFloat("NormalScale", .3f);
        com.jme3.texture.Texture rough = app.getAssetManager()
                .loadTexture("Textures/GreenTreeLeaves/roughness.jpg");
        rough.getImage().setColorSpace(com.jme3.texture.image.ColorSpace.Linear);
        rough.setWrap(com.jme3.texture.Texture.WrapMode.Repeat);
        rough.setMinFilter(com.jme3.texture.Texture.MinFilter.Trilinear);
        material.setTexture("RoughnessMap", rough);
        // The source is unusually glossy for foliage: scale its bounded .52-.68 range to about .73-.95.
        material.setFloat("Roughness", 1.4f);
        return material;
    }

    /**
     * A physically based bark material with color, normal and roughness maps.
     */
    private Material woodMaterial(String path, float r, float g, float b) {
        Material material = textured(path + "/diff.jpg", r, g, b);
        com.jme3.texture.Texture normal = app.getAssetManager().loadTexture(path + "/nor_gl.jpg");
        normal.getImage().setColorSpace(com.jme3.texture.image.ColorSpace.Linear);
        normal.setWrap(com.jme3.texture.Texture.WrapMode.Repeat);
        normal.setMinFilter(com.jme3.texture.Texture.MinFilter.Trilinear);
        material.setTexture("NormalMap", normal);
        material.setFloat("NormalType", 1f);
        material.setFloat("NormalScale", 1f);
        com.jme3.texture.Texture roughness = app.getAssetManager().loadTexture(path + "/rough.jpg");
        roughness.getImage().setColorSpace(com.jme3.texture.image.ColorSpace.Linear);
        roughness.setWrap(com.jme3.texture.Texture.WrapMode.Repeat);
        roughness.setMinFilter(com.jme3.texture.Texture.MinFilter.Trilinear);
        material.setTexture("RoughnessMap", roughness);
        return material;
    }

    private Material constructionMaterial(String path) {
        Material material = new Material(app.getAssetManager(), "Common/MatDefs/Light/PBRLighting.j3md");
        material.setColor("BaseColor", ColorRGBA.White);
        material.setFloat("Metallic", 0f);
        material.setFloat("Roughness", .9f);
        material.setFloat("NormalType", 1f);
        for (String[] map : new String[][] { { "diff.jpg", "BaseColorMap" }, { "nor_gl.jpg", "NormalMap" },
                { "rough.jpg", "RoughnessMap" } }) {
            com.jme3.asset.TextureKey key = new com.jme3.asset.TextureKey(path + "/" + map[0], true);
            key.setGenerateMips(true);
            com.jme3.texture.Texture texture = app.getAssetManager().loadTexture(key);
            texture.setWrap(com.jme3.texture.Texture.WrapMode.Repeat);
            texture.setMinFilter(com.jme3.texture.Texture.MinFilter.Trilinear);
            texture.setMagFilter(com.jme3.texture.Texture.MagFilter.Bilinear);
            if (!map[1].equals("BaseColorMap"))
                texture.getImage().setColorSpace(com.jme3.texture.image.ColorSpace.Linear);
            material.setTexture(map[1], texture);
        }
        return material;
    }

    private Geometry box(String name, float x, float y, float z, Material mat) {
        Geometry g = new Geometry(name, new Box(x, y, z));
        g.setMaterial(mat);
        return g;
    }

    private int worldVersion = SaveData.CURRENT_WORLD_VERSION;

    private void reset() {
        reset(SaveData.CURRENT_WORLD_VERSION);
    }

    private void reset(int generatorVersion) {
        gamepad.reset();
        lanternLighting.reset();
        hud.setChartVisible(false);
        stopMining();
        autosaveTimer = 120f;
        recoveryDeadline = 0;
        loadDeadline = 0;
        restartDeadline = 0;
        vineTargetTimer = 0;
        hud.setVineTarget(false);
        hud.clearDamage();
        worldVersion = generatorVersion;
        hud.setExpansionAvailable(worldVersion == 9 || worldVersion == 10);
        hud.setExpansionMessage(null);
        expandDeadline = 0;
        buzzTarget = null;
        audio.stopHornet();
        roundVersion++;
        worldState.clear();
        enemies.clear();
        pickups.clear();
        shots.clear();
        actors.detachAllChildren();
        anchor = null;
        removeRope();
        releasedVines.clear();
        bananaSplats.clear();
        pos = spawn.clone();
        velocity.set(0, 0, 0);
        audio.resetFootsteps();
        health = 100;
        bananas = 5;
        logs = 0;
        leaves = 0;
        planks = 0;
        paleLogs = 0;
        warmLeaves = 0;
        palePlanks = 0;
        thatch = 0;
        selected = 1;
        slabSelected = false;
        rampSelected = false;
        rampFacing = 0;
        kills = 0;
        ended = false;
        victoryContinued = false;
        hud.setPauseState(manualPause, paused(), false);
        inputState.setLookEnabled(!paused());
        int[][] trees = { { 0, 0, 0 }, { 22, 0, 1 }, { -22, 1, 0 }, { 0, 24, 1 }, { 0, -24, 0 },
                { 26, 25, 0 }, { -25, -24, 1 }, { -26, 24, 0 }, { 25, -25, 1 }, { 48, 0, 2 }, { -48, 0, 3 },
                { 0, 48, 2 }, { 0, -48, 3 }, { 48, 25, 1 }, { 48, -25, 3 }, { -48, 25, 2 }, { -48, -25, 0 },
                { 24, 49, 3 }, { -24, 49, 2 }, { 24, -49, 2 }, { -24, -49, 3 }, { 50, 50, 2 }, { -50, 50, 3 },
                { 50, -50, 3 }, { -50, -50, 2 } };
        int[][] outerTrees = { { 74, 0, 2 }, { -74, 0, 1 }, { 0, 74, 0 }, { 0, -74, 3 } };
        worldState.generate(worldVersion, trees, outerTrees);
        lanternLighting.setMarketEnabled(worldVersion >= 6);
        lanternLighting.setExpansionEnabled(worldVersion >= 10);
        lanternLighting.setObservatoryEnabled(worldVersion >= 11);
        villageDecor.setObservatoryEnabled(worldVersion >= 11);
        villageRopes.setObservatoryEnabled(worldVersion >= 11);
        villageDecor.setMarketEnabled(worldVersion >= 6);
        villageDecor.setExpansionEnabled(worldVersion >= 10);
        villageRopes.setExpansionEnabled(worldVersion >= 10);
        jungleCranes.setExpansionEnabled(worldVersion >= 10);
        if (collision(spawn)) throw new IllegalStateException("Spawn volume is obstructed");
        app.getCamera().setLocation(spawn.add(0, PlayerDimensions.EYE_HEIGHT, 0));
        app.getCamera().lookAtDirection(new Vector3f(1f, .035f, 0f).normalizeLocal(), Vector3f.UNIT_Y);
        worldState.rebuild();
        graphicsState.invalidateShadows();
        villageDecor.refresh(this::decorSupported);
        if (marketCanopy != null) marketCanopy.refresh(worldVersion >= 6, this::decorSupported);
        villageRopes.refresh(this::decorSupported);
        jungleCranes.refresh(this::decorSupported);
        lanternLighting.refresh(this::decorSupported);
        for (int i = 0; i < trees.length; i++) {
            int[] t = trees[i];
            addPickup(new Vector3f(t[0] + 4, 15, t[1] + 2));
            if (worldVersion >= 4 && t[0] == 22 && t[1] == 0) addPickup(new Vector3f(18.5f, 15, .5f));
            else addPickup(new Vector3f(t[0] - 4, 15, t[1] - 2));
        }
        if (worldVersion >= 10) {
            for (int[] t : outerTrees) addPickup(new Vector3f(t[0] + 4, 15, t[1] + 2));
            addPickup(new Vector3f(86.25f, 19, .25f));
            addPickup(new Vector3f(79.25f, 23, 3.25f));
            addPickup(new Vector3f(15.75f, 15, 77.25f));
        }
        if (worldVersion >= 11) addPickup(new Vector3f(-67.25f, 25f, 4.25f));
        // A handful of guarded trees rather than a hornet on every tree.
        int[][] nests = { { -25, -24 }, { 25, -25 }, { -26, 24 }, { 26, 25 }, { 48, 0 }, { -24, -49 } };
        for (int[] nest : nests) for (int i = 0; i < 4; i++) {
            float angle = i * com.jme3.math.FastMath.HALF_PI + .35f;
            addEnemy(new Vector3f(nest[0] + 4.5f * com.jme3.math.FastMath.cos(angle), 17,
                    nest[1] + 4.5f * com.jme3.math.FastMath.sin(angle)));
        }
        message = "Defeat all hornets. Collect bananas on the branches.";
        messageTime = 8;
    }

    /**
     * New decorative objects must not overlap any existing editable voxel.
     */
    private boolean decorClear(Vector3f anchor, float halfX, float height, float halfZ) {
        return worldState.isBoxClear(anchor, halfX, height, halfZ);
    }

    private boolean decorSupported(Vector3f point) {
        Cell cell = Cell.at(point);
        return VoxelGeometry.contains(blocks.getOrDefault(cell, 0), cell.x, cell.y, cell.z, point);
    }

    private boolean solid(int x, int y, int z) {
        return blocks.containsKey(new Cell(x, y, z));
    }

    /**
     * A continuous tapered, curved banana, shared by pickups and shots.
     */
    private Node bananaModel() {
        if (bananaMesh == null) {
            bananaMesh = createBananaMesh();
        }
        Node banana = new Node("banana");
        Geometry peel = new Geometry("peel", bananaMesh);
        peel.setMaterial(bananaMaterial);
        banana.attachChild(peel);
        Geometry stem = actorPart("stem", bananaStemMaterial, .33f, .20f, 0, .035f, .06f, .035f);
        banana.attachChild(stem);
        return banana;
    }

    private Node bananaShotModel() {
        if (bananaShotPrototype == null) return bananaModel();
        Node banana = new Node("banana");
        Node shape = new Node("banana-shot-shape");
        shape.attachChild(bananaShotPrototype.clone(false));
        shape.setLocalScale(3.4f);
        shape.rotate(0, com.jme3.math.FastMath.HALF_PI, 0);
        banana.attachChild(shape);
        return banana;
    }

    private com.jme3.scene.Mesh createBananaMesh() {
        final int rings = 15, sides = 10;
        java.util.ArrayList<Float> vertices = new java.util.ArrayList<>();
        java.util.ArrayList<Float> normals = new java.util.ArrayList<>();
        java.util.ArrayList<Float> coordinates = new java.util.ArrayList<>();
        java.util.ArrayList<Integer> indices = new java.util.ArrayList<>();
        for (int i = 0; i <= rings; i++) {
            float t = i / (float) rings;
            float x = (t - .5f) * .65f;
            float y = .19f * (2f * t - 1f) * (2f * t - 1f);
            float slope = (.76f / .65f) * (2f * t - 1f);
            float inv = 1f / (float) Math.sqrt(1f + slope * slope);
            float radius = .025f + .085f * (float) Math.sin(Math.PI * t);
            for (int j = 0; j <= sides; j++) {
                double angle = 2 * Math.PI * j / sides;
                float c = (float) Math.cos(angle), z = (float) Math.sin(angle);
                float nx = -slope * inv * c, ny = inv * c;
                vertices.add(x + nx * radius);
                vertices.add(y + ny * radius);
                vertices.add(z * radius);
                normals.add(nx);
                normals.add(ny);
                normals.add(z);
                coordinates.add(t);
                coordinates.add(j / (float) sides);
                if (i < rings && j < sides) {
                    int v = i * (sides + 1) + j, next = v + sides + 1;
                    indices.add(v);
                    indices.add(v + 1);
                    indices.add(next);
                    indices.add(v + 1);
                    indices.add(next + 1);
                    indices.add(next);
                }
            }
        }
        float[] positionArray = new float[vertices.size()], normalArray = new float[normals.size()],
                uvArray = new float[coordinates.size()];
        int[] indexArray = new int[indices.size()];
        for (int i = 0; i < positionArray.length; i++) {
            positionArray[i] = vertices.get(i);
            normalArray[i] = normals.get(i);
        }
        for (int i = 0; i < indexArray.length; i++) indexArray[i] = indices.get(i);
        for (int i = 0; i < uvArray.length; i++) uvArray[i] = coordinates.get(i);
        com.jme3.scene.Mesh mesh = new com.jme3.scene.Mesh();
        mesh.setBuffer(com.jme3.scene.VertexBuffer.Type.Position, 3, positionArray);
        mesh.setBuffer(com.jme3.scene.VertexBuffer.Type.Normal, 3, normalArray);
        mesh.setBuffer(com.jme3.scene.VertexBuffer.Type.TexCoord, 2, uvArray);
        mesh.setBuffer(com.jme3.scene.VertexBuffer.Type.Index, 3, indexArray);
        mesh.updateBound();
        return mesh;
    }

    private void addPickup(Vector3f at) {
        addPickup(at, 0);
    }

    private void addPickup(Vector3f at, float remaining) {
        // Keep the original root position stable: it is the persistent patch ID in older saves.
        Node root = new Node("banana patch");
        root.setLocalTranslation(at);
        Node patch = new Node("plant and fruit");
        Node fruit = new Node("fruit");
        fruit.attachChild(bananaModel());
        patch.attachChild(fruit);
        root.attachChild(patch);
        actors.attachChild(root);
        Pickup pickup = new Pickup(root, patch, fruit, remaining);
        pickups.add(pickup);
        installBananaPlant(pickup);
        refreshPickupSupport(pickup);
        fruit.setCullHint(remaining > 0 ? com.jme3.scene.Spatial.CullHint.Always
                                        : com.jme3.scene.Spatial.CullHint.Inherit);
    }

    private void installBananaPlant(Pickup pickup) {
        if (bananaPlantPrototype == null || pickup.patch.getChild("banana plant") != null) return;
        com.jme3.scene.Spatial plant = bananaPlantPrototype.clone(false);
        com.jme3.scene.Spatial bunch = findNamed(plant, "fruit_bunch_lod2");
        if (bunch == null) {
            java.util.logging.Logger.getLogger(MonkeyGame.class.getName())
                    .warning("Banana plant has no fruit bunch");
            return;
        }
        bunch.removeFromParent();
        plant.setName("banana plant");
        plant.setLocalScale(.4f);
        plant.setLocalTranslation(0, -1, 0);
        plant.setShadowMode(com.jme3.renderer.queue.RenderQueue.ShadowMode.Off);
        pickup.patch.attachChild(plant);
        pickup.fruit.detachAllChildren();
        pickup.fruit.setLocalScale(.4f);
        pickup.fruit.setLocalTranslation(0, -1, 0);
        pickup.fruit.attachChild(bunch);
        pickup.fruit.attachChild(ripeBananasModel());
    }

    /**
     * Bake the repeated fruit into two shared meshes, one for each material. The cluster is static relative
     * to its plant and disappears with the bunch.
     */
    private Node ripeBananasModel() {
        if (ripeBananasPrototype == null) {
            Node cluster = new Node("ripe bananas");
            for (int i = 0; i < 5; i++) {
                float angle = i * com.jme3.math.FastMath.TWO_PI / 5f;
                Node ripe = bananaModel();
                ripe.setLocalScale(.8f);
                ripe.setLocalTranslation(.25f + .18f * com.jme3.math.FastMath.cos(angle),
                        2.15f - .12f * (i % 2), .35f + .18f * com.jme3.math.FastMath.sin(angle));
                ripe.rotate(0, -angle, .22f);
                cluster.attachChild(ripe);
            }
            cluster.updateGeometricState();
            ripeBananasPrototype = jme3tools.optimize.GeometryBatchFactory.optimize(cluster, false);
            ripeBananasPrototype.setName("ripe bananas");
        }
        return ripeBananasPrototype.clone(false);
    }

    private com.jme3.scene.Spatial findNamed(com.jme3.scene.Spatial spatial, String name) {
        if (name.equals(spatial.getName())) return spatial;
        if (spatial instanceof Node) for (com.jme3.scene.Spatial child : ((Node) spatial).getChildren()) {
            com.jme3.scene.Spatial result = findNamed(child, name);
            if (result != null) return result;
        }
        return null;
    }

    private void refreshPickupSupport(Pickup pickup) {
        Vector3f origin = pickup.node.getLocalTranslation();
        if (pickup.anchored) {
            Vector3f feet = origin.add(pickup.patch.getLocalTranslation()).addLocal(0, -.99f, 0);
            pickup.supported = isSolidAt(feet.add(0, -.04f, 0)) && !collision(feet);
            pickup.patch.setCullHint(pickup.supported ? com.jme3.scene.Spatial.CullHint.Inherit
                                                      : com.jme3.scene.Spatial.CullHint.Always);
            return;
        }
        Vector3f best = null;
        float bestDistance = Float.POSITIVE_INFINITY;
        // Search cell centres, so the stem is on the supporting voxel rather than floating over an edge.
        int baseX = VoxelScale.cell(origin.x), baseZ = VoxelScale.cell(origin.z);
        for (int x = baseX - 3; x <= baseX + 3; x++) for (int z = baseZ - 3; z <= baseZ + 3; z++) {
            float wx = (x + .5f) * VoxelScale.SIZE, wz = (z + .5f) * VoxelScale.SIZE;
            float dx = wx - origin.x, dz = wz - origin.z, distance = dx * dx + dz * dz;
            if (distance > 2.25f || distance >= bestDistance) continue;
            Vector3f feet = new Vector3f(wx, origin.y - .99f, wz);
            if (!isSolidAt(feet.add(0, -.04f, 0)) || collision(feet)) continue;
            best = new Vector3f(dx, 0, dz);
            bestDistance = distance;
        }
        pickup.supported = best != null;
        if (best != null) {
            pickup.patch.setLocalTranslation(best);
            pickup.anchored = true;
        }
        pickup.patch.setCullHint(pickup.supported ? com.jme3.scene.Spatial.CullHint.Inherit
                                                  : com.jme3.scene.Spatial.CullHint.Always);
    }

    private void refreshPickupSupports() {
        for (Pickup pickup : pickups) refreshPickupSupport(pickup);
    }

    private Geometry actorPart(String name, Material material, float x, float y, float z, float sx, float sy,
            float sz) {
        Geometry part = new Geometry(name, actorSphere);
        part.setMaterial(material);
        part.setLocalScale(sx, sy, sz);
        part.setLocalTranslation(x, y, z);
        return part;
    }

    private void addEnemy(Vector3f at) {
        at = openEnemySpawn(at);
        if (at == null) return;
        Node bee = new Node("hornet");
        Node fallback = new Node("hornet-fallback");
        fallback.attachChild(actorPart("body", gold, 0, 0, 0, .57f, .32f, .32f));
        for (float x : new float[] { -.26f, .16f })
            fallback.attachChild(actorPart("stripe", dark, x, 0, 0, .095f, .335f, .335f));
        for (int side : new int[] { -1, 1 }) {
            Geometry wing = actorPart("wing", wingMaterial, -.06f, .31f, side * .32f, .33f, .035f, .28f);
            wing.rotate(0, side * .35f, side * .18f);
            fallback.attachChild(wing);
            fallback.attachChild(actorPart("eye", dark, .48f, .10f, side * .20f, .10f, .11f, .08f));
            Geometry antenna = box("antenna", .025f, .17f, .025f, dark);
            antenna.setLocalTranslation(.42f, .34f, side * .12f);
            antenna.rotate(0, 0, -.30f);
            fallback.attachChild(antenna);
        }
        bee.attachChild(fallback);
        bee.setLocalTranslation(at);
        actors.attachChild(bee);
        enemies.add(new Enemy(bee, at.clone(), new HornetHealthIndicator(app.getAssetManager(), bee)));
        if (hornetPrototype != null) installHornetVisual(bee);
    }

    private void installHornetVisual(Node bee) {
        com.jme3.scene.Spatial visual = hornetPrototype.clone(false);
        visual.setName("hornet-visual");
        visual.setLocalScale(35f);
        visual.setLocalTranslation(0, -.216f, -.0166f);
        com.jme3.anim.AnimComposer composer = visual.getControl(com.jme3.anim.AnimComposer.class);
        if (composer == null || !composer.hasAnimClip("Fly"))
            throw new IllegalStateException("Hornet model has no Fly animation");
        composer.setCurrentAction("Fly");
        composer.setTime(Math.floorMod(Float.floatToIntBits(bee.getLocalTranslation().x), 500) / 1000.0);
        composer.setEnabled(!paused());
        bee.detachChildNamed("hornet-fallback");
        bee.detachChildNamed("hornet-visual");
        bee.attachChild(visual);
    }

    private void setHornetAnimationEnabled(boolean enabled) {
        for (Enemy enemy : enemies) {
            com.jme3.scene.Spatial visual = enemy.node.getChild("hornet-visual");
            if (visual == null) continue;
            com.jme3.anim.AnimComposer composer = visual.getControl(com.jme3.anim.AnimComposer.class);
            if (composer != null) composer.setEnabled(enabled);
        }
    }

    private Vector3f openEnemySpawn(Vector3f requested) {
        if (!hornetCollision(requested)) return requested;
        for (int dy = 0; dy <= 10; dy++) for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            Vector3f candidate = requested.add(dx, dy, dz);
            if (!hornetCollision(candidate)) return candidate;
        }
        return null;
    }

    private boolean hornetCollision(Vector3f center) {
        return worldState.collidesHornet(center);
    }

    private RaySelection traceSelection(float distance, float step) {
        return worldState.traceSelection(app.getCamera().getLocation(), app.getCamera().getDirection(),
                distance, step);
    }

    private Cell hit(float distance) {
        RaySelection result = traceSelection(distance, distance > 6f ? .1f : .05f);
        return result == null ? null : result.target;
    }

    /**
     * Refine the final ray interval while retaining a point inside the hit voxel's actual shape.
     */
    private Vector3f vineAnchor(RaySelection hit) {
        Vector3f origin = app.getCamera().getLocation(), direction = app.getCamera().getDirection();
        float low = Math.max(.25f, hit.distance - .1f), high = hit.distance;
        int type = blocks.getOrDefault(hit.target, 0);
        Vector3f sample = new Vector3f();
        for (int i = 0; i < 8; i++) {
            float middle = (low + high) * .5f;
            sample.set(direction).multLocal(middle).addLocal(origin);
            if (Cell.at(sample).equals(hit.target) && shapeContains(type, hit.target, sample)) high = middle;
            else low = middle;
        }
        return direction.mult(high).addLocal(origin);
    }

    private Cell placement(float distance) {
        RaySelection result = traceSelection(distance, .05f);
        return result == null ? null : result.previous;
    }

    private int selectedBlockType() {
        switch (selected) {
            case 2:
                return slabSelected ? VoxelGeometry.WOOD_SLAB
                                    : rampSelected ? VoxelGeometry.WOOD_RAMP + rampFacing : 1;
            case 4:
                return 6;
            case 5:
                return 2;
            case 6:
                return 4;
            case 7:
                return slabSelected ? VoxelGeometry.PALE_PLANK_SLAB : VoxelGeometry.PALE_PLANKS;
            case 8:
                return slabSelected ? VoxelGeometry.THATCH_SLAB : VoxelGeometry.THATCH;
            default:
                return 3;
        }
    }

    private boolean canPlace(Cell c, int type) {
        if (c == null || blocks.containsKey(c) || intersects(c, pos, type) || intersects(c, spawn, type)
                || !((selected == 2 && logs > 0) || (selected == 3 && leaves > 0)
                        || (selected == 4 && planks > 0) || (selected == 5 && paleLogs > 0)
                        || (selected == 6 && warmLeaves > 0) || (selected == 7 && palePlanks > 0)
                        || (selected == 8 && thatch > 0)))
            return false;
        if ((villageDecor != null && villageDecor.blocksPlacement(type, c.x, c.y, c.z))
                || (jungleCranes != null && jungleCranes.blocksPlacement(type, c.x, c.y, c.z)))
            return false;
        for (Enemy enemy : enemies)
            if (VoxelGeometry.intersectsHornet(type, c.x, c.y, c.z, enemy.node.getLocalTranslation()))
                return false;
        return true;
    }

    private void updateVoxelSelection() {
        if (selected == 1 || ended) {
            voxelSelection.hide();
            return;
        }
        RaySelection selection = traceSelection(6, .05f);
        Cell target = selection == null ? null : selection.target;
        if (target == null) voxelSelection.hideTarget();
        else {
            int type = blocks.get(target);
            voxelSelection.target(target.x, target.y, target.z, type,
                    mining.fraction(target, miningDuration(type)));
        }
        Cell destination = selection == null ? null : selection.previous;
        if (destination == null) voxelSelection.hidePlacement();
        else {
            int type = selectedBlockType();
            voxelSelection.placement(destination.x, destination.y, destination.z, type,
                    canPlace(destination, type));
        }
    }

    boolean isSimulationPaused() {
        return paused();
    }

    public boolean isRoundActive() {
        return !paused() && !ended;
    }

    boolean isManuallyPaused() {
        return manualPause;
    }

    boolean isRoundEnded() {
        return ended;
    }

    void onHudAction(String action) {
        if (gamepad != null) gamepad.useMouseAndKeyboard();
        onAction(action, true, 0f);
    }

    private boolean paused() {
        return opening || manualPause || hud.isHelpVisible() || hud.isChartVisible();
    }

    private void updatePause(boolean previouslyPaused) {
        boolean nowPaused = paused();
        hud.setPauseState(manualPause, nowPaused, ended);
        // Lemur can change cursor visibility when its event state changes,
        // even if the combined pause state itself stays unchanged.
        inputState.setLookEnabled(!nowPaused && !ended);
        if (previouslyPaused == nowPaused) return;
        if (nowPaused) {
            stopMining();
            forward = back = left = right = false;
            gamepad.clearMotion();
            restartDeadline = 0;
            recoveryDeadline = 0;
            loadDeadline = 0;
            hud.setVineTarget(false);
            vineTargetTimer = 0;
            audio.pause();
        } else {
            expandDeadline = 0;
            hud.setExpansionMessage(null);
            audio.start();
        }
        setHornetAnimationEnabled(!nowPaused);
    }

    /**
     * Pause on desktop focus loss and clear movement so returning cannot leave a key held.
     */
    void pauseForFocusLoss() {
        forward = back = left = right = false;
        gamepad.reset();
        // A mouse-button release may never reach the game while another window has focus.
        if (anchor != null) releaseVine();
        if (hud.isChartVisible()) {
            boolean wasPaused = paused();
            hud.setChartVisible(false);
            manualPause = true;
            updatePause(wasPaused);
        } else if (!paused()) {
            boolean wasPaused = paused();
            manualPause = true;
            updatePause(wasPaused);
        }
    }

    @Override
    public void onAction(String name, boolean pressed, float tpf) {
        if (name.equals("use") && !pressed) {
            stopMining();
            return;
        }
        if (expandingWorld || expansionRestoreFailed) return;
        if (name.equals("load") && !pressed) {
            loadHeld = false;
            return;
        }
        if (name.equals("recover") && !pressed) {
            recoveryHeld = false;
            return;
        }
        if (name.equals("restart") && !pressed) {
            restartHeld = false;
            return;
        }
        if (pressed && name.equals("startAccept") && hud.isHelpVisible()) {
            boolean wasPaused = paused();
            hud.toggleHelp();
            updatePause(wasPaused);
            return;
        }
        if (pressed && name.equals("pause") && hud.isHelpVisible()) {
            boolean wasPaused = paused();
            hud.toggleHelp();
            updatePause(wasPaused);
            return;
        }
        if (pressed && (manualPause || opening) && hud.graphicsVisible()) {
            if (name.equals("pause") || name.equals("graphicsBack")) {
                hud.setGraphicsVisible(false);
                hud.setPauseState(manualPause, paused(), ended);
                return;
            }
            if (name.equals("startPrevious") || name.equals("startNext")) {
                hud.moveGraphicsSelection(name.equals("startNext") ? 1 : -1);
                return;
            }
            if (name.equals("pauseAccept") || name.equals("startAccept")) {
                onAction(hud.selectedGraphicsAction(), true, tpf);
                return;
            }
            if (name.startsWith("graphics")) {
                graphicsState.changeGraphicsSetting(name);
                hud.setGraphicsSettings(graphicsState.settings());
                return;
            }
        }
        if (pressed && (manualPause || opening) && name.equals("graphicsOpen") && !hud.isHelpVisible()) {
            hud.setGraphicsVisible(true);
            hud.setPauseState(manualPause, paused(), ended);
            return;
        }
        if (opening) {
            if (!pressed) return;
            if (name.equals("help")) {
                boolean wasPaused = paused();
                hud.toggleHelp();
                updatePause(wasPaused);
                return;
            }
            if (hud.isHelpVisible()) return;
            if (name.equals("startPrevious") || name.equals("startNext")) {
                hud.moveStartSelection(name.equals("startNext") ? 1 : -1);
                return;
            }
            if (name.equals("startAccept")) {
                onAction(hud.selectedStartAction(), true, tpf);
                return;
            }
            if (name.equals("startExit")) {
                app.stop();
                return;
            }
            if (name.equals("startNew") || name.equals("startContinue") || name.equals("startRecover")
                    || name.equals("startPreviousSave") || name.equals("startExpansionBackup")) {
                if (saveBusy) {
                    hud.setStartMessage("Please wait for the current load");
                    return;
                }
                if (name.equals("startNew")) {
                    boolean wasPaused = paused();
                    opening = false;
                    hud.setOpening(false);
                    updatePause(wasPaused);
                } else {
                    hud.setStartMessage("Loading...");
                    loadGame(name.equals("startRecover"), name.equals("startPreviousSave"),
                            name.equals("startExpansionBackup"));
                }
            }
            return;
        }
        if (pressed && hud.isChartVisible()) {
            if (name.equals("chart") || name.equals("startPrevious") || name.equals("help")
                    || name.equals("pause")) {
                boolean wasPaused = paused();
                hud.setChartVisible(false);
                if (name.equals("pause")) manualPause = true;
                else if (name.equals("help")) hud.toggleHelp();
                updatePause(wasPaused);
            }
            return;
        }
        if (pressed && !ended && !manualPause && !hud.isHelpVisible()
                && (name.equals("chart") || name.equals("startPrevious"))) {
            boolean wasPaused = paused();
            hud.setChartVisible(true);
            updatePause(wasPaused);
            return;
        }
        if (pressed && (name.equals("help") || name.equals("pause"))) {
            boolean wasPaused = paused();
            if (name.equals("help")) hud.toggleHelp();
            else manualPause = !manualPause;
            updatePause(wasPaused);
            return;
        }
        if (pressed && manualPause && !hud.isHelpVisible() && !hud.graphicsVisible()) {
            if (name.equals("pauseExit")) {
                app.stop();
                return;
            }
            if (name.startsWith("volumeSet:")) {
                try {
                    audio.setVolume(Float.parseFloat(name.substring("volumeSet:".length())));
                } catch (NumberFormatException ignored) {
                    // Ignore malformed UI values.
                }
                return;
            }
            if (hud.selectedPauseAction().equals("volumeFocus")
                    && (name.equals("shape") || name.equals("rotateShape"))) {
                audio.adjustVolume(name.equals("shape") ? -.05f : .05f);
                return;
            }
            if (name.equals("startPrevious") || name.equals("startNext")) {
                hud.movePauseSelection(name.equals("startNext") ? 1 : -1);
                return;
            }
            if (name.equals("pauseAccept") || name.equals("startAccept")) {
                onAction(hud.selectedPauseAction(), true, tpf);
                return;
            }
        }
        if (paused() && !(name.equals("mute") || name.equals("volumeDown") || name.equals("volumeUp")
                || name.equals("save") || name.equals("load") || name.equals("recover")
                || name.equals("expandWorld"))) {
            if (!pressed && name.equals("swing")) {
                releaseVine();
            }
            return;
        }
        if (name.equals("forward")) forward = pressed;
        if (name.equals("back")) back = pressed;
        if (name.equals("left")) left = pressed;
        if (name.equals("right")) right = pressed;
        if (name.equals("swing")) {
            if (!pressed) {
                releaseVine();
                vineTargetTimer = 0;
            } else if (!ended && selected != 1) {
                onAction("place", true, tpf);
            } else if (!ended) {
                RaySelection hit = traceSelection(38, .1f);
                if (hit != null) {
                    hud.setVineTarget(false);
                    anchor = vineAnchor(hit);
                    Vector3f attachment = pos.add(0, HEIGHT * .7f, 0);
                    ropeLength = anchor.distance(attachment);
                    ropeMinimum = Math.min(ropeLength, 1.5f);
                    MovementPhysics.assistVineAttach(attachment, anchor, velocity);
                    if (velocity.y > 0) grounded = false;
                    audio.play(GameAudio.Cue.VINE);
                    message = "Vine attached";
                    messageTime = 1.5f;
                } else {
                    message = "Aim at a tree within 38 metres";
                    messageTime = 2;
                }
            }
        }
        if (!pressed) return;
        if (ended && !paused() && (name.equals("resultAccept") || name.equals("startAccept"))) {
            if (health > 0) onAction("resultContinue", true, tpf);
            else onAction("resultRestart", true, tpf);
            return;
        }
        if (name.equals("resultContinue") && ended && health > 0 && enemies.isEmpty() && !paused()) {
            ended = false;
            victoryContinued = true;
            forward = back = left = right = false;
            gamepad.reset();
            velocity.set(0, 0, 0);
            hud.setPauseState(manualPause, paused(), false);
            inputState.setLookEnabled(true);
            message = "The canopy is yours to explore";
            messageTime = 3;
            return;
        }
        if (name.equals("expandWorld") && manualPause && !hud.isHelpVisible() && !ended) {
            requestWorldExpansion();
            return;
        }
        if (name.equals("resultRestart") && ended && !paused()) {
            reset();
            return;
        }
        if (name.equals("mute") || name.equals("volumeDown") || name.equals("volumeUp")) {
            if (name.equals("mute")) audio.toggleMute();
            else audio.adjustVolume(name.equals("volumeUp") ? .1f : -.1f);
            message = "Sound: " + audio.status();
            messageTime = 2;
            return;
        }
        if (name.equals("save")) {
            saveGame();
            return;
        }
        if (name.equals("load")) {
            if (loadHeld) return;
            loadHeld = true;
            if (saveBusy) {
                message = "Another save or load is in progress";
                messageTime = 3;
                return;
            }
            recoveryDeadline = 0;
            restartDeadline = 0;
            long now = System.nanoTime();
            if (loadDeadline != 0 && now - loadDeadline < 0) {
                loadDeadline = 0;
                loadGame();
            } else {
                loadDeadline = now + 4_000_000_000L;
                message = "Press F9 again to load (current progress lost)";
                messageTime = 4;
            }
            return;
        }
        if (name.equals("recover")) {
            if (recoveryHeld) return;
            recoveryHeld = true;
            if (saveBusy) {
                message = "Another save or load is in progress";
                messageTime = 3;
                return;
            }
            loadDeadline = 0;
            restartDeadline = 0;
            long now = System.nanoTime();
            if (recoveryDeadline != 0 && now - recoveryDeadline < 0) {
                recoveryDeadline = 0;
                loadGame(true);
            } else {
                recoveryDeadline = now + 4_000_000_000L;
                message = "Press F8 again to recover autosave (current progress lost)";
                messageTime = 4;
            }
            return;
        }
        if (name.equals("restart")) {
            if (restartHeld) return;
            restartHeld = true;
            loadDeadline = 0;
            recoveryDeadline = 0;
            long now = System.nanoTime();
            if (ended || (restartDeadline != 0 && now - restartDeadline < 0)) reset();
            else {
                restartDeadline = now + 4_000_000_000L;
                message = "Press R again to restart (unsaved progress lost)";
                messageTime = 4;
            }
            return;
        }
        if (ended) return;
        if (name.equals("jump") && grounded) {
            velocity.y = 8;
            grounded = false;
        }
        if (name.equals("one")) selected = 1;
        if (name.equals("two")) selected = 2;
        if (name.equals("three")) selected = 3;
        if (name.equals("four")) selected = 4;
        if (name.equals("five")) selected = 5;
        if (name.equals("six")) selected = 6;
        if (name.equals("seven")) selected = 7;
        if (name.equals("eight")) selected = 8;
        if (name.equals("slotNext")) selected = selected % 8 + 1;
        if (name.equals("slotPrevious")) selected = (selected + 6) % 8 + 1;
        if (name.equals("craft")) craftSelected();
        if (name.equals("shape") && (selected == 2 || selected == 7 || selected == 8)) {
            if (selected == 2) {
                if (!slabSelected && !rampSelected) slabSelected = true;
                else if (slabSelected) {
                    slabSelected = false;
                    rampSelected = true;
                } else rampSelected = false;
            } else {
                slabSelected = !slabSelected;
                rampSelected = false;
            }
        }
        if (name.equals("rotateShape")) rampFacing = (rampFacing + 1) % 4;
        if (name.equals("eat") && bananas > 0 && health < 100) {
            bananas--;
            health = Math.min(100, health + 25);
            audio.play(GameAudio.Cue.EAT);
        }
        if (name.equals("use")) {
            if (selected == 1) shoot();
            else {
                miningHeld = true;
                miningSlot = selected;
                miningSoundTimer = 0;
            }
        }
        if (name.equals("place") && selected != 1) {
            Cell c = placement(6);
            int type = selectedBlockType();
            if (canPlace(c, type)) {
                blocks.put(c, type);
                lanternLighting.voxelChanged(c.x, c.y, c.z);
                edits.put(c, type);
                spendSelectedBlock();
                voxelChunks.set(c.x, c.y, c.z, type);
                voxelChunks.rebuildAround(c.x, c.y, c.z);
                graphicsState.invalidateShadows();
                villageDecor.refresh(this::decorSupported);
                if (marketCanopy != null) marketCanopy.refresh(worldVersion >= 6, this::decorSupported);
                villageRopes.refresh(this::decorSupported);
                jungleCranes.refresh(this::decorSupported);
                lanternLighting.refresh(this::decorSupported);
                refreshPickupSupports();
                audio.play(GameAudio.Cue.PLACE);
            }
        }
    }

    private void stopMining() {
        miningHeld = false;
        mining.clear();
        miningSoundTimer = 0;
        if (voxelSelection != null) voxelSelection.hide();
    }

    private static float miningDuration(int type) {
        return type == 3 || type == 4 ? .4f : .8f;
    }

    private void updateMining(float dt) {
        if (!miningHeld) return;
        if (selected != miningSlot || selected == 1) {
            stopMining();
            return;
        }
        Cell target = hit(6);
        if (target == null) {
            mining.clear();
            miningSoundTimer = 0;
            return;
        }
        int type = blocks.getOrDefault(target, 0);
        if (type == 0) {
            mining.clear();
            return;
        }
        miningSoundTimer -= dt;
        if (miningSoundTimer <= 0) {
            audio.play(type == 3 || type == 4 ? GameAudio.Cue.STEP_LEAVES_1 : GameAudio.Cue.BREAK);
            miningSoundTimer = .23f;
        }
        if (!mining.advance(target, miningDuration(type), dt)) return;
        blocks.remove(target);
        lanternLighting.voxelChanged(target.x, target.y, target.z);
        edits.put(target, 0);
        if (anchor != null && Cell.at(anchor).equals(target)) {
            anchor = null;
            removeRope();
        }
        collectBlock(type);
        voxelChunks.set(target.x, target.y, target.z, 0);
        voxelChunks.rebuildAround(target.x, target.y, target.z);
        graphicsState.invalidateShadows();
        villageDecor.refresh(this::decorSupported);
        if (marketCanopy != null) marketCanopy.refresh(worldVersion >= 6, this::decorSupported);
        villageRopes.refresh(this::decorSupported);
        jungleCranes.refresh(this::decorSupported);
        lanternLighting.refresh(this::decorSupported);
        refreshPickupSupports();
        audio.play(GameAudio.Cue.BREAK);
    }

    private void collectBlock(int type) {
        if (type == 6) planks++;
        else if (type == VoxelGeometry.PALE_PLANKS || type == VoxelGeometry.PALE_PLANK_SLAB) palePlanks++;
        else if (type == VoxelGeometry.THATCH || type == VoxelGeometry.THATCH_SLAB) thatch++;
        else if (type == 2) paleLogs++;
        else if (type == 4) warmLeaves++;
        else if (type == 1 || type == VoxelGeometry.WOOD_SLAB || VoxelGeometry.ramp(type)) logs++;
        else leaves++;
    }

    private void spendSelectedBlock() {
        if (selected == 2) logs--;
        else if (selected == 4) planks--;
        else if (selected == 5) paleLogs--;
        else if (selected == 6) warmLeaves--;
        else if (selected == 7) palePlanks--;
        else if (selected == 8) thatch--;
        else leaves--;
    }

    private void craftSelected() {
        String result;
        if (selected == 2 || selected == 4) {
            if (logs < 1 || planks > 999998) result = "Need 1 wood and room for 2 planks";
            else {
                logs--;
                planks += 2;
                selected = 4;
                result = "Crafted 2 planks";
            }
        } else if (selected == 5 || selected == 7) {
            if (paleLogs < 1 || palePlanks > 999998) result = "Need 1 pale wood and room for 2 planks";
            else {
                paleLogs--;
                palePlanks += 2;
                selected = 7;
                result = "Crafted 2 pale planks";
            }
        } else if (selected == 3 || selected == 6 || selected == 8) {
            if (leaves + warmLeaves < 2 || thatch >= 1000000) result = "Need 2 leaves and room for thatch";
            else {
                for (int i = 0; i < 2; i++) {
                    if ((selected == 6 && warmLeaves > 0) || leaves == 0) warmLeaves--;
                    else leaves--;
                }
                thatch++;
                selected = 8;
                result = "Crafted 1 thatch";
            }
        } else result = "Select wood or leaves to craft";
        message = result;
        messageTime = 3;
    }

    private SaveData snapshot() {
        SaveData data = new SaveData();
        data.worldVersion = worldVersion;
        data.position = pos.clone();
        data.direction = app.getCamera().getDirection().clone();
        data.health = health;
        data.bananas = bananas;
        data.logs = logs;
        data.leaves = leaves;
        data.planks = planks;
        data.paleLogs = paleLogs;
        data.warmLeaves = warmLeaves;
        data.palePlanks = palePlanks;
        data.thatch = thatch;
        data.selected = selected;
        data.kills = kills;
        data.slabSelected = slabSelected;
        data.rampSelected = rampSelected;
        data.rampFacing = rampFacing;
        data.ended = ended;
        data.victoryContinued = victoryContinued;
        for (Map.Entry<Cell, Integer> entry : edits.entrySet()) {
            Cell c = entry.getKey();
            data.edits.add(new SaveData.Edit(c.x, c.y, c.z, entry.getValue()));
        }
        for (Pickup pickup : pickups) {
            if (pickup.anchored)
                data.plantAnchors.add(new SaveData.PlantAnchor(pickup.node.getLocalTranslation(),
                        pickup.patch.getLocalTranslation()));
            if (pickup.remaining > 0) data.regrowingPickups
                    .add(new SaveData.RegrowingPickup(pickup.node.getLocalTranslation(), pickup.remaining));
            else data.pickups.add(pickup.node.getLocalTranslation().clone());
        }
        for (Enemy enemy : enemies)
            data.enemies.add(new SaveData.Enemy(enemy.node.getLocalTranslation(), enemy.home, enemy.hp));
        data.lanterns.addAll(lanternLighting.snapshot());
        return data;
    }

    /**
     * Expand an old round only after an explicit confirmation and a saved backup.
     */
    private void requestWorldExpansion() {
        if ((worldVersion != 9 && worldVersion != 10) || ended) return;
        if (saveBusy) {
            hud.setExpansionMessage("Wait for the current save or load");
            return;
        }
        if (Math.abs(pos.x) > 30f || Math.abs(pos.z) > 30f) {
            expandDeadline = 0;
            hud.setExpansionMessage("Move closer to the central tree first");
            return;
        }
        if (collision(pos)) {
            hud.setExpansionMessage("Move clear of nearby blocks first");
            return;
        }
        for (Enemy enemy : enemies) {
            if (hornetCollision(enemy.node.getLocalTranslation())) {
                hud.setExpansionMessage("Wait for hornets to clear obstacles");
                return;
            }
        }
        long now = System.nanoTime();
        if (expandDeadline == 0 || now - expandDeadline >= 0) {
            expandDeadline = now + 10_000_000_000L;
            hud.setExpansionMessage("Adds areas + backup; select again");
            return;
        }
        expandDeadline = 0;
        SaveData original = snapshot();
        SaveData expanded = snapshot();
        java.util.Set<Vector3f> supportedPlants = new java.util.HashSet<>();
        for (Pickup pickup : pickups)
            if (pickup.supported) supportedPlants.add(pickup.node.getLocalTranslation().clone());
        int requestedRound = roundVersion;
        int requestedWorldVersion = worldVersion;
        expandingWorld = true;
        saveBusy = true;
        loadHeld = recoveryHeld = restartHeld = false;
        hud.setExpansionMessage("Saving original world before expansion...");
        saveWorker.submit(() -> {
            java.nio.file.Path backup;
            try {
                backup = SaveStore.writeExpansionBackup(original);
            } catch (Exception error) {
                java.util.logging.Logger.getLogger(MonkeyGame.class.getName())
                        .log(java.util.logging.Level.WARNING, "Failed to back up before expansion", error);
                app.enqueue(() -> {
                    if (closed) return;
                    expandingWorld = false;
                    saveBusy = false;
                    hud.setExpansionMessage("Backup failed; world unchanged");
                });
                return;
            }
            app.enqueue(() -> {
                if (closed) return;
                if (roundVersion != requestedRound || !manualPause || worldVersion != requestedWorldVersion) {
                    expandingWorld = false;
                    saveBusy = false;
                    hud.setExpansionMessage("Expansion cancelled; backup kept");
                    return;
                }
                try {
                    expanded.worldVersion = requestedWorldVersion + 1;
                    restore(expanded);
                    if (!expansionPreserves(original, supportedPlants))
                        throw new IllegalStateException("Expanded terrain obstructs existing progress");
                    if (requestedWorldVersion == 9) addExpansionPickups();
                    else addObservatoryPickup();
                    hud.setExpansionMessage("Expanded! Original backup saved");
                    java.util.logging.Logger.getLogger(MonkeyGame.class.getName())
                            .info("Pre-expansion backup saved: " + backup);
                } catch (RuntimeException error) {
                    java.util.logging.Logger.getLogger(MonkeyGame.class.getName()).log(
                            java.util.logging.Level.WARNING, "Expansion aborted; restoring original", error);
                    try {
                        restore(original);
                        hud.setExpansionMessage("Expansion blocked; original restored");
                    } catch (RuntimeException rollbackError) {
                        java.util.logging.Logger.getLogger(MonkeyGame.class.getName()).log(
                                java.util.logging.Level.SEVERE, "Restore failed; backup is " + backup,
                                rollbackError);
                        expansionRestoreFailed = true;
                        hud.setExpansionMessage("Restore failed. Exit; backup on disk");
                    }
                } finally {
                    expandingWorld = false;
                    saveBusy = false;
                }
            });
        });
    }

    private boolean expansionPreserves(SaveData original, java.util.Set<Vector3f> supportedPlants) {
        if (pos.distanceSquared(original.position) > .0001f || enemies.size() != original.enemies.size())
            return false;
        for (SaveData.Edit edit : original.edits)
            if (blocks.getOrDefault(new Cell(edit.x, edit.y, edit.z), 0) != edit.type) return false;
        for (int i = 0; i < enemies.size(); i++) {
            Enemy enemy = enemies.get(i);
            SaveData.Enemy saved = original.enemies.get(i);
            if (enemy.node.getLocalTranslation().distanceSquared(saved.position) > .0001f
                    || enemy.home.distanceSquared(saved.home) > .0001f || enemy.hp != saved.health)
                return false;
        }
        for (Pickup pickup : pickups)
            if (supportedPlants.contains(pickup.node.getLocalTranslation()) && !pickup.supported)
                return false;
        return true;
    }

    private void addExpansionPickups() {
        Vector3f[] candidates = { new Vector3f(78, 15, 2), new Vector3f(-70, 15, 2), new Vector3f(4, 15, 76),
                new Vector3f(4, 15, -72), new Vector3f(86.25f, 19, .25f), new Vector3f(79.25f, 23, 3.25f),
                new Vector3f(15.75f, 15, 77.25f) };
        for (Vector3f candidate : candidates) {
            boolean exists = false;
            for (Pickup pickup : pickups) if (pickup.node.getLocalTranslation().equals(candidate)) {
                exists = true;
                break;
            }
            if (exists || pickups.size() >= 1000) continue;
            addPickup(candidate);
            Pickup added = pickups.get(pickups.size() - 1);
            if (!added.supported) {
                added.node.removeFromParent();
                pickups.remove(pickups.size() - 1);
            }
        }
    }

    private void addObservatoryPickup() {
        Vector3f candidate = new Vector3f(-67.25f, 25f, 4.25f);
        for (Pickup pickup : pickups) if (pickup.node.getLocalTranslation().equals(candidate)) return;
        if (pickups.size() >= 1000) return;
        addPickup(candidate);
        Pickup added = pickups.get(pickups.size() - 1);
        if (!added.supported) {
            added.node.removeFromParent();
            pickups.remove(pickups.size() - 1);
        }
    }

    private void saveGame() {
        saveGame(false);
    }

    private void saveGame(boolean automatic) {
        if (saveBusy) {
            if (!automatic) {
                message = "Another save or load is in progress";
                messageTime = 3;
            }
            return;
        }
        SaveData data = snapshot();
        saveBusy = true;
        int requestedRound = roundVersion;
        if (!automatic) {
            message = "Saving...";
            messageTime = 3;
        }
        saveWorker.submit(() -> {
            String result;
            try {
                if (automatic) SaveStore.write(SaveStore.autosavePath(), data);
                else SaveStore.writeManual(SaveStore.defaultPath(), SaveStore.previousManualPath(), data);
                result = automatic ? "Autosaved" : "Game saved";
            } catch (SaveStore.InvalidCurrentSave error) {
                java.util.logging.Logger.getLogger(MonkeyGame.class.getName())
                        .log(java.util.logging.Level.WARNING, "Existing manual save is unreadable", error);
                result = "Save blocked: existing manual file is unreadable";
            } catch (Exception error) {
                java.util.logging.Logger.getLogger(MonkeyGame.class.getName())
                        .log(java.util.logging.Level.WARNING, "Failed to save game", error);
                result = automatic ? "Could not autosave" : "Could not save game";
            }
            String status = result;
            app.enqueue(() -> {
                if (!closed) {
                    saveBusy = false;
                    if (requestedRound != roundVersion) return;
                    message = status;
                    messageTime = 3;
                }
            });
        });
    }

    private void loadGame() {
        loadGame(false);
    }

    private void loadGame(boolean recovery) {
        loadGame(recovery, false, false);
    }

    private void loadGame(boolean recovery, boolean previousManual, boolean expansionBackup) {
        if (saveBusy) {
            message = "Another save or load is in progress";
            messageTime = 3;
            return;
        }
        restartDeadline = 0;
        recoveryDeadline = 0;
        loadDeadline = 0;
        saveBusy = true;
        int requestedRound = roundVersion;
        boolean fromOpening = opening;
        message = "Loading...";
        messageTime = 3;
        saveWorker.submit(() -> {
            try {
                java.nio.file.Path source;
                if (expansionBackup) source = SaveStore.latestExpansionBackup();
                else if (previousManual) source = SaveStore.previousManualPath();
                else if (recovery) source = SaveStore.autosavePath();
                else source = SaveStore.defaultPath();
                if (source == null) throw new java.io.IOException("No expansion backup found");
                SaveData data = SaveStore.read(source);
                // Reject edits that would make the protected respawn area unsafe.
                for (SaveData.Edit edit : data.edits) {
                    if (edit.type != 0
                            && VoxelGeometry.intersects(edit.type, edit.x, edit.y, edit.z, spawn, HEIGHT))
                        throw new java.io.IOException("Save obstructs respawn");
                }
                app.enqueue(() -> {
                    if (closed) return;
                    saveBusy = false;
                    if (requestedRound != roundVersion) return;
                    restore(data);
                    if (fromOpening) {
                        boolean wasPaused = paused();
                        opening = false;
                        hud.setOpening(false);
                        updatePause(wasPaused);
                    }
                    message = ended ? (health <= 0 ? "Defeated! Press R to restart."
                                                   : "Victory! Continue exploring or play again.")
                                    : expansionBackup ? "Pre-expansion backup loaded"
                                                      : previousManual ? "Previous save loaded"
                                                                       : recovery ? "Autosave recovered"
                                                                                  : "Game loaded";
                    messageTime = ended ? 999 : 3;
                });
            } catch (Exception error) {
                java.util.logging.Logger.getLogger(MonkeyGame.class.getName())
                        .log(java.util.logging.Level.WARNING, "Failed to load game", error);
                app.enqueue(() -> {
                    if (!closed) {
                        saveBusy = false;
                        if (requestedRound != roundVersion) return;
                        if (fromOpening) hud.setStartMessage("Could not load this save");
                        message = "Could not load game";
                        messageTime = 3;
                    }
                });
            }
        });
    }

    private void restore(SaveData data) {
        reset(data.worldVersion);
        List<Vector3f> originalPickups = new ArrayList<>();
        if (data.legacyPickups)
            for (Pickup pickup : pickups) originalPickups.add(pickup.node.getLocalTranslation().clone());
        for (SaveData.Edit edit : data.edits) {
            Cell c = new Cell(edit.x, edit.y, edit.z);
            if (edit.type == 0) blocks.remove(c);
            else blocks.put(c, edit.type);
            edits.put(c, edit.type);
            voxelChunks.set(c.x, c.y, c.z, edit.type);
        }
        voxelChunks.rebuildAll();
        graphicsState.invalidateShadows();
        villageDecor.refresh(this::decorSupported);
        if (marketCanopy != null) marketCanopy.refresh(worldVersion >= 6, this::decorSupported);
        villageRopes.refresh(this::decorSupported);
        jungleCranes.refresh(this::decorSupported);
        lanternLighting.refreshForLoad(this::decorSupported);
        lanternLighting.restore(data.lanterns);
        actors.detachAllChildren();
        pickups.clear();
        enemies.clear();
        shots.clear();
        for (Vector3f pickup : data.pickups) addPickup(pickup);
        for (SaveData.RegrowingPickup pickup : data.regrowingPickups)
            addPickup(pickup.position, pickup.seconds);
        if (data.legacyPickups) for (Vector3f original : originalPickups)
            if (!data.pickups.contains(original)) addPickup(original, SaveData.BANANA_REGROW_SECONDS);
        Map<Vector3f, Vector3f> savedAnchors = new HashMap<>();
        for (SaveData.PlantAnchor saved : data.plantAnchors) savedAnchors.put(saved.position, saved.offset);
        for (Pickup pickup : pickups) {
            Vector3f offset = savedAnchors.get(pickup.node.getLocalTranslation());
            if (offset != null) {
                pickup.patch.setLocalTranslation(offset);
                pickup.anchored = true;
                refreshPickupSupport(pickup);
            }
        }
        for (SaveData.Enemy saved : data.enemies) {
            int before = enemies.size();
            addEnemy(saved.position);
            if (enemies.size() > before) {
                Enemy enemy = enemies.get(enemies.size() - 1);
                enemy.home.set(saved.home);
                enemy.hp = saved.health;
            }
        }
        pos.set(data.position);
        villageDecor.resetTableColliders();
        villageDecor.updateTableColliders(pos, HEIGHT);
        jungleCranes.resetColliders();
        jungleCranes.updateColliders(pos, HEIGHT);
        if (collision(pos)) pos.set(safeRespawn());
        velocity.set(0, 0, 0);
        health = data.health;
        bananas = data.bananas;
        logs = data.logs;
        leaves = data.leaves;
        planks = data.planks;
        paleLogs = data.paleLogs;
        warmLeaves = data.warmLeaves;
        palePlanks = data.palePlanks;
        thatch = data.thatch;
        selected = data.selected;
        kills = data.kills;
        slabSelected = data.slabSelected;
        rampSelected = data.rampSelected;
        rampFacing = data.rampFacing;
        ended = data.ended;
        victoryContinued = data.victoryContinued;
        hud.setPauseState(manualPause, paused(), ended);
        inputState.setLookEnabled(!paused() && !ended);
        app.getCamera().setLocation(pos.add(0, PlayerDimensions.EYE_HEIGHT, 0));
        app.getCamera().lookAtDirection(data.direction.normalize(), Vector3f.UNIT_Y);
        forward = back = left = right = false;
    }

    private void shoot() {
        if (bananas <= 0) return;
        bananas--;
        audio.play(GameAudio.Cue.THROW);
        Vector3f d = app.getCamera().getDirection().clone();
        Node banana = bananaShotModel();
        banana.setLocalScale(.75f);
        banana.setLocalTranslation(app.getCamera().getLocation().add(d.mult(.2f)));
        actors.attachChild(banana);
        shots.add(new Shot(banana, d.mult(22)));
    }

    private boolean intersects(Cell c, Vector3f p, int type) {
        return VoxelGeometry.intersects(type, c.x, c.y, c.z, p, HEIGHT);
    }

    private boolean collision(Vector3f p) {
        if (worldState.collidesPlayer(p)) return true;
        return (villageDecor != null && villageDecor.tableCollision(p, HEIGHT))
                || (jungleCranes != null && jungleCranes.collision(p, HEIGHT));
    }

    /**
     * Finds a clear, supported recovery point without protecting editable terrain.
     */
    private Vector3f safeRespawn() {
        if (safeLanding(spawn)) return spawn.clone();
        Vector3f best = null;
        Vector3f candidate = new Vector3f();
        float nearest = Float.POSITIVE_INFINITY;
        for (Map.Entry<Cell, Integer> entry : blocks.entrySet()) {
            Cell cell = entry.getKey();
            int type = entry.getValue();
            if (VoxelGeometry.ramp(type)) continue;
            candidate.set(VoxelScale.center(cell.x),
                    VoxelScale.min(cell.y) + VoxelGeometry.height(type) + .02f, VoxelScale.center(cell.z));
            if (candidate.y <= -11f) continue;
            float distance = candidate.distanceSquared(spawn);
            if (distance < nearest && safeLanding(candidate)) {
                nearest = distance;
                if (best == null) best = new Vector3f();
                best.set(candidate);
            }
        }
        if (best != null) return best;

        // Even a completely dismantled world must leave the player somewhere to stand.
        int floorY = VoxelScale.cell(spawn.y - .04f);
        for (int x = VoxelScale.cell(spawn.x - PlayerDimensions.RADIUS); x <= VoxelScale
                .cell(spawn.x + PlayerDimensions.RADIUS); x++) {
            for (int z = VoxelScale.cell(spawn.z - PlayerDimensions.RADIUS); z <= VoxelScale
                    .cell(spawn.z + PlayerDimensions.RADIUS); z++) {
                Cell cell = new Cell(x, floorY, z);
                blocks.put(cell, 1);
                lanternLighting.voxelChanged(x, floorY, z);
                edits.put(cell, 1);
                voxelChunks.set(x, floorY, z, 1);
                voxelChunks.rebuildAround(x, floorY, z);
                graphicsState.invalidateShadows();
            }
        }
        villageDecor.refresh(this::decorSupported);
        if (marketCanopy != null) marketCanopy.refresh(worldVersion >= 6, this::decorSupported);
        villageRopes.refresh(this::decorSupported);
        jungleCranes.refresh(this::decorSupported);
        lanternLighting.refresh(this::decorSupported);
        refreshPickupSupports();
        return spawn.clone();
    }

    private boolean safeLanding(Vector3f feet) {
        return !collision(feet) && collision(feet.add(0, -.08f, 0));
    }

    private void moveAxis(int axis, float amount) {
        int steps = Math.max(1, (int) Math.ceil(Math.abs(amount) / .15f));
        float step = amount / steps;
        for (int i = 0; i < steps; i++) {
            Vector3f next = pos.clone();
            if (axis == 0) next.x += step;
            else if (axis == 1) next.y += step;
            else next.z += step;
            if (collision(next)) {
                if (axis != 1 && stepAssist && step != 0) {
                    Vector3f raised = pos.add(0, VoxelScale.SIZE * .5f + .01f, 0);
                    Vector3f advanced = raised.clone();
                    if (axis == 0) advanced.x += step;
                    else advanced.z += step;
                    if (!collision(raised) && !collision(advanced)) {
                        pos.set(advanced);
                        continue;
                    }
                }
                if (axis == 1 && step < 0) grounded = true;
                if (axis == 0) velocity.x = 0;
                else if (axis == 1) velocity.y = 0;
                else velocity.z = 0;
                break;
            }
            pos.set(next);
        }
    }

    @Override
    public void update(float delta) {
        float dt = Math.min(delta, .05f);
        if (paused()) {
            updateHud();
            return;
        }
        releasedVines.update(dt, this::isSolidAt);
        bananaSplats.update(dt, this::isSolidAt);
        villageDecor.updateTableColliders(pos, HEIGHT);
        jungleCranes.updateColliders(pos, HEIGHT);
        lanternLighting.update(dt, app.getCamera().getLocation(), pos);
        if (ended) {
            voxelSelection.hide();
            hud.setVineTarget(false);
            updateHud();
            return;
        }
        autosaveTimer -= dt;
        if (autosaveTimer <= 0 && !saveBusy) {
            autosaveTimer = 120f;
            saveGame(true);
        }
        damageTimer = Math.max(0, damageTimer - dt);
        messageTime -= dt;
        Vector3f dir = app.getCamera().getDirection().clone();
        dir.y = 0;
        if (dir.lengthSquared() > 0) dir.normalizeLocal();
        Vector3f side = app.getCamera().getLeft().clone();
        side.y = 0;
        side.normalizeLocal();
        Vector3f wish = new Vector3f();
        if (forward) wish.addLocal(dir);
        if (back) wish.subtractLocal(dir);
        if (left) wish.addLocal(side);
        if (right) wish.subtractLocal(side);
        wish.addLocal(dir.mult(-gamepad.moveY()));
        wish.addLocal(side.mult(-gamepad.moveX()));
        if (wish.lengthSquared() > 1f) wish.normalizeLocal();
        MovementPhysics.steer(velocity, wish, grounded, anchor != null, dt);
        velocity.y -= 20 * dt;
        if (anchor != null) {
            float targetSpeed = ropeLength > ropeMinimum ? 5.5f : 0f;
            float nextLength = MovementPhysics.reelLength(ropeLength, ropeMinimum, targetSpeed, dt);
            float actualSpeed = dt > 0 ? (ropeLength - nextLength) / dt : 0;
            ropeLength = nextLength;
            MovementPhysics.constrainRope(pos.add(0, HEIGHT * .7f, 0), anchor, ropeLength, velocity, dt,
                    actualSpeed);
        }
        float previousX = pos.x, previousZ = pos.z;
        stepAssist = grounded && anchor == null;
        grounded = false;
        moveAxis(0, velocity.x * dt);
        moveAxis(2, velocity.z * dt);
        stepAssist = false;
        moveAxis(1, velocity.y * dt);
        if (anchor != null) {
            // Correct drift through the same swept collision path used for normal movement.
            Vector3f correction = MovementPhysics.ropeCorrection(pos.add(0, HEIGHT * .7f, 0), anchor,
                    ropeLength);
            moveAxis(0, correction.x);
            moveAxis(2, correction.z);
            moveAxis(1, correction.y);
            // If a wall prevents correction, do not reel in length the player cannot reach.
            float actualLength = pos.add(0, HEIGHT * .7f, 0).distance(anchor);
            ropeLength = Math.max(ropeLength, actualLength);
        }
        float dx = pos.x - previousX, dz = pos.z - previousZ;
        audio.advanceFootsteps((float) Math.sqrt(dx * dx + dz * dz), grounded, wish.lengthSquared() > 0, pos);
        if (pos.y < -12) {
            audio.resetFootsteps();
            health = Math.max(0, health - 20);
            pos.set(safeRespawn());
            velocity.set(0, 0, 0);
            anchor = null;
            removeRope();
            releasedVines.clear();
            message = "You fell! -20 health";
            messageTime = 3;
        }
        app.getCamera().setLocation(pos.add(0, PlayerDimensions.EYE_HEIGHT, 0));
        if (anchor != null) {
            drawRope();
        }
        updateMining(dt);
        updateActors(dt);
        if (health <= 0) {
            ended = true;
            audio.stopHornet();
            message = "You were defeated! Press R to restart.";
            messageTime = 999;
            anchor = null;
            removeRope();
        } else if (enemies.isEmpty() && !victoryContinued) {
            ended = true;
            audio.stopHornet();
            message = "Victory! Continue exploring or play again.";
            messageTime = 999;
            anchor = null;
            removeRope();
        }
        if (ended) {
            stopMining();
            hud.setPauseState(manualPause, paused(), true);
            cameraLook.setEnabled(false);
        }
        updateVoxelSelection();
        if (ended || selected != 1 || anchor != null || miningHeld) hud.setVineTarget(false);
        else {
            vineTargetTimer -= dt;
            if (vineTargetTimer <= 0) {
                hud.setVineTarget(hit(38) != null);
                vineTargetTimer = .12f;
            }
        }
        updateHud();
    }

    private void updateActors(float dt) {
        for (Pickup p : pickups) {
            if (p.remaining > 0) {
                p.remaining = Math.max(0, p.remaining - dt);
                if (p.remaining == 0) p.fruit.setCullHint(com.jme3.scene.Spatial.CullHint.Inherit);
                continue;
            }
            if (!p.supported) continue;
            Vector3f playerCenter = pos.add(0, 1, 0);
            Vector3f pickupPosition = p.node.getLocalTranslation().add(p.patch.getLocalTranslation());
            if (pickupPosition.distance(playerCenter) < 1.6f && ProjectileSweep.firstHit(playerCenter,
                    pickupPosition, point -> isSolidAt(point) ? WALL_HIT : null) == null) {
                bananas += 3;
                p.remaining = SaveData.BANANA_REGROW_SECONDS;
                p.fruit.setCullHint(com.jme3.scene.Spatial.CullHint.Always);
                audio.play(GameAudio.Cue.PICKUP);
                message = "Picked up 3 bananas";
                messageTime = 2;
            }
        }
        int searchBudget = 48;
        int enemyCount = enemies.size();
        int firstEnemy = enemyCount == 0 ? 0 : Math.floorMod(navigationRoundRobin++, enemyCount);
        for (int i = 0; i < enemyCount; i++) {
            Enemy e = enemies.get((firstEnemy + i) % enemyCount);
            e.indicator.update(dt);
            Vector3f at = e.node.getLocalTranslation();
            Vector3f target = pos.add(0, 1, 0);
            float distance = at.distance(target);
            if (hornetPrototype != null) {
                Vector3f facing = target.subtract(at);
                facing.y = 0;
                if (facing.lengthSquared() > .0001f) e.node.lookAt(at.add(facing), Vector3f.UNIT_Y);
            }
            HornetTerritory.Mode previousMode = e.territory.mode();
            Vector3f destination = e.territory.target(at, target, dt);
            if (previousMode != e.territory.mode()) e.navigation.reset();
            // Distant patrols do not need collision searches while outside the player's vicinity.
            if (e.territory.mode() == HornetTerritory.Mode.PATROL && distance > 35f) continue;
            if (!e.territory.attacking() || distance > 1.3f) {
                e.node.setLocalTranslation(e.navigation.next(at, destination, e.territory.speed(), dt,
                        this::hornetCollision, e.home.x < 0 ? -1 : 1, searchBudget));
                searchBudget -= e.navigation.searchWork();
            }
            if (e.territory.attacking() && distance < 1.8f && damageTimer <= 0 && ProjectileSweep.firstHit(at,
                    target, point -> isSolidAt(point) ? WALL_HIT : null) == null) {
                health = Math.max(0, health - 12);
                hud.showDamage(at);
                audio.play(GameAudio.Cue.HURT);
                damageTimer = 1;
                message = "Hornet sting!";
                messageTime = 1;
            }
        }
        Iterator<Shot> si = shots.iterator();
        while (si.hasNext()) {
            Shot shot = si.next();
            shot.life -= dt;
            shot.velocity.y -= 5 * dt;
            Vector3f start = shot.node.getLocalTranslation().clone();
            Vector3f end = start.add(shot.velocity.mult(dt));
            Vector3f impact = new Vector3f();
            Vector3f lastClear = start.clone();
            Object hit = ProjectileSweep.firstHit(start, end, point -> {
                Object result = null;
                if (isSolidAt(point)) result = WALL_HIT;
                else {
                    LanternLighting.Hit fixture = lanternLighting.hit(point);
                    if (fixture != null) result = fixture;
                    else for (Enemy enemy : enemies) {
                        if (enemy.node.getLocalTranslation().distanceSquared(point) < .9f * .9f) {
                            result = enemy;
                            break;
                        }
                    }
                }
                if (result == null) lastClear.set(point);
                else impact.set(point);
                return result;
            });
            shot.node.setLocalTranslation(end);
            if (hit != null) audio.play(GameAudio.Cue.SPLAT);
            if (hit == WALL_HIT) {
                Vector3f solidPoint = impact.clone();
                Vector3f clearPoint = lastClear.clone();
                for (int i = 0; i < 6; i++) {
                    Vector3f middle = clearPoint.add(solidPoint).multLocal(.5f);
                    if (isSolidAt(middle)) solidPoint.set(middle);
                    else clearPoint.set(middle);
                }
                Vector3f normal = impactNormal(solidPoint, shot.velocity);
                bananaSplats.surface(clearPoint, normal, solidPoint);
            }
            if (hit instanceof LanternLighting.Hit) {
                LanternLighting.Hit lantern = (LanternLighting.Hit) hit;
                Node fixture = lanternLighting.hitNode(lantern);
                Vector3f normal = impact.subtract(fixture.getLocalTranslation().add(0, .3f, 0))
                        .normalizeLocal();
                if (normal.lengthSquared() < .001f) normal.set(0, 1, 0);
                bananaSplats.enemy(fixture, impact, normal);
                lanternLighting.strike(lantern, impact, shot.velocity);
                hud.showHit();
            }
            if (hit instanceof Enemy) {
                Enemy enemy = (Enemy) hit;
                audio.play(GameAudio.Cue.HIT);
                enemy.hp--;
                if (enemy.hp > 0) {
                    Vector3f normal = impact.subtract(enemy.node.getLocalTranslation()).normalizeLocal();
                    if (normal.lengthSquared() < .001f) normal.set(0, 1, 0);
                    bananaSplats.enemy(enemy.node, impact, normal);
                }
                hud.showHit();
                if (enemy.hp > 0) enemy.indicator.show(enemy.hp);
                if (enemy.hp <= 0) {
                    enemy.node.removeFromParent();
                    enemies.remove(enemy);
                    kills++;
                }
            }
            if (shot.life <= 0 || hit != null) {
                shot.node.removeFromParent();
                si.remove();
            }
        }
        updateHornetAudio(dt);
    }

    /**
     * Approximate the outward voxel normal near an impact; keep a safe fallback at corners.
     */
    private Vector3f impactNormal(Vector3f point, Vector3f velocity) {
        float sample = .06f;
        Vector3f normal = new Vector3f(
                (isSolidAt(point.add(-sample, 0, 0)) ? -1 : 0) + (isSolidAt(point.add(sample, 0, 0)) ? 1 : 0),
                (isSolidAt(point.add(0, -sample, 0)) ? -1 : 0) + (isSolidAt(point.add(0, sample, 0)) ? 1 : 0),
                (isSolidAt(point.add(0, 0, -sample)) ? -1 : 0)
                        + (isSolidAt(point.add(0, 0, sample)) ? 1 : 0));
        normal.negateLocal();
        if (normal.lengthSquared() < .001f) normal.set(velocity).negateLocal();
        if (normal.lengthSquared() < .001f) normal.set(0, 1, 0);
        return normal.normalizeLocal();
    }

    private void updateHornetAudio(float dt) {
        Enemy nearest = null;
        float best = 16f;
        for (Enemy enemy : enemies) {
            float distance = enemy.node.getLocalTranslation().distance(pos);
            if (distance < best) {
                best = distance;
                nearest = enemy;
            }
        }
        if (buzzTarget != null && enemies.contains(buzzTarget)) {
            float current = buzzTarget.node.getLocalTranslation().distance(pos);
            if (current < 16f && current <= best + 2f) {
                nearest = buzzTarget;
                best = current;
            }
        }
        buzzTarget = nearest;
        audio.updateHornet(nearest == null ? null : nearest.node.getLocalTranslation(), best, dt);
    }

    private boolean isSolidAt(Vector3f point) {
        return worldState.isSolidAt(point);
    }

    private boolean shapeContains(int type, Cell cell, Vector3f point) {
        return worldState.shapeContains(type, cell, point);
    }

    private void drawRope() {
        Vector3f start = app.getCamera().getLocation().add(app.getCamera().getDirection().mult(.35f))
                .subtractLocal(app.getCamera().getLeft().mult(.2f))
                .subtractLocal(app.getCamera().getUp().mult(.42f));
        vineMesh.update(start, anchor, ropeLength);
        if (rope == null) {
            rope = new Geometry("vine", vineMesh);
            rope.setMaterial(ropeMat);
            rope.setShadowMode(com.jme3.renderer.queue.RenderQueue.ShadowMode.Off);
            app.getRootNode().attachChild(rope);
        }
    }

    private void removeRope() {
        if (rope != null) {
            rope.removeFromParent();
            rope = null;
        }
    }

    private void releaseVine() {
        if (anchor != null) {
            Vector3f end = app.getCamera().getLocation().add(app.getCamera().getDirection().mult(.35f))
                    .subtractLocal(app.getCamera().getLeft().mult(.2f))
                    .subtractLocal(app.getCamera().getUp().mult(.42f));
            releasedVines.release(anchor, end, velocity);
        }
        anchor = null;
        removeRope();
    }

    private void updateHud() {
        hud.setExpansionAvailable((worldVersion == 9 || worldVersion == 10) && !ended);
        if (expandDeadline != 0 && System.nanoTime() - expandDeadline >= 0) {
            expandDeadline = 0;
            hud.setExpansionMessage(null);
        }
        String shape = slabSelected ? "Wood slab" : rampSelected ? "Wood ramp "
                + new String[] { "S", "E", "N", "W" }[rampFacing] : "Wood cube";
        if (selected == 7) shape = slabSelected ? "Pale plank slab" : "Pale plank cube";
        else if (selected == 8) shape = slabSelected ? "Thatch slab" : "Thatch cube";
        hud.update(health, enemies.size(), bananas, logs, leaves, planks, paleLogs, warmLeaves, palePlanks,
                thatch, selected, shape, messageTime > 0 ? message : "", ended, audio.status(),
                audio.volume(), gamepad.usingGamepad());
        hud.updateChart(worldVersion, pos, app.getCamera().getDirection());
    }

    @Override
    protected void cleanup(Application application) {
        closed = true;
        assetWorker.shutdownNow();
        saveWorker.shutdown();
        lanternLighting.cleanup();
        villageDecor.cleanup();
        if (marketCanopy != null) marketCanopy.cleanup();
        villageRopes.cleanup();
        jungleCranes.cleanup();
        actors.removeFromParent();
        removeRope();
        releasedVines.cleanup();
        bananaSplats.clear();
    }

    @Override
    protected void onEnable() {
        gamepad.reset();
        hudState.setGameVisible(true, manualPause, paused(), ended);
        releasedVines.setVisible(true);
        inputState.setLookEnabled(!paused() && !ended);
        if (!paused()) audio.start();
        setHornetAnimationEnabled(!paused());
    }

    @Override
    protected void onDisable() {
        stopMining();
        if (anchor != null) releaseVine();
        gamepad.reset();
        hudState.setGameVisible(false, manualPause, paused(), ended);
        releasedVines.setVisible(false);
        cameraLook.setEnabled(false);
        audio.pause();
        setHornetAnimationEnabled(false);
    }

    private static final class Enemy {
        final HornetNavigation navigation = new HornetNavigation();
        final HornetTerritory territory;
        final Node node;
        final Vector3f home;
        final HornetHealthIndicator indicator;
        int hp = 3;

        Enemy(Node n, Vector3f h, HornetHealthIndicator indicator) {
            node = n;
            home = h;
            territory = new HornetTerritory(home);
            this.indicator = indicator;
        }
    }

    private static final class Pickup {
        final Node node, patch, fruit;
        boolean supported, anchored;
        float remaining;

        Pickup(Node node, Node patch, Node fruit, float remaining) {
            this.node = node;
            this.patch = patch;
            this.fruit = fruit;
            this.remaining = remaining;
        }
    }

    private static final class Shot {
        final Node node;
        final Vector3f velocity;
        float life = 3;

        Shot(Node n, Vector3f v) {
            node = n;
            velocity = v;
        }
    }
}
