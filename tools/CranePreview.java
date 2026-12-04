import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.function.Predicate;

/** Staged view and support/cleanup checks for the jungle cranes. */
public class CranePreview extends Main {
    static Object field(Object o,String name)throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    static void check(boolean value,String why){if(!value)throw new AssertionError(why);}
    public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-crane-preview");CranePreview app=new CranePreview();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);app.setSettings(s);app.setShowSettings(false);app.start();}
    @Override public void simpleInitApp(){super.simpleInitApp();
        DisplayScreenshotAppState capture=new DisplayScreenshotAppState("docs/previews/","jungle-crane-close-2026-12-03");capture.setIsNumbered(false);getStateManager().attach(capture);
        getStateManager().attach(new BaseAppState(){long started,captured;boolean tested;
            protected void initialize(Application app){} protected void cleanup(Application app){} protected void onEnable(){} protected void onDisable(){}
            @SuppressWarnings("unchecked") public void update(float dt){try{
                MonkeyGame game=getStateManager().getState(MonkeyGame.class);
                if(started==0){Field p=MonkeyGame.class.getDeclaredField("manualPause");p.setAccessible(true);p.setBoolean(game,true);started=System.nanoTime();}
                getCamera().setLocation(new Vector3f(25,17.5f,-9.5f));getCamera().lookAt(new Vector3f(28.5f,16.8f,-5.6f),Vector3f.UNIT_Y);
                Object gear=field(game,"jungleCranes");List<?> cranes=(List<?>)field(gear,"cranes");
                Node first=(Node)field(cranes.get(0),"node");Node cargo=(Node)field(cranes.get(0),"cargo");
                double seconds=(System.nanoTime()-started)*1e-9;
                if(seconds>15 && !tested && ((EnvironmentProbeControl)field(field(game,"skyState"),"skyProbe")).isReady() && cargo.getQuantity()>0){
                    check(cranes.size()==2,"expected two cranes");
                    check(first.getLocalCullHint()!=Spatial.CullHint.Always,"first crane not supported");
                    check(((Node)field(cranes.get(1),"node")).getLocalCullHint()!=Spatial.CullHint.Always,"second crane not supported");
                    Method refresh=gear.getClass().getDeclaredMethod("refresh",Predicate.class);refresh.setAccessible(true);
                    refresh.invoke(gear,(Predicate<Vector3f>)v->false);check(first.getLocalCullHint()==Spatial.CullHint.Always,"unsupported crane visible");
                    refresh.invoke(gear,(Predicate<Vector3f>)v->true);check(first.getLocalCullHint()!=Spatial.CullHint.Always,"supported crane hidden");
                    capture.takeScreenshot();captured=System.nanoTime();tested=true;
                }
                if(captured!=0 && System.nanoTime()-captured>2_000_000_000L){System.out.println("CRANE_PREVIEW_PASS: two supported cranes, suspended baskets and support gating");getApplication().stop();}
                if(seconds>45 && !tested)throw new AssertionError("crane assets or probe not ready");
            }catch(Throwable e){e.printStackTrace();System.exit(2);}}
        });
    }
}
