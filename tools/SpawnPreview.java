import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.util.List;

/** Captures the initial camera after the HDR probe and asynchronous models are ready. */
public class SpawnPreview extends Main {
    static Object field(Object object, String name) throws Exception {
        Field f = object.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(object);
    }
    public static void main(String[] args) {
        System.setProperty("jaimecanopy.saveDir", "/tmp/jaimecanopy-start-preview");
        SpawnPreview app = new SpawnPreview(); AppSettings settings = new AppSettings(true);
        settings.setResolution(1280, 720); settings.setRenderer(AppSettings.LWJGL_OPENGL3); settings.setAudioRenderer(null);
        app.setSettings(settings); app.setShowSettings(false); app.start();
    }
    public void simpleInitApp() {
        super.simpleInitApp();
        DisplayScreenshotAppState screen = new DisplayScreenshotAppState("docs/previews/", Boolean.parseBoolean(System.getProperty("jaimecanopy.softBloom", "true")) ? "spawn-bloom-on-2026-12-03" : "spawn-bloom-off-2026-12-03");
        screen.setIsNumbered(false); getStateManager().attach(screen);
        getStateManager().attach(new BaseAppState() {
            long started, capturedAt;
            protected void initialize(Application app) {} protected void cleanup(Application app) {}
            protected void onEnable() {} protected void onDisable() {}
            public void update(float dt) {
                try {
                    MonkeyGame game = getStateManager().getState(MonkeyGame.class);
                    if (started == 0) {
                        Field pause = MonkeyGame.class.getDeclaredField("manualPause"); pause.setAccessible(true);
                        pause.setBoolean(game, true); started = System.nanoTime();
                    }
                    double elapsed = (System.nanoTime() - started) * 1e-9;
                    boolean ready = ((EnvironmentProbeControl)field(field(game,"skyState"),"skyProbe")).isReady()
                            && field(game,"hornetPrototype") != null && field(game,"bananaPlantPrototype") != null
                            && ((List<?>)field(field(game,"villageDecor"),"tables")).size() == 4
                            && ((List<?>)field(field(game,"lanternLighting"),"lights")).size() == 6;
                    if (elapsed > 15 && ready && capturedAt == 0) {
                        screen.takeScreenshot(); capturedAt = System.nanoTime();
                        System.out.println("SPAWN_READY probe=true models=true elapsed=" + elapsed);
                    }
                    if (capturedAt != 0 && System.nanoTime() - capturedAt > 2_000_000_000L) {
                        System.out.println("SPAWN_PREVIEW_PASS"); getApplication().stop();
                    } else if (elapsed > 45 && capturedAt == 0) throw new AssertionError("Scene assets did not become ready");
                } catch (Throwable error) {error.printStackTrace();System.exit(2);}
            }
        });
    }
}
