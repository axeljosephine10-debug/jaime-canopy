import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;

/** Verifies menu navigation and persisted manual motion blur settings. */
public class GraphicsMenuHeadlessSmoke extends Main {
    static Object field(Object owner, String name) throws Exception {
        Field f = owner.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(owner);
    }
    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("jaimecanopy-graphics-smoke-");
        System.setProperty("jaimecanopy.saveDir", dir.toString());
        System.setProperty("jaimecanopy.skipMenu", "true");
        GraphicsMenuHeadlessSmoke app = new GraphicsMenuHeadlessSmoke();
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
                Object graphics = field(game, "graphicsState");
                Object settings = field(graphics, "graphicsSettings");
                Object post = field(field(graphics, "customPipeline"), "post");
                if (!(Boolean) field(settings, "motionBlur") || !(Boolean) field(post, "blur"))
                    throw new AssertionError("Motion blur default is off");
                game.onAction("pause", true, 0); game.onAction("graphicsOpen", true, 0);
                Object hud = field(game, "hud");
                if (!(Boolean) field(hud, "graphicsVisible")) throw new AssertionError("Menu did not open");
                game.onAction("graphicsMotionBlur", true, 0);
                if ((Boolean) field(settings, "motionBlur") || (Boolean) field(post, "blur"))
                    throw new AssertionError("Motion blur did not toggle off");
                game.onAction("graphicsMotionBlur", true, 0);
                if (!(Boolean) field(settings, "motionBlur") || !(Boolean) field(post, "blur"))
                    throw new AssertionError("Motion blur did not toggle on");
                game.onAction("graphicsScattering", true, 0);
                if ((Integer) field(settings, "lightScattering") != 2 || (Integer) field(post, "lightScattering") != 2)
                    throw new AssertionError("Strong scattering not applied");
                game.onAction("graphicsScattering", true, 0);
                if ((Integer) field(settings, "lightScattering") != 0 || (Integer) field(post, "lightScattering") != 0)
                    throw new AssertionError("Scattering did not turn off");
                game.onAction("graphicsShadowBudget", true, 0);
                if ((Integer) field(settings, "shadowViewsPerFrame") != 2
                        || (Integer) field(field(graphics, "customPipeline"), "shadowViewsPerFrame") != 2)
                    throw new AssertionError("Shadow view budget not applied");
                Object oldPoint = field(graphics, "lanternShadows");
                game.onAction("graphicsShadowResolution", true, 0);
                Object sun = field(graphics, "sunShadows"), point = field(graphics, "lanternShadows");
                if ((Integer) field(settings, "shadowMapSize") != 1024
                        || ((com.jme3.shadow.AbstractShadowRenderer) sun).getShadowMapSize() != 1024
                        || ((com.jme3.shadow.AbstractShadowRenderer) point).getShadowMapSize() != 1024
                        || point == oldPoint || field(field(game, "lanternLighting"), "shadowRenderer") != point)
                    throw new AssertionError("Shadow maps not resized or lantern not rebound");
                game.onAction("graphicsBack", true, 0);
                if ((Boolean) field(hud, "graphicsVisible")) throw new AssertionError("Back did not close menu");
                System.out.println("GRAPHICS_MENU_PASS scattering, shared view budget, both map resolutions, lantern rebind, motion blur and back"); getApplication().stop();
            } catch (Throwable error) { error.printStackTrace(); System.exit(2); } }
        });
    }
}
