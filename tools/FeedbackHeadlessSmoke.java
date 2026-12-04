import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import java.lang.reflect.Field;

/** Exercises game actions without a window or the player's save directory. */
public class FeedbackHeadlessSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void set(Object o,String n,Object value)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.set(o,value);}
    static void check(boolean value,String reason){if(!value)throw new AssertionError(reason);}
    public static void main(String[] args){
        System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-feedback-headless");
        FeedbackHeadlessSmoke app=new FeedbackHeadlessSmoke();AppSettings settings=new AppSettings(true);
        settings.setResolution(960,540);settings.setAudioRenderer(null);settings.setFrameRate(60);
        app.setSettings(settings);app.setShowSettings(false);app.start(JmeContext.Type.Headless);
    }
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){
        int stage,frames; float elapsed; protected void initialize(Application app){} protected void cleanup(Application app){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{
            MonkeyGame game=getStateManager().getState(MonkeyGame.class);
            if(stage==0 && ++frames>10){
                check(getInputManager().hasMapping("slotNext") && getInputManager().hasMapping("slotPrevious"),"wheel mappings missing");
                java.lang.reflect.Method wheel=com.jme3.input.InputManager.class.getDeclaredMethod("onMouseMotionEventQueued",com.jme3.input.event.MouseMotionEvent.class);wheel.setAccessible(true);
                wheel.invoke(getInputManager(),new com.jme3.input.event.MouseMotionEvent(0,0,0,0,0,120));check((Integer)field(game,"selected")==8,"wheel reverse wrap failed");
                wheel.invoke(getInputManager(),new com.jme3.input.event.MouseMotionEvent(0,0,0,0,0,-120));check((Integer)field(game,"selected")==1,"wheel forward wrap failed");
                game.onAction("five",true,0);check((Integer)field(game,"selected")==5,"pale wood selection failed");
                game.onAction("pause",true,0);wheel.invoke(getInputManager(),new com.jme3.input.event.MouseMotionEvent(0,0,0,0,0,-120));check((Integer)field(game,"selected")==5,"wheel changed slot while paused");game.onAction("pause",true,0);
                Vector3f p=(Vector3f)field(game,"pos");p.set(100,20,100);((Vector3f)field(game,"velocity")).set(0,-12,0);
                set(game,"anchor",new Vector3f(100,30,100));set(game,"ropeLength",8.705f);set(game,"ropeMinimum",1.5f);set(game,"grounded",false);
                elapsed=0;stage=1;
            }else if(stage==1){
                elapsed+=dt;
                if(elapsed>2.5f){Vector3f p=(Vector3f)field(game,"pos");check(p.y>25,"vertical reel did not climb: "+p);game.onAction("swing",false,0);check(field(game,"anchor")==null,"release failed");
                    System.out.println("FEEDBACK_HEADLESS_PASS slots, pause, upward reel and release position="+p);stage=2;getApplication().stop();}
            }
        }catch(Throwable error){error.printStackTrace();System.exit(2);}}
    });}
}
