import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.light.PointLight;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.shape.Box;
import com.jme3.shadow.PointLightShadowRenderer;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;

/** Exercises real shadow passes with a controlled static and moving caster. */
public class ShadowInvalidationGpuProbe extends Main {
    static Object field(Object o, String name) throws Exception {
        Field f = o.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(o);
    }
    public static void main(String[] args) throws Exception {
        Path save = Path.of("/tmp/jaimes-shadow-invalidation"); Files.createDirectories(save);
        Files.writeString(save.resolve("graphics-settings.properties"), "sun=true\nlantern=false\nbloom=false\nfxaa=false\nambientOcclusion=0\nvsync=false\nmotionBlur=false\nshadowViewsPerFrame=1\n");
        System.setProperty("jaimecanopy.saveDir", save.toString()); System.setProperty("jaimecanopy.skipMenu", "true");
        ShadowInvalidationGpuProbe app = new ShadowInvalidationGpuProbe(); AppSettings settings = new AppSettings(true);
        settings.setResolution(640, 360); settings.setRenderer(AppSettings.LWJGL_OPENGL3); settings.setAudioRenderer(null);
        settings.setVSync(false); app.setSettings(settings); app.setShowSettings(false); app.start(JmeContext.Type.OffscreenSurface);
    }
    public void simpleInitApp() {
        super.simpleInitApp();
        com.jme3.texture.Texture2D output = new com.jme3.texture.Texture2D(640, 360, com.jme3.texture.Image.Format.RGBA8);
        com.jme3.texture.FrameBuffer fb = new com.jme3.texture.FrameBuffer(640, 360, 1);
        fb.addColorTarget(com.jme3.texture.FrameBuffer.FrameBufferTarget.newTarget(output));
        fb.setDepthTarget(com.jme3.texture.FrameBuffer.FrameBufferTarget.newTarget(com.jme3.texture.Image.Format.Depth24));
        getRenderer().setMainFrameBufferOverride(fb);
        DisplayScreenshotAppState capture = new DisplayScreenshotAppState("/tmp/jaimes-static-shadow-eval/", "voxel-shadow-on");
        capture.setOffscreenLinearSource(output); capture.setIsNumbered(false); getStateManager().attach(capture);
        getStateManager().attach(new BaseAppState() {
            long started = System.nanoTime(), stageStarted, sunLast, pointLast, sunBase, pointBase;
            int stage, frames; Object sun, point; PointLight lamp; Geometry caster;
            protected void initialize(Application app) {} protected void cleanup(Application app) {}
            protected void onEnable() {} protected void onDisable() {}
            public void update(float dt) {
                try {
                    MonkeyGame game = getStateManager().getState(MonkeyGame.class);
                    Object gs = field(game, "graphicsState"), pipe = field(gs, "customPipeline");
                    if (stage == 0 && (System.nanoTime() - started) > 15_000_000_000L
                            && ((EnvironmentProbeControl) field(field(game, "skyState"), "skyProbe")).isReady()
                            && field(pipe, "geometryPass") != null) {
                        Field pause = MonkeyGame.class.getDeclaredField("manualPause"); pause.setAccessible(true); pause.setBoolean(game, true);
                        Node actors = (Node) field(game, "actors"); actors.detachAllChildren();
                        caster = new Geometry("test-caster", new Box(.3f, .3f, .3f));
                        caster.setMaterial(new Material(getAssetManager(), "Common/MatDefs/Misc/Unshaded.j3md"));
                        caster.setLocalTranslation(9.5f, 17f, .5f); actors.attachChild(caster);
                        sun = field(gs, "sunShadows"); point = field(gs, "lanternShadows");
                        lamp = new PointLight(); lamp.setPosition(new Vector3f(7.5f, 17f, .5f)); lamp.setRadius(25); lamp.setColor(ColorRGBA.White); getRootNode().addLight(lamp);
                        ((PointLightShadowRenderer) point).setLight(lamp);
                        Method toggle = gs.getClass().getDeclaredMethod("changeGraphicsSetting", String.class); toggle.setAccessible(true); toggle.invoke(gs, "graphicsLantern");
                        getCamera().setLocation(new Vector3f(7.5f, 15.7f, .5f)); getCamera().lookAtDirection(new Vector3f(1, -.25f, 0).normalizeLocal(), Vector3f.UNIT_Y);
                        sunLast = (Long) field(sun, "renderedViews"); pointLast = (Long) field(point, "renderedViews");
                        stage = 1; stageStarted = System.nanoTime();
                    }
                    if (stage > 0) {
                        ((PointLightShadowRenderer) point).setLight(lamp);
                        long a = (Long) field(sun, "renderedViews"), b = (Long) field(point, "renderedViews");
                        if (a - sunLast + b - pointLast > 1) throw new AssertionError("Exceeded one view per frame");
                        sunLast = a; pointLast = b; frames++;
                        if (stage == 1 && frames > 35 && System.nanoTime() - stageStarted > 3_000_000_000L) {
                            sunBase = a; pointBase = b; stage = 2; frames = 0; stageStarted = System.nanoTime();
                        } else if (stage == 2 && frames == 2) {
                            capture.setFileName("voxel-shadow-on"); capture.takeScreenshot();
                        } else if (stage == 2 && frames == 5) {
                            ((com.jme3.shadow.DirectionalLightShadowRenderer) sun).setShadowIntensity(0);
                        } else if (stage == 2 && frames == 9) {
                            capture.setFileName("voxel-shadow-off"); capture.takeScreenshot();
                        } else if (stage == 2 && frames == 13) {
                            ((com.jme3.shadow.DirectionalLightShadowRenderer) sun).setShadowIntensity(.6f);
                        } else if (stage == 2 && frames > 20 && System.nanoTime() - stageStarted > 1_000_000_000L) {
                            if (a != sunBase || b != pointBase) throw new AssertionError("Static scene rendered shadows: " + (a-sunBase) + "/" + (b-pointBase));
                            caster.move(0, .3f, 0);
                            getCamera().setLocation(getCamera().getLocation().add(1, 0, 0));
                            stage = 3; frames = 0; stageStarted = System.nanoTime();
                        } else if (stage == 3 && frames > 20 && System.nanoTime() - stageStarted > 1_000_000_000L) {
                            if (a != sunBase || b != pointBase) throw new AssertionError("Camera/non-voxel caster dirtied maps: " + (a-sunBase) + "/" + (b-pointBase));
                            com.mygame.terrain.WorldState world = getStateManager().getState(com.mygame.terrain.WorldState.class);
                            world.chunks().set(1, 35, 1, 5);
                            world.chunks().rebuildAround(1, 35, 1);
                            Method invalidate = gs.getClass().getDeclaredMethod("invalidateShadows"); invalidate.setAccessible(true); invalidate.invoke(gs);
                            stage = 4; frames = 0; stageStarted = System.nanoTime();
                        } else if (stage == 4 && frames > 30 && System.nanoTime() - stageStarted > 2_000_000_000L) {
                            if (a-sunBase != 1 || b-pointBase != 6) throw new AssertionError("Voxel edit: sun="+(a-sunBase)+" point="+(b-pointBase));
                            sunBase = a; pointBase = b;
                            com.jme3.light.DirectionalLight moon = (com.jme3.light.DirectionalLight) field(gs, "sun");
                            moon.setDirection(moon.getDirection().add(.05f, 0, 0).normalizeLocal());
                            stage = 5; frames = 0; stageStarted = System.nanoTime();
                        } else if (stage == 5 && frames > 20 && System.nanoTime() - stageStarted > 1_000_000_000L) {
                            if (a-sunBase != 1 || b != pointBase) throw new AssertionError("Directional light update: sun="+(a-sunBase)+" point="+(b-pointBase));
                            sunBase = a; pointBase = b; lamp.setPosition(lamp.getPosition().add(.5f, 0, 0));
                            stage = 6; frames = 0; stageStarted = System.nanoTime();
                        } else if (stage == 6 && frames > 30 && System.nanoTime() - stageStarted > 2_000_000_000L) {
                            if (a != sunBase || b-pointBase != 6) throw new AssertionError("Point light update: sun="+(a-sunBase)+" point="+(b-pointBase));
                            System.out.println("STATIC_VOXEL_SHADOW_PASS cameraAndActorViews=0 voxelSun=1 voxelPoint=6 lightChanges=correct budget=1");
                            stage = 7; getApplication().stop();
                        }
                    }
                    if (System.nanoTime()-started > 150_000_000_000L) throw new AssertionError("timeout at stage " + stage);
                } catch (Throwable ex) { ex.printStackTrace(); System.exit(2); }
            }
        });
    }
}
