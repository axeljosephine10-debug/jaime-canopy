import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.input.JoystickAxis;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;

/** Exercises real frame updates and trigger edges, without accelerating the mining clock. */
public class TimedMiningHeadlessSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    public static void main(String[] args){TimedMiningHeadlessSmoke app=new TimedMiningHeadlessSmoke();AppSettings s=new AppSettings(true);s.setAudioRenderer(null);s.setFrameRate(60);app.setSettings(s);app.setShowSettings(false);app.start(JmeContext.Type.Headless);}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){
        int stage,frames;float elapsed;Object target,pad;Method axis;boolean halfway;
        protected void initialize(Application a){} protected void cleanup(Application a){} protected void onEnable(){} protected void onDisable(){}
        public void update(float dt){try{
            MonkeyGame game=getStateManager().getState(MonkeyGame.class);Map<?,?> blocks=(Map<?,?>)field(game,"blocks");
            if(stage==0 && ++frames>20){
                ((Vector3f)field(game,"pos")).set(22.5f,14.01f,6.5f);getCamera().setLocation(new Vector3f(22.5f,15.66f,6.5f));getCamera().lookAtDirection(new Vector3f(0,0,-1),Vector3f.UNIT_Y);
                Method hit=MonkeyGame.class.getDeclaredMethod("hit",float.class);hit.setAccessible(true);target=hit.invoke(game,6f);check(target!=null&&Integer.valueOf(2).equals(blocks.get(target)),"expected pale trunk");
                game.onAction("five",true,0);game.onAction("use",true,0);elapsed=0;stage=1;
            }else if(stage==1){
                elapsed+=Math.min(.05f,dt);if(elapsed<.3f)return;
                check(blocks.containsKey(target),"short mouse hold broke block");Node selection=(Node)field(field(game,"voxelSelection"),"root");check(selection.getChild("cracks-voxel").getLocalCullHint()!=Spatial.CullHint.Always,"no cracks while holding");
                game.onAction("use",false,0);check(selection.getChild("cracks-voxel").getLocalCullHint()==Spatial.CullHint.Always,"cracks remained after release");
                pad=field(game,"gamepad");axis=pad.getClass().getDeclaredMethod("axis",String.class,float.class);axis.setAccessible(true);axis.invoke(pad,JoystickAxis.AXIS_XBOX_RIGHT_TRIGGER,.8f);elapsed=0;stage=2;
            }else if(stage==2){
                elapsed+=Math.min(.05f,dt);if(elapsed>.45f&&!halfway){check(blocks.containsKey(target),"new trigger hold kept old mining progress");halfway=true;}
                if(!blocks.containsKey(target)){
                    check(halfway,"block broke too soon");check((Integer)field(game,"paleLogs")==1,"wrong collected inventory");axis.invoke(pad,JoystickAxis.AXIS_XBOX_RIGHT_TRIGGER,0f);game.onAction("swing",true,0);check(field(game,"anchor")==null,"block selection attached a vine");check(Integer.valueOf(2).equals(blocks.get(target)),"right mouse did not replace mined block");game.onAction("swing",false,0);check((Integer)field(game,"paleLogs")==0,"placement did not consume material");
                    game.onAction("use",true,0);elapsed=0;stage=3;
                }else if(elapsed>2f)throw new AssertionError("held trigger failed to mine block");
            }else if(stage==3){
                elapsed+=Math.min(.05f,dt);
                if(!blocks.containsKey(target)){game.onAction("use",false,0);check((Integer)field(game,"paleLogs")==1,"second mining did not collect");axis.invoke(pad,JoystickAxis.AXIS_XBOX_LEFT_TRIGGER,.8f);check(field(game,"anchor")==null,"block LT attached a vine");check(Integer.valueOf(2).equals(blocks.get(target)),"LT did not place block");check((Integer)field(game,"paleLogs")==0,"LT placement did not consume inventory");axis.invoke(pad,JoystickAxis.AXIS_XBOX_LEFT_TRIGGER,0f);System.out.println("TIMED_MINING_PASS mouse and controller mine and place, collect and no vine for blocks");stage=4;getApplication().stop();}
                else if(elapsed>2f)throw new AssertionError("second hold failed to mine block");
            }
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
