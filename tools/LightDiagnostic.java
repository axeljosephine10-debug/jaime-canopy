import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.app.state.ScreenshotAppState;
import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;

public class LightDiagnostic extends Main {
    public static void main(String[] args) {
        LightDiagnostic app=new LightDiagnostic(); AppSettings settings=new AppSettings(true);
        settings.setResolution(1280,720); settings.setRenderer(AppSettings.LWJGL_OPENGL3);
        settings.setAudioRenderer(null); app.setSettings(settings); app.setShowSettings(false); app.start();
    }
    @Override public void simpleInitApp() {
        super.simpleInitApp();
        ScreenshotAppState screen=new ScreenshotAppState("/tmp/", "monkey-canopy-early");
        screen.setIsNumbered(false); getStateManager().attach(screen);
        getStateManager().attach(new BaseAppState() {
            long started; boolean first, second, third;
            protected void initialize(Application app) {} protected void cleanup(Application app) {}
            protected void onEnable() {} protected void onDisable() {}
            public void update(float dt) {
                try {
                    MonkeyGame game=getStateManager().getState(MonkeyGame.class);
                    Field p=MonkeyGame.class.getDeclaredField("pos"); p.setAccessible(true);
                    ((Vector3f)p.get(game)).set(40f,23f,11f);
                    Field v=MonkeyGame.class.getDeclaredField("velocity"); v.setAccessible(true);
                    ((Vector3f)v.get(game)).set(0,0,0);
                    getCamera().lookAtDirection(new Vector3f(-18,3,-11).normalizeLocal(),Vector3f.UNIT_Y);
                    if(started==0) started=System.nanoTime();
                    double seconds=(System.nanoTime()-started)*1e-9;
                    if(seconds>=15 && !first) {first=true;screen.setFileName("light-baseline");screen.takeScreenshot();}
                    if(seconds>=17 && !second) {second=true;getRootNode().removeLight(getRootNode().getControl(com.jme3.environment.EnvironmentProbeControl.class));}
                    if(seconds>=20 && !third) {third=true;screen.setFileName("light-no-probe");screen.takeScreenshot();}
                    if(seconds>=22) getApplication().stop();
                } catch(Exception e) {e.printStackTrace(); System.exit(2);}
            }
        });
    }
}
