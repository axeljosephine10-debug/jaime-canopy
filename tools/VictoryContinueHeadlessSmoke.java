import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.input.*;
import com.jme3.input.event.JoyButtonEvent;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import com.simsilica.lemur.Button;
import java.lang.reflect.*;
import java.util.*;

/** Tests victory continuation, editable world, save/load, death and restart with isolated saves. */
public class VictoryContinueHeadlessSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void set(Object o,String n,Object v)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.set(o,v);}
    static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    public static void main(String[] args){VictoryContinueHeadlessSmoke a=new VictoryContinueHeadlessSmoke();AppSettings s=new AppSettings(true);s.setAudioRenderer(null);s.setFrameRate(60);a.setSettings(s);a.setShowSettings(false);a.start(JmeContext.Type.Headless);}
    public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int stage,frames;Object target;boolean padMode=Boolean.getBoolean("victory.gamepad"),keyMode=Boolean.getBoolean("victory.keyboard");RawInputListener pad;Joystick joy;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        void press(String id){JoystickButton b=new DefaultJoystickButton(getInputManager(),joy,0,id,id);pad.onJoyButtonEvent(new JoyButtonEvent(b,true));pad.onJoyButtonEvent(new JoyButtonEvent(b,false));}
        @SuppressWarnings("unchecked") public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);if(++frames<20)return;Object hud=field(g,"hud");Node root=(Node)field(hud,"root");Map<Object,Integer> blocks=(Map<Object,Integer>)field(g,"blocks");
            if(stage==0){set(g,"bananas",3);set(g,"health",75);((List<?>)field(g,"enemies")).clear();g.update(.016f);check((Boolean)field(g,"ended"),"victory did not end round");check(!(Boolean)field(g,"victoryContinued"),"victory continued without consent");
                if(padMode){joy=(Joystick)Proxy.newProxyInstance(Joystick.class.getClassLoader(),new Class<?>[]{Joystick.class},(p,m,a)->{if(m.getName().equals("getJoyId"))return 7;if(m.getReturnType()==boolean.class)return false;if(m.getReturnType()==int.class)return 0;if(m.getReturnType()==float.class)return 0f;return null;});pad=(RawInputListener)field(g,"gamepad");if(Boolean.getBoolean("victory.restart")){press(JoystickButton.BUTTON_XBOX_X);check(!(Boolean)field(g,"ended")&&!(Boolean)field(g,"victoryContinued")&&((List<?>)field(g,"enemies")).size()==24,"victory restart failed");System.out.println("VICTORY_GAMEPAD_RESTART_PASS");stage=5;getApplication().stop();return;}press(JoystickButton.BUTTON_XBOX_A);}else if(keyMode){Method key=InputManager.class.getDeclaredMethod("onKeyEventQueued",com.jme3.input.event.KeyInputEvent.class);key.setAccessible(true);key.invoke(getInputManager(),new com.jme3.input.event.KeyInputEvent(KeyInput.KEY_RETURN,' ',true,false));key.invoke(getInputManager(),new com.jme3.input.event.KeyInputEvent(KeyInput.KEY_RETURN,' ',false,false));}else{g.update(.016f);Node panel=(Node)root.getChild("round-result");final Button[] resume={null};panel.depthFirstTraversal(s->{if(s instanceof Button && "result-resultContinue".equals(s.getName()))resume[0]=(Button)s;});check(resume[0]!=null && resume[0].isEnabled(),"continue button unavailable");resume[0].click();}
                check(!(Boolean)field(g,"ended")&&(Boolean)field(g,"victoryContinued"),"did not continue victory");check((Integer)field(g,"bananas")==3 && (Integer)field(g,"health")==75,"continuation changed progress");check(!getInputManager().isCursorVisible(),"continuation did not capture cursor");
                Vector3f p=(Vector3f)field(g,"pos");p.set(22.5f,14.01f,6.5f);getCamera().setLocation(p.add(0,1.65f,0));getCamera().lookAtDirection(new Vector3f(0,0,-1),Vector3f.UNIT_Y);Method hit=MonkeyGame.class.getDeclaredMethod("hit",float.class);hit.setAccessible(true);target=hit.invoke(g,6f);check(target!=null&&Integer.valueOf(2).equals(blocks.get(target)),"fixture missing");g.onAction("five",true,0);g.onAction("use",true,0);for(int i=0;i<20;i++)g.update(.05f);g.onAction("use",false,0);check(!blocks.containsKey(target) && (Integer)field(g,"paleLogs")==1,"could not mine after victory");check(!(Boolean)field(g,"ended"),"victory returned while exploring");g.onAction("save",true,0);stage=1;
            }else if(stage==1&&!(Boolean)field(g,"saveBusy")){check("Game saved".equals(field(g,"message")),"save failed "+field(g,"message"));set(g,"bananas",1);g.onAction("load",true,0);g.onAction("load",false,0);g.onAction("load",true,0);g.onAction("load",false,0);stage=2;
            }else if(stage==2&&!(Boolean)field(g,"saveBusy")){blocks=(Map<Object,Integer>)field(g,"blocks");check((Boolean)field(g,"victoryContinued")&&!(Boolean)field(g,"ended"),"continued victory did not load");check((Integer)field(g,"bananas")==3 && (Integer)field(g,"paleLogs")==1 && !blocks.containsKey(target),"progress not restored");for(int i=0;i<10;i++)g.update(.05f);check(!(Boolean)field(g,"ended"),"loaded game returned to victory");Method save=MonkeyGame.class.getDeclaredMethod("saveGame",boolean.class);save.setAccessible(true);save.invoke(g,true);stage=3;
            }else if(stage==3&&!(Boolean)field(g,"saveBusy")){check("Autosaved".equals(field(g,"message")),"autosave failed");set(g,"bananas",0);g.onAction("recover",true,0);g.onAction("recover",false,0);g.onAction("recover",true,0);g.onAction("recover",false,0);stage=4;
            }else if(stage==4&&!(Boolean)field(g,"saveBusy")){check((Boolean)field(g,"victoryContinued")&&(Integer)field(g,"bananas")==3,"autosave recovery lost progress");set(g,"health",0);g.update(.016f);check((Boolean)field(g,"ended"),"death after victory did not end round");g.onAction("resultContinue",true,0);check((Boolean)field(g,"ended"),"defeat allowed continuation");if(padMode)press(JoystickButton.BUTTON_XBOX_A);else g.onAction("resultAccept",true,0);check(!(Boolean)field(g,"ended")&&!(Boolean)field(g,"victoryContinued")&&((List<?>)field(g,"enemies")).size()==24,"defeat restart failed");System.out.println("VICTORY_CONTINUE_PASS input="+(padMode?"controller":keyMode?"keyboard":"button")+" preserve, mine, manual/autosave load, death and restart");stage=5;getApplication().stop();}
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
