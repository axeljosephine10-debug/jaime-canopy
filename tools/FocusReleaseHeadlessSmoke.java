import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

/** Checks a mouse-held vine when focus is lost without a mouse release event. */
public class FocusReleaseHeadlessSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void check(boolean value,String reason){if(!value)throw new AssertionError(reason);}
    public static void main(String[] args){FocusReleaseHeadlessSmoke app=new FocusReleaseHeadlessSmoke();AppSettings settings=new AppSettings(true);settings.setAudioRenderer(null);settings.setFrameRate(60);app.setSettings(settings);app.setShowSettings(false);app.start(JmeContext.Type.Headless);}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int stage,frames;float elapsed,ageBefore;Object vine;protected void initialize(Application app){}protected void cleanup(Application app){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{MonkeyGame game=getStateManager().getState(MonkeyGame.class);Object released=field(game,"releasedVines");Node node=(Node)getRootNode().getChild("released-vines");
            if(stage==0 && ++frames>15){getCamera().lookAtDirection(new Vector3f(1,.2f,0).normalizeLocal(),Vector3f.UNIT_Y);game.onAction("swing",true,0);check(field(game,"anchor")!=null,"mouse vine did not attach");Vector3f speed=((Vector3f)field(game,"velocity")).clone();Method focus=MonkeyGame.class.getDeclaredMethod("pauseForFocusLoss");focus.setAccessible(true);focus.invoke(game);check((Boolean)field(game,"manualPause"),"focus loss did not pause");check(field(game,"anchor")==null,"focus loss retained tether");check(node.getQuantity()==1,"released vine missing or duplicated");check(((Vector3f)field(game,"velocity")).distance(speed)<.0001f,"focus loss changed momentum");vine=((List<?>)field(released,"vines")).get(0);ageBefore=(Float)field(vine,"age");stage=1;elapsed=0;
            }else if(stage==1){elapsed+=dt;if(elapsed<1f)return;check(node.getQuantity()==1,"paused vine vanished");check(Math.abs((Float)field(vine,"age")-ageBefore)<.0001f,"vine aged while paused");game.onAction("pause",true,0);check(!(Boolean)field(game,"manualPause"),"pause did not resume");stage=2;elapsed=0;
            }else if(stage==2){elapsed+=dt;if(elapsed<.3f)return;check((Float)field(vine,"age")>ageBefore,"vine did not resume");Method reset=MonkeyGame.class.getDeclaredMethod("reset");reset.setAccessible(true);reset.invoke(game);check(node.getQuantity()==0&&field(game,"anchor")==null,"restart retained vine");System.out.println("FOCUS_RELEASE_PASS mouse focus loss, velocity, frozen pause, resume and reset");stage=3;getApplication().stop();}
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
