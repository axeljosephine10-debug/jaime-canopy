import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Exercises the installed desktop game camera and pause behavior in a separate save. */
public class FirstPersonCameraSmoke extends Main {
    static Object field(Object o, String name) throws Exception {
        Field f = o.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(o);
    }
    static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
    public static void main(String[] args) {
        System.setProperty("jaimecanopy.saveDir", "/tmp/jaimecanopy-camera-smoke");
        FirstPersonCameraSmoke a = new FirstPersonCameraSmoke(); AppSettings s = new AppSettings(true);
        s.setResolution(960, 540); s.setRenderer(AppSettings.LWJGL_OPENGL3); s.setAudioRenderer(null);
        a.setSettings(s); a.setShowSettings(false); a.start();
    }
    @Override public void simpleInitApp() {
        super.simpleInitApp();
        getStateManager().attach(new BaseAppState() {
            int frames;
            protected void initialize(Application a) {} protected void cleanup(Application a) {}
            protected void onEnable() {} protected void onDisable() {}
            public void update(float dt) {
                try {
                    if (++frames < 30) return;
                    MonkeyGame g = getStateManager().getState(MonkeyGame.class);
                    check(!getFlyByCamera().isEnabled(), "flycam remains enabled");
                    float fov = (float)Math.toDegrees(2 * Math.atan(getCamera().getFrustumTop()/getCamera().getFrustumNear()));
                    check(Math.abs(fov - 90) < .01f, "wrong vertical FOV " + fov);
                    check(Math.abs(getCamera().getFrustumNear() - .05f) < .001f, "wrong near plane");
                    getCamera().resize(1200, 600, true);
                    float resizedFov = (float)Math.toDegrees(2 * Math.atan(getCamera().getFrustumTop()/getCamera().getFrustumNear()));
                    check(Math.abs(resizedFov - 90) < .01f, "vertical FOV changed on resize: " + resizedFov);
                    Object look = field(g, "cameraLook");
                    Method analog = look.getClass().getDeclaredMethod("onAnalog", String.class, float.class, float.class);
                    analog.setAccessible(true);
                    Vector3f before = getCamera().getDirection().clone();
                    analog.invoke(look, "monkey-look-right", .2f, dt);
                    Vector3f after = getCamera().getDirection().clone();
                    check(before.distance(after) > .1f, "mouse look did not rotate");
                    g.onAction("pause", true, 0);
                    analog.invoke(look, "monkey-look-right", .2f, dt);
                    check(after.distance(getCamera().getDirection()) < .0001f, "camera rotated while paused");
                    g.onAction("pause", true, 0);
                    analog.invoke(look, "monkey-look-up", 10f, dt);
                    check(getCamera().getDirection().y < 1f && getCamera().getDirection().y > .99f, "pitch limit");
                    System.out.println("CAMERA_SMOKE_PASS verticalFov=" + fov + " near=" + getCamera().getFrustumNear() + " look=true pause=true pitch=true");
                    getApplication().stop();
                } catch (Throwable e) { e.printStackTrace(); System.exit(2); }
            }
        });
    }
}
