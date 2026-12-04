import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.system.AppSettings;
import java.lang.reflect.*;
import java.util.List;
public class HornetSpawnSmoke extends Main {
 static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
 public static void main(String[] args){HornetSpawnSmoke a=new HornetSpawnSmoke();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
 public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int frames;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
 public void update(float dt){try{if(++frames<30)return;MonkeyGame g=getStateManager().getState(MonkeyGame.class);List<?> enemies=(List<?>)field(g,"enemies");Method collision=MonkeyGame.class.getDeclaredMethod("hornetCollision",Vector3f.class);collision.setAccessible(true);if(enemies.size()!=24)throw new AssertionError("enemy count "+enemies.size());for(Object e:enemies){Vector3f at=((Node)field(e,"node")).getLocalTranslation();if((Boolean)collision.invoke(g,at))throw new AssertionError("enemy inside voxel: "+at);}System.out.println("HORNET_SPAWN_PASS 24 enemies clear of voxel volumes");getApplication().stop();}catch(Throwable e){e.printStackTrace();System.exit(2);}}
 });}
}
