import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.app.state.ScreenshotAppState;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

/** Exercises guide pause, nested manual pause, frozen gameplay, and safe resume. */
public class PauseSmoke extends Main {
    static boolean cameraEnabled(MonkeyGame g)throws Exception{Object c=field(g,"cameraLook");Method m=c.getClass().getDeclaredMethod("isEnabled");m.setAccessible(true);return (Boolean)m.invoke(c);}
 static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void setFloat(Object o,String n,float v)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.setFloat(o,v);}
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    public static void main(String[] args){PauseSmoke a=new PauseSmoke();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
    public void simpleInitApp(){super.simpleInitApp();ScreenshotAppState screen=new ScreenshotAppState("/tmp/","pause-guide");screen.setIsNumbered(false);getStateManager().attach(screen);getStateManager().attach(new BaseAppState(){int stage,frames,health,bananas,selected;long started;Vector3f player,enemy;Object patch;Method paused;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);if(started==0)started=System.nanoTime();double elapsed=(System.nanoTime()-started)*1e-9;
            if(stage==0 && ++frames>20){patch=((List<?>)field(g,"pickups")).get(0);setFloat(patch,"remaining",15f);player=((Vector3f)field(g,"pos")).clone();Node bee=(Node)field(((List<?>)field(g,"enemies")).get(0),"node");enemy=bee.getLocalTranslation().clone();health=(Integer)field(g,"health");bananas=(Integer)field(g,"bananas");selected=(Integer)field(g,"selected");paused=MonkeyGame.class.getDeclaredMethod("paused");paused.setAccessible(true);g.onAction("help",true,0);check((Boolean)paused.invoke(g),"guide did not pause");check(!cameraEnabled(g),"camera not paused");Field anchor=MonkeyGame.class.getDeclaredField("anchor");anchor.setAccessible(true);anchor.set(g,new Vector3f(10,20,10));g.onAction("swing",false,0);check(anchor.get(g)==null,"vine release ignored while paused");g.onAction("forward",true,0);g.onAction("jump",true,0);g.onAction("use",true,0);g.onAction("two",true,0);stage=1;}
            else if(stage==1 && elapsed>15){Node bee=(Node)field(((List<?>)field(g,"enemies")).get(0),"node");check(player.equals(field(g,"pos")),"player moved while paused");check(enemy.equals(bee.getLocalTranslation()),"enemy moved while paused");check((Float)field(patch,"remaining")==15f,"regrowth advanced while paused");check((Integer)field(g,"health")==health && (Integer)field(g,"bananas")==bananas && (Integer)field(g,"selected")==selected,"gameplay input applied while paused");screen.takeScreenshot();stage=2;}
            else if(stage==2 && elapsed>17){g.onAction("pause",true,0);g.onAction("help",true,0);check((Boolean)paused.invoke(g),"closing guide cancelled manual pause");check(!cameraEnabled(g),"camera resumed early");g.onAction("pause",true,0);check(!(Boolean)paused.invoke(g),"manual pause did not clear");check(cameraEnabled(g),"camera did not resume");check(!(Boolean)field(g,"forward"),"movement key stuck");stage=3;}
            else if(stage==3){check((Float)field(patch,"remaining")<15f,"simulation did not resume");System.out.println("PAUSE_PASS guide, nested manual pause, frozen simulation and safe resume");stage=4;getApplication().stop();}
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
