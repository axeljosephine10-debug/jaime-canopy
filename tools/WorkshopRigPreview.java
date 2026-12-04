import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;

/** Captures the lit scene after the environment probe is ready, using an isolated save. */
public class WorkshopRigPreview extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){WorkshopRigPreview app=new WorkshopRigPreview();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);app.setSettings(s);app.setShowSettings(false);app.start();}
    @Override public void loseFocus() {}
    @Override public void simpleInitApp(){super.simpleInitApp();DisplayScreenshotAppState capture=new DisplayScreenshotAppState("docs/diagnostics/","workshop-rig");getStateManager().attach(capture);
        getStateManager().attach(new BaseAppState(){int stage;long start,last;
            protected void initialize(Application a){} protected void cleanup(Application a){} protected void onEnable(){} protected void onDisable(){}
            void camera(Vector3f at,Vector3f target){getCamera().setLocation(at);getCamera().lookAt(target,Vector3f.UNIT_Y);}
            public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);if(start==0)start=System.nanoTime();double elapsed=(System.nanoTime()-start)*1e-9;
                if(stage==0 && elapsed>15 && ((EnvironmentProbeControl)field(field(g,"skyState"),"skyProbe")).isReady()){Field pause=MonkeyGame.class.getDeclaredField("manualPause");pause.setAccessible(true);pause.setBoolean(g,true);camera(new Vector3f(80f,18.5f,11.5f),new Vector3f(87.5f,16.8f,5.4f));stage=1;last=System.nanoTime();}
                else if(stage==1 && System.nanoTime()-last>2_000_000_000L){capture.takeScreenshot();stage=2;last=System.nanoTime();}
                else if(stage==2 && System.nanoTime()-last>1_000_000_000L){camera(new Vector3f(85f,16.5f,2.4f),new Vector3f(88.25f,17.2f,7f));stage=3;last=System.nanoTime();}
                else if(stage==3 && System.nanoTime()-last>2_000_000_000L){capture.takeScreenshot();stage=4;last=System.nanoTime();}
                else if(stage==4 && System.nanoTime()-last>2_000_000_000L){System.out.println("WORKSHOP_RIG_PREVIEW_PASS");getApplication().stop();stage=5;}
                if(elapsed>80 && stage<5)throw new AssertionError("preview timed out");
            }catch(Throwable e){e.printStackTrace();System.exit(2);}}
        });
    }
}
