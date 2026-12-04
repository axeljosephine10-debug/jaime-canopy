import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;

/** Exercises real menu changes and an on/off fullscreen transition in an isolated run. */
public class GraphicsMenuDesktopProbe extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    public static void main(String[] args){GraphicsMenuDesktopProbe a=new GraphicsMenuDesktopProbe();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
    @Override public void loseFocus(){}
    @Override public void simpleInitApp(){super.simpleInitApp();DisplayScreenshotAppState capture=new DisplayScreenshotAppState("docs/diagnostics/","graphics-settings");getStateManager().attach(capture);getStateManager().attach(new BaseAppState(){long started=System.nanoTime(),since;int stage;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);double elapsed=(System.nanoTime()-started)*1e-9;
            if(stage==0&&elapsed>15&&((EnvironmentProbeControl)field(field(g,"skyState"),"skyProbe")).isReady()&&field(g,"bananaPlantPrototype")!=null){check(getRootNode().getChild("first-person-arms")==null,"arms still present");g.onAction("pause",true,0);g.onAction("graphicsOpen",true,0);g.onAction("graphicsBloom",true,0);stage=1;since=System.nanoTime();}
            else if(stage==1&&System.nanoTime()-since>2_000_000_000L){capture.takeScreenshot();stage=2;since=System.nanoTime();}
            else if(stage==2&&System.nanoTime()-since>2_000_000_000L){g.onAction("graphicsFullscreen",true,0);stage=3;since=System.nanoTime();}
            else if(stage==3&&System.nanoTime()-since>5_000_000_000L){check(getContext().getSettings().isFullscreen(),"fullscreen request not applied");System.out.println("FULLSCREEN_ON size="+getCamera().getWidth()+"x"+getCamera().getHeight());capture.takeScreenshot();stage=4;since=System.nanoTime();}
            else if(stage==4&&System.nanoTime()-since>2_000_000_000L){g.onAction("graphicsFullscreen",true,0);stage=5;since=System.nanoTime();}
            else if(stage==5&&System.nanoTime()-since>5_000_000_000L){check(!getContext().getSettings().isFullscreen(),"windowed request not applied");check(getCamera().getWidth()==1280 && getCamera().getHeight()==720,"window size was not restored");System.out.println("FULLSCREEN_OFF size="+getCamera().getWidth()+"x"+getCamera().getHeight());g.onAction("graphicsBack",true,0);g.onAction("pause",true,0);System.out.println("GRAPHICS_MENU_DESKTOP_PASS");getApplication().stop();}
            if(elapsed>80&&stage==0)throw new AssertionError("assets did not load");
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
