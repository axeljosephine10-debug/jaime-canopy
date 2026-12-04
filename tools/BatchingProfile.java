import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.util.*;

/** Fixed camera in the normal game update loop; uses a temporary save directory. */
public class BatchingProfile extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){BatchingProfile a=new BatchingProfile();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);s.setVSync(false);s.setFrameRate(-1);a.setSettings(s);a.setShowSettings(false);a.start();}
    @Override public void loseFocus() {}
    @Override public void simpleInitApp(){super.simpleInitApp();DisplayScreenshotAppState capture=new DisplayScreenshotAppState("docs/diagnostics/",System.getProperty("profile.output","batching-crane"));getStateManager().attach(capture);getStateManager().attach(new BaseAppState(){long started,ready;boolean captured;List<Float> frames=new ArrayList<>();protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{if(started==0)started=System.nanoTime();double elapsed=(System.nanoTime()-started)*1e-9;MonkeyGame g=getStateManager().getState(MonkeyGame.class);
            if(ready==0 && elapsed>15 && ((EnvironmentProbeControl)field(field(g,"skyState"),"skyProbe")).isReady() && field(g,"bananaPlantPrototype")!=null){getCamera().setLocation(new Vector3f(26f,17.2f,-10f));getCamera().lookAt(new Vector3f(28.5f,17f,-3.5f),Vector3f.UNIT_Y);ready=System.nanoTime();}
            if(ready!=0){((Vector3f)field(g,"pos")).set(26f,15.55f,-10f);((Vector3f)field(g,"velocity")).set(0,0,0);double t=(System.nanoTime()-ready)*1e-9;if(t>5 && dt>0)frames.add(dt*1000);if(t>7&&!captured){capture.takeScreenshot();captured=true;}if(t>=15){Collections.sort(frames);System.out.printf(Locale.ROOT,"BATCH_PROFILE count=%d median_ms=%.3f p95_ms=%.3f enabled=%s%n",frames.size(),frames.get(frames.size()/2),frames.get((int)(frames.size()*.95)),System.getProperty("jaimecanopy.cullFarFoliage","true"));System.out.println("BATCH_PROFILE_PASS");getApplication().stop();}}
            if(elapsed>80 && ready==0)throw new AssertionError("assets did not load");
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
