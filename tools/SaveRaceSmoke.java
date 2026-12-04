import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;

/** Exercises real asynchronous save/load completions across a round restart. */
public class SaveRaceSmoke extends Main {
    static Object field(Object o, String name) throws Exception {
        Field f = o.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(o);
    }
    static void set(Object o, String name, Object value) throws Exception {
        Field f = o.getClass().getDeclaredField(name); f.setAccessible(true); f.set(o, value);
    }
    static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); }
    static Path directory;
    public static void main(String[] args) throws Exception {
        directory = Files.createTempDirectory("jaimecanopy-save-race-");
        System.setProperty("jaimecanopy.saveDir", directory.toString());
        SaveRaceSmoke app = new SaveRaceSmoke(); AppSettings settings = new AppSettings(true);
        settings.setResolution(960, 540); settings.setRenderer(AppSettings.LWJGL_OPENGL3);
        settings.setAudioRenderer(null); app.setSettings(settings); app.setShowSettings(false); app.start();
    }
    public void simpleInitApp() {
        super.simpleInitApp();
        getStateManager().attach(new BaseAppState() {
            int stage, frames; CountDownLatch gate;
            protected void initialize(Application app) {} protected void cleanup(Application app) {}
            protected void onEnable() {} protected void onDisable() {}
            void block(MonkeyGame game) throws Exception {
                gate = new CountDownLatch(1);
                CountDownLatch latch = gate;
                ((ExecutorService) field(game, "saveWorker")).submit(() -> {
                    try { latch.await(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                });
            }
            void restart(MonkeyGame game) throws Exception {
                game.onAction("restart", true, 0); game.onAction("restart", false, 0);
                game.onAction("restart", true, 0); game.onAction("restart", false, 0);
                set(game, "message", "new round");
            }
            public void update(float dt) {
                try {
                    MonkeyGame game = getStateManager().getState(MonkeyGame.class);
                    if (stage == 0) {
                        if (++frames < 30) return;
                        game.onAction("load", true, 0); game.onAction("load", true, 0);
                        check(!(Boolean) field(game, "saveBusy"), "held key triggered load");
                        game.onAction("load", false, 0);
                        set(game, "loadDeadline", System.nanoTime() - 1);
                        game.onAction("load", true, 0); game.onAction("load", false, 0);
                        check(!(Boolean) field(game, "saveBusy"), "expired confirmation triggered load");
                        game.onAction("pause", true, 0);
                        check((Long) field(game, "loadDeadline") == 0L, "pause retained load confirmation");
                        game.onAction("pause", true, 0);
                        block(game); set(game, "bananas", 17); game.onAction("save", true, 0);
                        game.onAction("load", true, 0); game.onAction("load", false, 0); game.onAction("load", true, 0); game.onAction("load", false, 0);
                        check("Another save or load is in progress".equals(field(game, "message")), "missing busy feedback");
                        game.onAction("recover", true, 0); game.onAction("recover", false, 0);
                        check("Another save or load is in progress".equals(field(game, "message")), "missing recovery busy feedback");
                        restart(game); gate.countDown(); stage = 1;
                    } else if (stage == 1 && !(Boolean) field(game, "saveBusy")) {
                        check("new round".equals(field(game, "message")), "old save status replaced new-round message");
                        check(Files.exists(directory.resolve("world.save")), "old snapshot did not finish writing");
                        block(game); game.onAction("load", true, 0); game.onAction("load", false, 0); game.onAction("load", true, 0); game.onAction("load", false, 0); restart(game); gate.countDown(); stage = 2;
                    } else if (stage == 2 && !(Boolean) field(game, "saveBusy")) {
                        check("new round".equals(field(game, "message")), "old load status replaced new-round message");
                        check((Integer) field(game, "bananas") == 5, "old load changed new-round inventory");
                        Files.delete(directory.resolve("world.save"));
                        block(game); game.onAction("load", true, 0); game.onAction("load", false, 0); game.onAction("load", true, 0); game.onAction("load", false, 0); restart(game); gate.countDown(); stage = 3;
                    } else if (stage == 3 && !(Boolean) field(game, "saveBusy")) {
                        check("new round".equals(field(game, "message")), "old failure replaced new-round message");
                        System.out.println("SAVE_RACE_PASS: busy feedback and stale save/load success/failure across restart");
                        stage = 4; getApplication().stop();
                    }
                } catch (Throwable error) { error.printStackTrace(); System.exit(2); }
            }
        });
    }
}
