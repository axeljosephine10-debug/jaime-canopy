import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import java.lang.reflect.Method;

/** Checks walkable clearance and support from the bridge through the first treehouse door. */
public class BridgePassageHeadlessSmoke extends Main {
    public static void main(String[] args) {
        BridgePassageHeadlessSmoke a = new BridgePassageHeadlessSmoke();
        AppSettings s = new AppSettings(true);
        s.setResolution(960, 540);
        s.setRenderer(AppSettings.LWJGL_OPENGL3);
        s.setAudioRenderer(null);
        a.setSettings(s);
        a.setShowSettings(false);
        a.start(com.jme3.system.JmeContext.Type.Headless);
    }
    public void simpleInitApp() {
        super.simpleInitApp();
        getStateManager().attach(new BaseAppState() {
            int frames;
            protected void initialize(Application a) {}
            protected void cleanup(Application a) {}
            protected void onEnable() {}
            protected void onDisable() {}
            public void update(float dt) {
                if (++frames < 10) return;
                try {
                    MonkeyGame g = getStateManager().getState(MonkeyGame.class);
                    Method collision = MonkeyGame.class.getDeclaredMethod("collision", Vector3f.class);
                    collision.setAccessible(true);
                    for (float x = 7.5f; x <= 28; x += .25f) {
                        if ((Boolean) collision.invoke(g, new Vector3f(x, 14.01f, .5f)))
                            throw new AssertionError("Blocked passage at x=" + x);
                        if (!(Boolean) collision.invoke(g, new Vector3f(x, 13.99f, .5f)))
                            throw new AssertionError("Missing floor at x=" + x);
                    }
                    System.out.println("BRIDGE_PASSAGE_PASS clearance and floor from spawn to house entrance");
                    getApplication().stop();
                } catch (Throwable e) { e.printStackTrace(); System.exit(2); }
            }
        });
    }
}
