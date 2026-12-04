import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.app.state.VideoRecorderAppState;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import java.io.File;
import java.lang.reflect.Field;

/** Deterministic camera pan, recorded only after the scene has warmed for 15 seconds. */
public class CanopyMotionCapture extends Main {
    public static void main(String[] args) {
        System.setProperty("jaimecanopy.saveDir", "/tmp/jaimecanopy-motion-preview");
        CanopyMotionCapture app = new CanopyMotionCapture();
        AppSettings settings = new AppSettings(true); settings.setResolution(960, 540);
        settings.setRenderer(AppSettings.LWJGL_OPENGL3); settings.setAudioRenderer(null);
        app.setSettings(settings); app.setShowSettings(false); app.start();
    }
    public void simpleInitApp() {
        super.simpleInitApp();
        getStateManager().attach(new BaseAppState() {
            long started; int recorded, endFrames; VideoRecorderAppState recorder;
            protected void initialize(Application a) {} protected void cleanup(Application a) {}
            protected void onEnable() {} protected void onDisable() {}
            public void update(float dt) {
                try {
                    MonkeyGame game = getStateManager().getState(MonkeyGame.class);
                    if (started == 0) {
                        Field f = MonkeyGame.class.getDeclaredField("manualPause"); f.setAccessible(true); f.setBoolean(game, true);
                        f = MonkeyGame.class.getDeclaredField("actors"); f.setAccessible(true);
                        ((Node)f.get(game)).setCullHint(Spatial.CullHint.Always);
                        started = System.nanoTime();
                    }
                    if (recorder == null && (System.nanoTime() - started) >= 15_000_000_000L) {
                        recorder = new VideoRecorderAppState(new File(System.getProperty("jaimecanopy.motionFile")), .95f, 30);
                        getStateManager().attach(recorder);
                    }
                    if (recorder != null && recorded < 180) {
                        float t = recorded++ / 179f;
                        getCamera().setLocation(new Vector3f(14, 19, 20));
                        getCamera().lookAt(new Vector3f(-3 + t * 6, 25, 0), Vector3f.UNIT_Y);
                    } else if (recorded >= 180) {
                        if (endFrames++ == 0) getStateManager().detach(recorder);
                        if (endFrames > 10) {System.out.println("CANOPY_MOTION_PASS frames=" + recorded);getApplication().stop();}
                    }
                } catch (Throwable error) {error.printStackTrace();System.exit(2);}
            }
        });
    }
}
