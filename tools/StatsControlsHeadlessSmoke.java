import com.mygame.Main;
import com.jme3.app.Application;
import com.jme3.app.StatsAppState;
import com.jme3.app.state.BaseAppState;
import com.jme3.input.KeyInput;
import com.jme3.input.event.KeyInputEvent;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;

/** Checks real jME input mappings and the render-stat overlay without a desktop window. */
public class StatsControlsHeadlessSmoke extends Main {
    static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
    public static void main(String[] args) {
        StatsControlsHeadlessSmoke app = new StatsControlsHeadlessSmoke();
        AppSettings settings = new AppSettings(true); settings.setAudioRenderer(null); settings.setFrameRate(60);
        app.setSettings(settings); app.setShowSettings(false); app.start(JmeContext.Type.Headless);
    }
    @Override public void simpleInitApp() {
        super.simpleInitApp();
        getStateManager().attach(new BaseAppState() {
            int stage, frames;
            @Override protected void initialize(Application app) {}
            @Override protected void cleanup(Application app) {}
            @Override protected void onEnable() {}
            @Override protected void onDisable() {}
            void press(int key) throws Exception {
                java.lang.reflect.Method dispatch = getInputManager().getClass().getDeclaredMethod("onKeyEventQueued", KeyInputEvent.class);
                dispatch.setAccessible(true);
                dispatch.invoke(getInputManager(), new KeyInputEvent(key, '\0', true, false));
                dispatch.invoke(getInputManager(), new KeyInputEvent(key, '\0', false, false));
            }
            @Override public void update(float dt) {
                try {
                    StatsAppState stats = getStateManager().getState(StatsAppState.class);
                    if (stage == 0 && ++frames > 20) {
                        check(stats.getFpsText().getLocalCullHint() != Spatial.CullHint.Always, "FPS hidden by default");
                        check(stats.getStatsView().getLocalCullHint() != Spatial.CullHint.Always, "statistics hidden by default");
                        System.out.println("STAT_FPS_PARENT=" + stats.getFpsText().getParent().getName() + " statsParent=" + stats.getStatsView().getParent().getName());
                        check("renderer-statistics".equals(stats.getFpsText().getParent().getName()), "FPS not in positioned panel");
                        check(!getInputManager().hasMapping("SIMPLEAPP_HideStats"), "engine F5 conflicts with save");
                        press(KeyInput.KEY_F3); stage = 1;
                    } else if (stage == 1) {
                        check(stats.getFpsText().getLocalCullHint() == Spatial.CullHint.Always, "F3 did not hide stats");
                        press(KeyInput.KEY_F3); stage = 2;
                    } else if (stage == 2) {
                        check(stats.getFpsText().getLocalCullHint() != Spatial.CullHint.Always, "F3 did not restore stats");
                        System.out.println("RENDER_STATS_PASS visible, positioned, F3 toggle and no F5 conflict");
                        stage = 3; getApplication().stop();
                    }
                } catch (Throwable error) { error.printStackTrace(); System.exit(2); }
            }
        });
    }
}
