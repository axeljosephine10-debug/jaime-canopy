import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.util.List;

/** Exercises real hornet contact and HUD feedback in the rendered game. */
public class StingFeedbackSmoke extends Main {
    static Object field(Object o, String name) throws Exception { Field f=o.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(o); }
    static void check(boolean test, String message) { if (!test) throw new AssertionError(message); }
    public static void main(String[] args) {
        System.setProperty("jaimecanopy.saveDir", "/tmp/jaimecanopy-sting-smoke");
        StingFeedbackSmoke app=new StingFeedbackSmoke(); AppSettings settings=new AppSettings(true);
        settings.setResolution(1280,720); settings.setRenderer(AppSettings.LWJGL_OPENGL3); settings.setAudioRenderer(null);
        app.setSettings(settings); app.setShowSettings(false); app.start();
    }
    @Override public void simpleInitApp() {
        super.simpleInitApp();
        DisplayScreenshotAppState screen=new DisplayScreenshotAppState("docs/previews/", "hornet-sting-2026-12-03");
        screen.setIsNumbered(false); getStateManager().attach(screen);
        getStateManager().attach(new BaseAppState() {
            int stage; long started, phase; Geometry marker; Node hornet; Vector3f location;
            protected void initialize(Application app) {} protected void cleanup(Application app) {}
            protected void onEnable() {} protected void onDisable() {}
            public void update(float dt) {
                try {
                    MonkeyGame game=getStateManager().getState(MonkeyGame.class);
                    if (started==0) { started=System.nanoTime(); game.onAction("pause",true,0); }
                    double t=(System.nanoTime()-started)*1e-9;
                    if (stage==0 && t>15 && ((EnvironmentProbeControl)field(field(game,"skyState"),"skyProbe")).isReady()
                            && field(game,"hornetPrototype")!=null && field(game,"bananaPlantPrototype")!=null) {
                        Node root=(Node)field(field(game,"hud"),"root"); marker=(Geometry)root.getChild("sting-direction");
                        Vector3f pos=((Vector3f)field(game,"pos")).clone();
                        hornet=(Node)field(((List<?>)field(game,"enemies")).get(0),"node");
                        location=pos.add(0,1,-1.25f); hornet.setLocalTranslation(location);
                        getCamera().lookAtDirection(Vector3f.UNIT_X,Vector3f.UNIT_Y);
                        game.onAction("pause",true,0); stage=1; phase=System.nanoTime();
                    } else if (stage==1 && ((Integer)field(game,"health"))<100) {
                        check(marker.getCullHint()!=Spatial.CullHint.Always,"sting marker hidden");
                        check(marker.getLocalTranslation().x>640,"right-side sting not shown to right");
                        screen.takeScreenshot(); phase=System.nanoTime(); stage=2;
                    } else if (stage==2 && (System.nanoTime()-phase)>150_000_000L) {
                        game.onAction("pause",true,0); phase=System.nanoTime(); stage=3;
                    } else if (stage==3 && (System.nanoTime()-phase)>1_500_000_000L) {
                        check(marker.getCullHint()!=Spatial.CullHint.Always,"paused marker expired");
                        getCamera().lookAtDirection(Vector3f.UNIT_X.negate(),Vector3f.UNIT_Y); stage=4; phase=System.nanoTime();
                    } else if (stage==4 && (System.nanoTime()-phase)>200_000_000L) {
                        check(marker.getLocalTranslation().x<640,"indicator did not track camera turn");
                        hornet.setLocalTranslation(location.add(0,0,-12));
                        game.onAction("pause",true,0); stage=5; phase=System.nanoTime();
                    } else if (stage==5 && (System.nanoTime()-phase)>2_000_000_000L) {
                        check(marker.getCullHint()==Spatial.CullHint.Always,"marker did not expire");
                        Object hud=field(game,"hud");
                        java.lang.reflect.Method show=hud.getClass().getDeclaredMethod("showDamage", Vector3f.class); show.setAccessible(true);
                        show.invoke(hud,location); check(marker.getCullHint()!=Spatial.CullHint.Always,"show failed");
                        java.lang.reflect.Method reset=game.getClass().getDeclaredMethod("reset"); reset.setAccessible(true); reset.invoke(game);
                        check(marker.getCullHint()==Spatial.CullHint.Always,"reset retained indicator");
                        System.out.println("STING_FEEDBACK_PASS contact, bearing, turn, pause, expiry and reset"); getApplication().stop(); stage=6;
                    }
                    if (t>60) throw new AssertionError("timeout at stage "+stage);
                } catch(Throwable e) { e.printStackTrace(); System.exit(2); }
            }
        });
    }
}
