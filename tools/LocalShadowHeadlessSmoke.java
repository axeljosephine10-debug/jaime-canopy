import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.renderer.queue.RenderQueue.ShadowMode;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import java.lang.reflect.Field;
import java.util.IdentityHashMap;
import java.util.Map;

/** Verifies that moving the camera never changes voxel geometry shadow participation. */
public class LocalShadowHeadlessSmoke extends Main {
    static Object field(Object owner, String name) throws Exception {
        Field f = owner.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(owner);
    }
    public static void main(String[] args) {
        System.setProperty("jaimecanopy.saveDir", "/tmp/jaimecanopy-shadow-mode");
        System.setProperty("jaimecanopy.skipMenu", "true");
        LocalShadowHeadlessSmoke app = new LocalShadowHeadlessSmoke();
        AppSettings settings = new AppSettings(true); settings.setAudioRenderer(null);
        app.setSettings(settings); app.setShowSettings(false); app.start(JmeContext.Type.Headless);
    }
    @Override public void simpleInitApp() {
        super.simpleInitApp();
        getStateManager().attach(new BaseAppState() {
            int frames;
            protected void initialize(Application a) {} protected void cleanup(Application a) {}
            protected void onEnable() {} protected void onDisable() {}
            public void update(float dt) { try {
                if (++frames < 30) return;
                MonkeyGame game = getStateManager().getState(MonkeyGame.class);
                Node world = (Node) field(game, "world"); world.updateGeometricState();
                Map<Spatial, ShadowMode> initial = new IdentityHashMap<>();
                world.depthFirstTraversal(s -> { if (s instanceof Geometry && s.getName() != null
                        && s.getName().startsWith("jaimecanopy-")) initial.put(s, s.getLocalShadowMode()); });
                if (initial.isEmpty()) throw new AssertionError("No voxel geometries");
                getCamera().setLocation(new Vector3f(80, 16, 0));
                for (int i = 0; i < 10; i++) ((com.jme3.app.state.AppState) field(game, "worldState")).update(.05f);
                initial.forEach((s, mode) -> { if (s.getLocalShadowMode() != mode)
                    throw new AssertionError("Camera movement changed shadow mode"); });
                System.out.println("LOCAL_SHADOW_PASS stable geometries=" + initial.size());
                getApplication().stop();
            } catch (Throwable error) { error.printStackTrace(); System.exit(2); } }
        });
    }
}
