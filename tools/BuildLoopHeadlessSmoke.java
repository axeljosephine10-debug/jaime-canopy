import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.util.Map;

public class BuildLoopHeadlessSmoke extends Main {
    private static Object field(Object o, String name) throws Exception {
        Field f = o.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(o);
    }
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        BuildLoopHeadlessSmoke app = new BuildLoopHeadlessSmoke();
        AppSettings settings = new AppSettings(true); settings.setResolution(960, 540);
        settings.setRenderer(AppSettings.LWJGL_OPENGL3); settings.setAudioRenderer(null);
        app.setSettings(settings); app.setShowSettings(false); app.start(com.jme3.system.JmeContext.Type.Headless);
    }
    @Override public void simpleInitApp() {
        super.simpleInitApp();
        getStateManager().attach(new BaseAppState() {
            private float elapsed; private int stage; private int movementFrames; private Vector3f movementStart;
            protected void initialize(Application app) {}
            protected void cleanup(Application app) {}
            protected void onEnable() {}
            protected void onDisable() {}
            public void update(float dt) {
                elapsed += dt;
                if (elapsed < 1 || stage == 2) return;
                try {
                    MonkeyGame game = getStateManager().getState(MonkeyGame.class);
                    if (stage == 1) {
                        if (++movementFrames < 40) return;
                        game.onAction("forward", false, 0);
                        Vector3f after = (Vector3f) field(game, "pos");
                        check(after.x > movementStart.x + .3f, "forward movement did not advance: " + after);
                        System.out.println("GAMEPLAY_SMOKE_PASS: spawn, mine, collect, select slab, place, spend, move");
                        stage = 2;
                        getApplication().stop();
                        return;
                    }
                    Vector3f pos = ((Vector3f) field(game, "pos")).clone();
                    check(Math.abs(pos.y - 14f) < .1f, "spawn is not standing on the platform: " + pos);
                    Vector3f look = new Vector3f(1, -2, 0).normalizeLocal();
                    getCamera().lookAtDirection(look, Vector3f.UNIT_Y);
                    Map<?, ?> blocks = (Map<?, ?>) field(game, "blocks");
                    int before = blocks.size();
                    game.onAction("two", true, 0); MiningSmokeSupport.mine(game);
                    check(((Integer) field(game, "logs")) == 1, "breaking did not add wood");
                    check(blocks.size() == before - 1, "breaking did not remove one voxel");
                    game.onAction("shape", true, 0); game.onAction("place", true, 0);
                    check(((Integer) field(game, "logs")) == 0, "placing did not spend wood");
                    check(blocks.size() == before, "placing did not restore one voxel");
                    check(blocks.containsValue(5), "placed voxel is not a slab");
                    movementStart = ((Vector3f) field(game, "pos")).clone();
                    game.onAction("forward", true, 0);
                    stage = 1;
                } catch (Throwable t) {
                    t.printStackTrace(); System.exit(2);
                }
            }
        });
    }
}
