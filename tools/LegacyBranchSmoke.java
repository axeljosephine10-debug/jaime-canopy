import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.util.Map;
public class LegacyBranchSmoke extends Main {
 static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
 public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-legacy-branch");LegacyBranchSmoke a=new LegacyBranchSmoke();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
 public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int stage,frames,newCount;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
 public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);if(stage==0 && ++frames>=15){if((Integer)field(g,"worldVersion")!=2)throw new AssertionError("new world version");newCount=((Map<?,?>)field(g,"blocks")).size();g.onAction("load",true,0);stage=1;}else if(stage==1 && !(Boolean)field(g,"saveBusy")){int oldCount=((Map<?,?>)field(g,"blocks")).size();if((Integer)field(g,"worldVersion")!=1||!(Boolean)field(g,"rampSelected")||oldCount==newCount)throw new AssertionError("legacy world not restored: "+field(g,"message"));System.out.println("LEGACY_WORLD_PASS new="+newCount+" legacy="+oldCount+" ramp="+field(g,"rampSelected"));getApplication().stop();stage=2;}}catch(Throwable e){e.printStackTrace();System.exit(2);}}
 });}
}
