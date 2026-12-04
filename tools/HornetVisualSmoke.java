import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.anim.AnimComposer;
import com.jme3.anim.SkinningControl;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.app.state.ScreenshotAppState;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.util.List;

/** Tests model load, independent rigs, flight animation and pausing. */
public class HornetVisualSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void setInt(Object o,String n,int v)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.setInt(o,v);}
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    public static void main(String[] args){HornetVisualSmoke a=new HornetVisualSmoke();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
    public void simpleInitApp(){super.simpleInitApp();ScreenshotAppState screen=new ScreenshotAppState("/tmp/","hornet-animated");screen.setIsNumbered(false);getStateManager().attach(screen);getStateManager().attach(new BaseAppState(){long started,pauseAt;int stage;double oldTime;Node enemy;AnimComposer animation;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);setInt(g,"health",100);((Vector3f)field(g,"pos")).set(7.5f,14.01f,.5f);((Vector3f)field(g,"velocity")).set(0,0,0);getCamera().lookAtDirection(Vector3f.UNIT_X,Vector3f.UNIT_Y);if(started==0)started=System.nanoTime();double elapsed=(System.nanoTime()-started)*1e-9;List<?> enemies=(List<?>)field(g,"enemies");enemy=(Node)field(enemies.get(0),"node");enemy.setLocalTranslation(11f,15.66f,.5f);for(int i=1;i<enemies.size();i++)((Node)field(enemies.get(i),"node")).setCullHint(Spatial.CullHint.Always);
            if(stage==0 && enemy.getChild("hornet-visual")!=null){Spatial first=enemy.getChild("hornet-visual"),second=((Node)field(enemies.get(1),"node")).getChild("hornet-visual");check(second!=null,"second hornet missing");animation=first.getControl(AnimComposer.class);AnimComposer other=second.getControl(AnimComposer.class);check(animation!=null && other!=null && animation!=other,"animation controllers shared");check(first.getControl(SkinningControl.class).getArmature()!=second.getControl(SkinningControl.class).getArmature(),"skeleton shared");check(animation.getCurrentAction()!=null && animation.isEnabled(),"flight not active");oldTime=animation.getTime();stage=1;}
            else if(stage==1 && elapsed>15){check(animation.getTime()!=oldTime,"flight animation did not advance");System.out.println("HORNET_BOUNDS node="+enemy.getLocalTranslation()+" bounds="+enemy.getWorldBound()+" camera="+getCamera().getLocation());screen.takeScreenshot();g.onAction("pause",true,0);check(!animation.isEnabled(),"animation not disabled on pause");oldTime=animation.getTime();pauseAt=System.nanoTime();stage=2;}
            else if(stage==2 && (System.nanoTime()-pauseAt)*1e-9>2){check(animation.getTime()==oldTime,"animation advanced while paused");g.onAction("pause",true,0);check(animation.isEnabled(),"animation not resumed");System.out.println("HORNET_VISUAL_PASS independent rigs, flight animation, pause and resume");stage=3;getApplication().stop();}
            if(elapsed>25 && stage<2)throw new AssertionError("hornet did not load");
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
