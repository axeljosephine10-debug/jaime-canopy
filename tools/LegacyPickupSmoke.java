import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.util.List;

/** Run with a version-2 fixture at the isolated save path. */
public class LegacyPickupSmoke extends Main {
    static Object field(Object o,String name)throws Exception { Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o); }
    public static void main(String[] args) { System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-legacy-pickup"); LegacyPickupSmoke a=new LegacyPickupSmoke();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start(); }
    public void simpleInitApp() { super.simpleInitApp();getStateManager().attach(new BaseAppState(){int stage,frames;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);if(stage==0 && ++frames>=20){g.onAction("load",true,0);stage=1;}else if(stage==1 && !(Boolean)field(g,"saveBusy")){List<?> patches=(List<?>)field(g,"pickups");if(patches.size()!=50)throw new AssertionError("legacy patches missing: "+patches.size());for(Object p:patches)if((Float)field(p,"remaining")<=0)throw new AssertionError("missing patch did not start dormant");if((Integer)field(g,"worldVersion")!=1)throw new AssertionError("wrong world version");System.out.println("LEGACY_PICKUP_PASS 50 original patches scheduled with legacy generator");stage=2;getApplication().stop();}}catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
