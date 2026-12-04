import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.util.List;

/** Fixed-camera comparisons of a low-altitude haze. */
public class HazeComparison extends Main {
    static Object field(Object o,String name)throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-haze-preview");System.setProperty("jaimecanopy.altitudeHaze","true");HazeComparison a=new HazeComparison();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
    @Override public void simpleInitApp(){super.simpleInitApp();DisplayScreenshotAppState capture=new DisplayScreenshotAppState("docs/diagnostics/","haze-spawn-off");capture.setIsNumbered(false);getStateManager().attach(capture);getStateManager().attach(new BaseAppState(){long started,last;int stage;com.jme3.post.Filter haze;
        protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);if(started==0){g.onAction("pause",true,0);haze=((com.jme3.post.FilterPostProcessor)field(field(g,"graphicsState"),"postProcessor")).getFilterList().get(0);if(!haze.getClass().getSimpleName().equals("AltitudeHazeFilter"))throw new AssertionError("haze filter missing");haze.setEnabled(false);started=System.nanoTime();}double t=(System.nanoTime()-started)*1e-9;boolean ready=((EnvironmentProbeControl)field(field(g,"skyState"),"skyProbe")).isReady() && field(g,"hornetPrototype")!=null && field(g,"bananaPlantPrototype")!=null && ((List<?>)field(field(g,"lanternLighting"),"lights")).size()==6;
            if(stage==0 && t>15 && ready){capture.takeScreenshot();last=System.nanoTime();stage=1;}
            else if(stage==1 && System.nanoTime()-last>2_000_000_000L){haze.setEnabled(true);capture.setFileName("haze-spawn-on");capture.takeScreenshot();last=System.nanoTime();stage=2;}
            else if(stage==2 && System.nanoTime()-last>2_000_000_000L){getCamera().setLocation(new Vector3f(14f,13.7f,8f));getCamera().lookAt(new Vector3f(22f,8f,0f),Vector3f.UNIT_Y);haze.setEnabled(false);capture.setFileName("haze-down-off");last=System.nanoTime();stage=3;}
            else if(stage==3 && System.nanoTime()-last>1_000_000_000L){capture.takeScreenshot();last=System.nanoTime();stage=4;}
            else if(stage==4 && System.nanoTime()-last>2_000_000_000L){haze.setEnabled(true);capture.setFileName("haze-down-on");capture.takeScreenshot();last=System.nanoTime();stage=5;}
            else if(stage==5 && System.nanoTime()-last>2_000_000_000L){System.out.println("HAZE_COMPARISON_PASS");stage=6;getApplication().stop();}
            if(t>60 && stage==0)throw new AssertionError("scene not ready");
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
