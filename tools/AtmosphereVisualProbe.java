import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;

/** Fixed, fully warmed moonlit scene with paired AO captures and pause menu. */
public class AtmosphereVisualProbe extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void set(Object o,String n,Object v)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.set(o,v);}
    public static void main(String[] args){AtmosphereVisualProbe a=new AtmosphereVisualProbe();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);s.setVSync(false);a.setSettings(s);a.setShowSettings(false);a.start();}
    @Override public void loseFocus(){}
    @Override public void simpleInitApp(){super.simpleInitApp();DisplayScreenshotAppState capture=new DisplayScreenshotAppState("docs/diagnostics/","atmosphere-v3");getStateManager().attach(capture);getStateManager().attach(new BaseAppState(){long started=System.nanoTime(),since;int stage;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);double elapsed=(System.nanoTime()-started)*1e-9;
            if(stage==0 && elapsed>15 && ((EnvironmentProbeControl)field(field(g,"skyState"),"skyProbe")).isReady() && field(g,"bananaPlantPrototype")!=null && field(g,"hornetPrototype")!=null){set(g,"manualPause",true);stage=1;since=System.nanoTime();}
            if(stage>=1){getCamera().setLocation(new Vector3f(22.5f,15.66f,6.5f));getCamera().lookAt(new Vector3f(28.5f,17f,-3.5f),Vector3f.UNIT_Y);}
            if(stage==1&&System.nanoTime()-since>2_000_000_000L){capture.takeScreenshot();stage=2;since=System.nanoTime();}
            else if(stage==2&&System.nanoTime()-since>2_000_000_000L){g.onAction("pause",true,0);g.onAction("pause",true,0);stage=3;since=System.nanoTime();}
            else if(stage==3&&System.nanoTime()-since>2_000_000_000L){capture.takeScreenshot();stage=31;since=System.nanoTime();}
            else if(stage==31&&System.nanoTime()-since>1_000_000_000L){g.onAction("graphicsOpen",true,0);g.onAction("graphicsAo",true,0);stage=4;since=System.nanoTime();}
            else if(stage==4&&System.nanoTime()-since>3_000_000_000L){capture.takeScreenshot();stage=41;since=System.nanoTime();}
            else if(stage==41&&System.nanoTime()-since>1_000_000_000L){g.onAction("graphicsBack",true,0);g.onAction("pause",true,0);set(g,"manualPause",true);stage=5;since=System.nanoTime();}
            else if(stage==5&&System.nanoTime()-since>2_000_000_000L){capture.takeScreenshot();stage=6;since=System.nanoTime();}
            else if(stage==6&&System.nanoTime()-since>2_000_000_000L){System.out.println("ATMOSPHERE_VISUAL_PASS");getApplication().stop();}
            if(elapsed>80&&stage==0)throw new AssertionError("assets or probe not ready");
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
