import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.input.InputManager;
import com.jme3.input.JoystickButton;
import com.jme3.input.KeyInput;
import com.jme3.input.event.KeyInputEvent;
import com.jme3.scene.Node;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import com.simsilica.lemur.Button;
import java.lang.reflect.*;

public class TitleGraphicsHeadlessSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    public static void main(String[] args){TitleGraphicsHeadlessSmoke app=new TitleGraphicsHeadlessSmoke();AppSettings s=new AppSettings(true);s.setAudioRenderer(null);app.setSettings(s);app.setShowSettings(false);app.start(JmeContext.Type.Headless);}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int frames;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        void key(int code)throws Exception{Method m=InputManager.class.getDeclaredMethod("onKeyEventQueued",KeyInputEvent.class);m.setAccessible(true);m.invoke(getInputManager(),new KeyInputEvent(code,' ',true,false));m.invoke(getInputManager(),new KeyInputEvent(code,' ',false,false));}
        void button(Object pad,String id)throws Exception{Method m=pad.getClass().getDeclaredMethod("button",String.class,boolean.class);m.setAccessible(true);m.invoke(pad,id,true);m.invoke(pad,id,false);}
        public void update(float dt){try{if(++frames<20)return;MonkeyGame g=getStateManager().getState(MonkeyGame.class);Object hud=field(g,"hud"),pad=field(g,"gamepad");Node root=(Node)field(hud,"root");check((Boolean)field(g,"opening"),"not at title");
            Node title=(Node)root.getChild("start-menu");final Button[] found={null};title.depthFirstTraversal(s->{if(s instanceof Button && "start-graphicsOpen".equals(s.getName()))found[0]=(Button)s;});check(found[0]!=null,"title graphics button absent");found[0].click();check((Boolean)field(hud,"graphicsVisible")&&root.getChild("graphics-menu")!=null&&root.getChild("start-menu")==null,"title click did not open graphics menu");
            g.onAction("graphicsBloom",true,0);check(!(Boolean)field(field(field(g,"graphicsState"),"graphicsSettings"),"bloom"),"title option did not change");key(KeyInput.KEY_ESCAPE);check(!(Boolean)field(hud,"graphicsVisible")&&root.getChild("start-menu")!=null,"Escape did not return to title");
            key(KeyInput.KEY_DOWN);key(KeyInput.KEY_DOWN);key(KeyInput.KEY_RETURN);check((Boolean)field(hud,"graphicsVisible"),"keyboard did not open title graphics");button(pad,JoystickButton.BUTTON_XBOX_BACK);check(!(Boolean)field(hud,"graphicsVisible"),"controller Back did not return to title");
            button(pad,JoystickButton.BUTTON_XBOX_A);check((Boolean)field(hud,"graphicsVisible"),"controller A did not open title graphics");button(pad,JoystickButton.BUTTON_XBOX_A);check((Boolean)field(hud,"graphicsVisible"),"controller A did not operate settings");button(pad,JoystickButton.BUTTON_XBOX_BACK);check(!(Boolean)field(hud,"graphicsVisible")&&(Boolean)field(g,"opening"),"title did not remain open");
            System.out.println("TITLE_GRAPHICS_PASS mouse, keyboard, controller, changes and back");getApplication().stop();
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
