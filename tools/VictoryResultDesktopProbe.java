import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.system.AppSettings;
import java.lang.reflect.*;
import java.util.List;

/** Stages victory, then observes the real desktop Enter and walk events. */
public class VictoryResultDesktopProbe extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void set(Object o,String n,Object v)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.set(o,v);}
    static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    public static void main(String[] args){System.setProperty("jaimecanopy.skipMenu","true");VictoryResultDesktopProbe a=new VictoryResultDesktopProbe();AppSettings s=new AppSettings(true);s.setTitle("Jaime's Canopy Victory Input 8626");s.setResolution(Integer.getInteger("victory.width",960),Integer.getInteger("victory.height",540));s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);s.setFrameRate(60);a.setSettings(s);a.setShowSettings(false);a.start();}
    @Override public void loseFocus(){}
    @Override public void simpleInitApp(){super.simpleInitApp();DisplayScreenshotAppState capture=new DisplayScreenshotAppState("docs/diagnostics/",System.getProperty("victory.output","victory-continue"));getStateManager().attach(capture);getStateManager().attach(new BaseAppState(){int stage;long start,since;float initialX;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        @SuppressWarnings("unchecked") public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);Vector3f p=(Vector3f)field(g,"pos");long now=System.nanoTime();if(start==0)start=now;
            if(stage==0 && now-start>15_000_000_000L && ((EnvironmentProbeControl)field(field(g,"skyState"),"skyProbe")).isReady() && field(g,"bananaPlantPrototype")!=null){List<Object> enemies=(List<Object>)field(g,"enemies");for(Object e:enemies)((Node)field(e,"node")).removeFromParent();enemies.clear();set(g,"bananas",3);set(g,"health",75);p.set(7.5f,14.01f,.5f);((Vector3f)field(g,"velocity")).set(0,0,0);getCamera().lookAtDirection(Vector3f.UNIT_X,Vector3f.UNIT_Y);stage=1;}
            else if(stage==1 && (Boolean)field(g,"ended")){since=now;stage=2;}
            else if(stage==2 && now-since>800_000_000L){capture.takeScreenshot();stage=3;System.out.println("VICTORY_DESKTOP_READY");}
            else if(stage==3 && !(Boolean)field(g,"ended")){check((Boolean)field(g,"victoryContinued"),"victory choice not recorded");check((Integer)field(g,"health")==75&&(Integer)field(g,"bananas")==3,"continuation changed progress");check(!getInputManager().isCursorVisible(),"cursor not captured");initialX=p.x;stage=4;System.out.println("VICTORY_DESKTOP_RESUMED");}
            else if(stage==4 && p.x>initialX+1f){check(!(Boolean)field(g,"ended"),"victory repeated");System.out.println("VICTORY_DESKTOP_PASS movement="+(p.x-initialX));stage=5;getApplication().stop();}
            if(now-start>90_000_000_000L && stage<5)throw new AssertionError("timeout at stage "+stage);
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
