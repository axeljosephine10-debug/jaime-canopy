import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;

/** Warm HDR scene and inspect game, pause settings, then SSAO. */
public class NightSettingsPreview extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){NightSettingsPreview a=new NightSettingsPreview();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);s.setVSync(false);a.setSettings(s);a.setShowSettings(false);a.start();}
    @Override public void loseFocus(){}
    @Override public void simpleInitApp(){super.simpleInitApp();DisplayScreenshotAppState capture=new DisplayScreenshotAppState("docs/diagnostics/","night-new-settings");getStateManager().attach(capture);getStateManager().attach(new BaseAppState(){long started=System.nanoTime(),since;int stage;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);double elapsed=(System.nanoTime()-started)*1e-9;
            if(stage==0 && elapsed>15 && ((EnvironmentProbeControl)field(field(g,"skyState"),"skyProbe")).isReady() && field(g,"bananaPlantPrototype")!=null && field(g,"hornetPrototype")!=null){capture.takeScreenshot();stage=1;since=System.nanoTime();}
            else if(stage==1 && System.nanoTime()-since>2_000_000_000L){g.onAction("pause",true,0);stage=2;since=System.nanoTime();}
            else if(stage==2 && System.nanoTime()-since>2_000_000_000L){capture.takeScreenshot();stage=3;since=System.nanoTime();}
            else if(stage==3 && System.nanoTime()-since>2_000_000_000L){g.onAction("graphicsOpen",true,0);g.onAction("graphicsAo",true,0);stage=4;since=System.nanoTime();}
            else if(stage==4 && System.nanoTime()-since>2_000_000_000L){capture.takeScreenshot();stage=5;since=System.nanoTime();}
            else if(stage==5 && System.nanoTime()-since>2_000_000_000L){g.onAction("graphicsBack",true,0);g.onAction("pause",true,0);stage=6;since=System.nanoTime();}
            else if(stage==6 && System.nanoTime()-since>2_000_000_000L){capture.takeScreenshot();stage=7;since=System.nanoTime();}
            else if(stage==7 && System.nanoTime()-since>2_000_000_000L){System.out.println("NIGHT_SETTINGS_PREVIEW_PASS");getApplication().stop();}
            if(elapsed>80 && stage==0)throw new AssertionError("assets or probe not ready");
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
