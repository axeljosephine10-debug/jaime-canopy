import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.system.AppSettings;
import com.jme3.math.Vector3f;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/** Exercises separate manual and automatic slots in an isolated running game. */
public class AutosaveSmoke extends Main {
    static Object field(Object o, String name) throws Exception {
        Field f = o.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(o);
    }
    static void set(Object o, String name, Object value) throws Exception {
        Field f = o.getClass().getDeclaredField(name); f.setAccessible(true); f.set(o, value);
    }
    static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("jaimecanopy-autosave-smoke-");
        System.setProperty("jaimecanopy.saveDir", dir.toString());
        AutosaveSmoke a = new AutosaveSmoke(); AppSettings s = new AppSettings(true);
        s.setResolution(960, 540); s.setRenderer(AppSettings.LWJGL_OPENGL3); s.setAudioRenderer(null);
        a.setSettings(s); a.setShowSettings(false); a.start();
    }
    public void simpleInitApp() {
        super.simpleInitApp();
        getStateManager().attach(new BaseAppState() {
            int stage, frames; Object editKey;
            protected void initialize(Application a) {} protected void cleanup(Application a) {}
            protected void onEnable() {} protected void onDisable() {}
            public void update(float dt) {
                try {
                    MonkeyGame g = getStateManager().getState(MonkeyGame.class);
                    if (stage == 0) {
                        if (++frames < 30) return;
                        set(g, "bananas", 17); g.onAction("save", true, 0); stage = 1;
                    } else if (stage == 1 && !(Boolean) field(g, "saveBusy")) {
                        check("Game saved".equals(field(g, "message")), "manual save failed");
                        getCamera().lookAtDirection(new Vector3f(1, -2, 0).normalizeLocal(), Vector3f.UNIT_Y);
                        g.onAction("two", true, 0); g.onAction("use", true, 0);
                        g.onAction("shape", true, 0); g.onAction("place", true, 0);
                        for (Map.Entry<?, ?> e : ((Map<?, ?>)field(g, "edits")).entrySet())
                            if (e.getValue().equals(5)) editKey = e.getKey();
                        check(editKey != null, "slab was not placed");
                        set(g, "bananas", 31); set(g, "autosaveTimer", 0f);
                        g.onAction("recover", true, 0); g.onAction("recover", false, 0);
                        g.onAction("pause", true, 0); stage = 2;
                    } else if (stage == 2) {
                        check((Long)field(g, "recoveryDeadline") == 0L, "pause retained recovery confirmation");
                        check(!(Boolean) field(g, "saveBusy"), "autosaved while paused");
                        check(!Files.exists(Path.of(System.getProperty("jaimecanopy.saveDir"), "autosave.save")), "autosave while paused");
                        g.onAction("pause", true, 0); stage = 3;
                    } else if (stage == 3 && Files.exists(Path.of(System.getProperty("jaimecanopy.saveDir"), "autosave.save")) && !(Boolean) field(g, "saveBusy")) {
                        set(g, "bananas", 4);
                        g.onAction("recover", true, 0); g.onAction("recover", true, 0);
                        check((Integer)field(g, "bananas") == 4 && !(Boolean)field(g, "saveBusy"), "single/held recovery changed state");
                        g.onAction("recover", false, 0); g.onAction("recover", true, 0); g.onAction("recover", false, 0); stage = 4;
                    } else if (stage == 4 && !(Boolean) field(g, "saveBusy")) {
                        check("Autosave recovered".equals(field(g, "message")), "recovery failed: " + field(g,"message"));
                        check((Integer)field(g,"bananas") == 31, "wrong autosave inventory");
                        check(((Map<?, ?>)field(g, "blocks")).get(editKey).equals(5), "recovery lost slab");
                        g.onAction("load", true, 0); g.onAction("load", false, 0); g.onAction("load", true, 0); g.onAction("load", false, 0); stage = 5;
                    } else if (stage == 5 && !(Boolean)field(g,"saveBusy")) {
                        check("Game loaded".equals(field(g,"message")), "manual load failed");
                        check((Integer)field(g,"bananas") == 17, "autosave overwrote manual slot");
                        check(!((Map<?, ?>)field(g, "edits")).containsKey(editKey), "manual slot contains later edit");
                        System.out.println("AUTOSAVE_SMOKE_PASS: paused timer, separate slots, held-key protection and recovery");
                        getApplication().stop(); stage = 6;
                    }
                } catch (Throwable e) { e.printStackTrace(); System.exit(2); }
            }
        });
    }
}
