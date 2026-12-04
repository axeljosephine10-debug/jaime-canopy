import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
public class SaveReloadSmoke extends Main {
 static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
 public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-save-test");SaveReloadSmoke a=new SaveReloadSmoke();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
 public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int stage,frames;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
 public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);if(stage==0 && ++frames>=20){g.onAction("load",true,0);g.onAction("load",false,0);g.onAction("load",true,0);g.onAction("load",false,0);stage=1;}else if(stage==1 && !(Boolean)field(g,"saveBusy")){if(!"Game loaded".equals(field(g,"message"))||!((Map<?,?>)field(g,"edits")).containsValue(5)||((Integer)field(g,"bananas"))!=17||((Integer)field(((List<?>)field(g,"enemies")).get(0),"hp"))!=2)throw new AssertionError("save not restored: "+field(g,"message"));System.out.println("SAVE_RELOAD_PASS: separate process restored slab, inventory, enemy health");stage=2;getApplication().stop();}}catch(Throwable e){e.printStackTrace();System.exit(2);}}
 });}
}
