import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.bounding.BoundingBox;
import com.jme3.scene.Node;
import com.jme3.system.AppSettings;
import com.simsilica.lemur.Button;
import com.simsilica.lemur.GuiGlobals;
import java.lang.reflect.Field;

/** Observes the startup menu while desktop input is sent to the game window. */
public class StartMenuInputProbe extends Main {
    static Object field(Object o, String name) throws Exception {
        Field f = o.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(o);
    }
    public static void main(String[] args) {
        StartMenuInputProbe app = new StartMenuInputProbe();
        AppSettings settings = new AppSettings(true);
        settings.setTitle("Jaime's Canopy Start Input 8625");
        settings.setResolution(960, 540);
        settings.setRenderer(AppSettings.LWJGL_OPENGL3);
        settings.setAudioRenderer(null);
        app.setSettings(settings);
        app.setShowSettings(false);
        app.start();
    }
    @Override public void simpleInitApp() {
        super.simpleInitApp();
        getInputManager().addListener((com.jme3.input.controls.ActionListener) (name, pressed, tpf) -> System.out.printf("START_INPUT %s %s%n", name, pressed), "help", "startAccept", "startNext", "startPrevious");
        getStateManager().attach(new BaseAppState() {
            long started, last;
            protected void initialize(Application app) { }
            protected void cleanup(Application app) { }
            protected void onEnable() { }
            protected void onDisable() { }
            public void update(float dt) {
                try {
                    long now = System.nanoTime();
                    if (started == 0) started = now;
                    if (now - last > 250_000_000L) {
                        MonkeyGame game = getStateManager().getState(MonkeyGame.class);
                        Object hud = field(game, "hud");
                        Object look = field(game, "cameraLook");
                        Node root = (Node) field(hud, "root");
                        System.out.printf("START_STATE opening=%s guide=%s cursor=%s events=%s look=%s bananas=%s busy=%s mouse=%s%n", field(game, "opening"), field(hud, "helpVisible"), getInputManager().isCursorVisible(), GuiGlobals.getInstance().isCursorEventsEnabled(), field(look, "enabled"), field(game, "bananas"), field(game, "saveBusy"), getInputManager().getCursorPosition());
                        Node panel = (Node) root.getChild("start-menu");
                        if (panel != null) {
                            root.updateGeometricState();
                            panel.depthFirstTraversal(s -> {
                                if (s instanceof Button && s.getName().startsWith("start-")) {
                                    BoundingBox b = (BoundingBox) s.getWorldBound();
                                    System.out.printf("START_BUTTON %s %.0f %.0f%n", s.getName(), b.getCenter().x, getCamera().getHeight() - b.getCenter().y);
                                }
                            });
                        }
                        last = now;
                    }
                    if (now - started > 70_000_000_000L) getApplication().stop();
                } catch (Throwable ex) { ex.printStackTrace(); System.exit(2); }
            }
        });
    }
}
