import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.input.JoystickAxis;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

/** Exercises real gameplay actions and updates without touching an existing world. */
public class MiningAndSplatHeadlessSmoke extends Main {
    static Object field(Object o, String name) throws Exception {
        Field f = o.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(o);
    }
    static Method method(String name, Class<?>... args) throws Exception {
        Method m = MonkeyGame.class.getDeclaredMethod(name, args);
        m.setAccessible(true);
        return m;
    }
    static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        MiningAndSplatHeadlessSmoke app = new MiningAndSplatHeadlessSmoke();
        AppSettings settings = new AppSettings(true);
        settings.setAudioRenderer(null);
        settings.setFrameRate(60);
        app.setSettings(settings);
        app.setShowSettings(false);
        app.start(JmeContext.Type.Headless);
    }
    @Override public void simpleInitApp() {
        super.simpleInitApp();
        getStateManager().attach(new BaseAppState() {
            int frames;
            @Override protected void initialize(Application app) {}
            @Override protected void cleanup(Application app) {}
            @Override protected void onEnable() {}
            @Override protected void onDisable() {}
            @Override public void update(float dt) {
                try {
                    if (++frames < 25) return;
                    MonkeyGame g = getStateManager().getState(MonkeyGame.class);
                    ((Vector3f) field(g, "pos")).set(22.5f, 14.01f, 6.5f);
                    getCamera().setLocation(new Vector3f(22.5f, 15.66f, 6.5f));
                    getCamera().lookAtDirection(new Vector3f(0, 0, -1), Vector3f.UNIT_Y);
                    Map<?, ?> blocks = (Map<?, ?>) field(g, "blocks");
                    Object target = method("hit", float.class).invoke(g, 6f);
                    check(target != null, "no trunk in sight");
                    int type = (Integer) blocks.get(target);
                    System.out.println("TARGET_TYPE=" + type);
                    String slot = type == 2 ? "five" : type == 3 ? "three" : type == 4 ? "six" : "two";
                    String inventory = type == 2 ? "paleLogs" : type == 3 ? "leaves" : type == 4 ? "warmLeaves" : "logs";
                    g.onAction(slot, true, 0);
                    g.onAction("use", true, 0);
                    check(blocks.containsKey(target), "block broke instantly");
                    Method mine = method("updateMining", float.class);
                    mine.invoke(g, .2f);
                    check(blocks.containsKey(target), "block broke before hold duration");
                    g.onAction("use", false, 0);
                    g.onAction("use", true, 0);
                    mine.invoke(g, .2f);
                    check(blocks.containsKey(target), "release failed to reset progress");
                    method("updateVoxelSelection").invoke(g);
                    Node selectionRoot = (Node) field(field(g, "voxelSelection"), "root");
                    check(selectionRoot.getChild("cracks-voxel").getLocalCullHint() != Spatial.CullHint.Always, "cracks missing during mining");
                    g.onAction("pause", true, 0);
                    check(selectionRoot.getChild("cracks-voxel").getLocalCullHint() == Spatial.CullHint.Always, "pause retained cracks");
                    g.onAction("pause", true, 0);
                    mine.invoke(g, .61f);
                    check(blocks.containsKey(target), "pause did not cancel held mining");
                    g.onAction("use", true, 0);
                    mine.invoke(g, .2f);
                    g.onAction("slotNext", true, 0);
                    mine.invoke(g, .61f);
                    check(blocks.containsKey(target), "slot change did not cancel held mining");
                    g.onAction(slot, true, 0);
                    g.onAction("use", true, 0);
                    mine.invoke(g, .2f);
                    getCamera().lookAtDirection(new Vector3f(0, 1, 0), Vector3f.UNIT_Z);
                    mine.invoke(g, .2f);
                    getCamera().lookAtDirection(new Vector3f(0, 0, -1), Vector3f.UNIT_Y);
                    mine.invoke(g, .2f);
                    check(blocks.containsKey(target), "looking away did not reset progress");
                    g.onAction("use", false, 0);
                    Object pad = field(g, "gamepad");
                    Method axis = pad.getClass().getDeclaredMethod("axis", String.class, float.class);
                    Method resetPad = pad.getClass().getDeclaredMethod("reset");
                    axis.setAccessible(true);
                    resetPad.setAccessible(true);
                    axis.invoke(pad, JoystickAxis.AXIS_XBOX_RIGHT_TRIGGER, .8f);
                    mine.invoke(g, .2f);
                    resetPad.invoke(pad);
                    mine.invoke(g, .61f);
                    check(blocks.containsKey(target), "controller reset did not cancel held mining");
                    axis.invoke(pad, JoystickAxis.AXIS_XBOX_RIGHT_TRIGGER, .8f);
                    mine.invoke(g, .81f);
                    check(!blocks.containsKey(target), "controller hold did not break block");
                    axis.invoke(pad, JoystickAxis.AXIS_XBOX_RIGHT_TRIGGER, 0f);
                    check((Integer) field(g, inventory) == 1, "mined material not collected");
                    g.onAction("use", false, 0);
                    g.onAction("place", true, 0);
                    check(blocks.containsKey(target), "could not replace mined block");
                    check((Integer) field(g, inventory) == 0, "placement did not consume inventory");
                    g.onAction("one", true, 0);
                    g.onAction("use", true, 0);
                    check((Integer) field(g, "bananas") == 4, "banana was not thrown");
                    Method actors = method("updateActors", float.class);
                    for (int i = 0; i < 50 && !((List<?>) field(g, "shots")).isEmpty(); i++) actors.invoke(g, .04f);
                    check(((List<?>) field(g, "shots")).isEmpty(), "shot failed to hit wall");
                    Node actorRoot = (Node) field(g, "actors");
                    check(actorRoot.getChild("banana-splat") != null, "surface impact left no splat");
                    method("reset").invoke(g);
                    check(actorRoot.getChild("banana-splat") == null, "restart retained splat");
                    ((Vector3f) field(g, "pos")).set(7.5f, -12.1f, .5f);
                    ((Vector3f) field(g, "velocity")).set(0, -5, 0);
                    g.update(.05f);
                    check(((Vector3f) field(g, "pos")).y > 10f, "fall did not respawn");
                    check((Integer) field(g, "health") == 80, "fall did not cost health");
                    System.out.println("MINING_SPLAT_FALL_PASS hold, release, pause, slot change, aim, controller reset, inventory, replacement, impact, reset");
                    getApplication().stop();
                } catch (Throwable error) {
                    error.printStackTrace();
                    System.exit(2);
                }
            }
        });
    }
}
