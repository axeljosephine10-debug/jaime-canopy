import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.input.InputManager;
import com.jme3.input.JoystickButton;
import com.jme3.input.KeyInput;
import com.jme3.input.event.KeyInputEvent;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Exercises actual keyboard mapping and the controller's Back button. */
public class EscapeMenuHeadlessSmoke extends Main {
    static Object field(Object o, String name) throws Exception { Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o); }
    static boolean bool(Object o,String name)throws Exception{return (Boolean)field(o,name);}
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    public static void main(String[] args){EscapeMenuHeadlessSmoke app=new EscapeMenuHeadlessSmoke();AppSettings s=new AppSettings(true);s.setAudioRenderer(null);app.setSettings(s);app.setShowSettings(false);app.start(JmeContext.Type.Headless);}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int frames;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        void key(int code)throws Exception{Method m=InputManager.class.getDeclaredMethod("onKeyEventQueued",KeyInputEvent.class);m.setAccessible(true);m.invoke(getInputManager(),new KeyInputEvent(code,' ',true,false));m.invoke(getInputManager(),new KeyInputEvent(code,' ',false,false));}
        void back(Object pad)throws Exception{Method m=pad.getClass().getDeclaredMethod("button",String.class,boolean.class);m.setAccessible(true);m.invoke(pad,JoystickButton.BUTTON_XBOX_BACK,true);m.invoke(pad,JoystickButton.BUTTON_XBOX_BACK,false);}
        public void update(float dt){try{if(++frames<20)return;MonkeyGame g=getStateManager().getState(MonkeyGame.class);Object hud=field(g,"hud"),pad=field(g,"gamepad");
            check(!getInputManager().hasMapping("SIMPLEAPP_Exit"),"engine quit mapping still active");
            key(KeyInput.KEY_ESCAPE);check(bool(g,"manualPause"),"Escape did not pause");
            g.onAction("graphicsOpen",true,0);check(bool(hud,"graphicsVisible"),"settings did not open");key(KeyInput.KEY_ESCAPE);check(!bool(hud,"graphicsVisible")&&bool(g,"manualPause"),"Escape did not return to pause menu");
            key(KeyInput.KEY_ESCAPE);check(!bool(g,"manualPause"),"Escape did not resume");
            key(KeyInput.KEY_F1);check(bool(hud,"helpVisible"),"guide did not open");key(KeyInput.KEY_ESCAPE);check(!bool(hud,"helpVisible")&&!bool(g,"manualPause"),"Escape did not close guide");
            back(pad);check(bool(g,"manualPause"),"controller Back did not pause");g.onAction("graphicsOpen",true,0);back(pad);check(!bool(hud,"graphicsVisible")&&bool(g,"manualPause"),"controller Back did not leave settings");back(pad);check(!bool(g,"manualPause"),"controller Back did not resume");
            g.onAction("help",true,0);back(pad);check(!bool(hud,"helpVisible"),"controller Back did not close guide");
            System.out.println("ESCAPE_MENU_PASS keyboard and controller pause, settings, guide and resume");getApplication().stop();
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
