import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import com.mygame.Main;
import com.mygame.MonkeyGame;
import java.lang.reflect.Field;

/** Checks real movement and pause against the audio state's cadence without opening a window. */
public class FootstepStateHeadlessSmoke extends Main {
    static Object field(Object owner, String name) throws Exception {
        Field f = owner.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(owner);
    }
    static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        FootstepStateHeadlessSmoke app = new FootstepStateHeadlessSmoke();
        AppSettings settings = new AppSettings(true);
        settings.setAudioRenderer(null);
        app.setSettings(settings);
        app.setShowSettings(false);
        app.start(JmeContext.Type.Headless);
    }
    @Override public void simpleInitApp() {
        super.simpleInitApp();
        getStateManager().attach(new BaseAppState() {
            int frames;
            protected void initialize(Application app) {}
            protected void cleanup(Application app) {}
            protected void onEnable() {}
            protected void onDisable() {}
            public void update(float dt) {
                try {
                    if (++frames < 25) return;
                    MonkeyGame game = getStateManager().getState(MonkeyGame.class);
                    Object audio = field(game, "audio");
                    getCamera().lookAtDirection(Vector3f.UNIT_X, Vector3f.UNIT_Y);
                    game.onAction("forward", true, 0);
                    for (int i = 0; i < 90; i++) game.update(1f / 60f);
                    int steps = (int) field(audio, "stepNumber");
                    check(steps > 0, "grounded walking produced no footstep");
                    game.onAction("pause", true, 0);
                    for (int i = 0; i < 60; i++) game.update(1f / 60f);
                    check((int) field(audio, "stepNumber") == steps, "footsteps advanced while paused");
                    System.out.println("FOOTSTEP_STATE_PASS grounded walking and pause");
                    getApplication().stop();
                } catch (Throwable error) {
                    error.printStackTrace();
                    System.exit(2);
                }
            }
        });
    }
}
