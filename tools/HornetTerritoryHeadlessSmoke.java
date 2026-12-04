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

/** Runs an actual hornet through patrol, pursuit, leash and return without a window. */
public class HornetTerritoryHeadlessSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void check(boolean value,String reason){if(!value)throw new AssertionError(reason);}
    public static void main(String[] args){if(System.getProperty("jaimecanopy.saveDir")==null)System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-hornet-headless");HornetTerritoryHeadlessSmoke app=new HornetTerritoryHeadlessSmoke();AppSettings s=new AppSettings(true);s.setAudioRenderer(null);s.setFrameRate(60);app.setSettings(s);app.setShowSettings(false);app.start(JmeContext.Type.Headless);}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int frames;protected void initialize(Application app){}protected void cleanup(Application app){}protected void onEnable(){}protected void onDisable(){}
        @SuppressWarnings("unchecked") public void update(float dt){try{if(++frames<10)return;
            MonkeyGame game=getStateManager().getState(MonkeyGame.class);List<Object> enemies=(List<Object>)field(game,"enemies");Object enemy=enemies.get(0);enemies.clear();enemies.add(enemy);((List<?>)field(game,"pickups")).clear();
            Vector3f home=(Vector3f)field(enemy,"home");home.set(100,24,100);Node node=(Node)field(enemy,"node");node.setLocalTranslation(home);Vector3f player=(Vector3f)field(game,"pos");player.set(130,23,100);
            Object territory=field(enemy,"territory");Method mode=territory.getClass().getDeclaredMethod("mode");mode.setAccessible(true);Method actors=MonkeyGame.class.getDeclaredMethod("updateActors",float.class);actors.setAccessible(true);
            for(int i=0;i<60;i++)actors.invoke(game,.05f);check(mode.invoke(territory).toString().equals("PATROL"),"did not patrol");check(node.getLocalTranslation().distance(home)<3,"left patrol area");
            player.set(104,23,100);for(int i=0;i<10;i++)actors.invoke(game,.05f);check(mode.invoke(territory).toString().equals("CHASE"),"did not pursue nearby player");
            player.set(118,23,100);actors.invoke(game,.05f);check(mode.invoke(territory).toString().equals("RETURN"),"did not stop at territory edge");
            player.set(105,23,100);for(int i=0;i<500 && mode.invoke(territory).toString().equals("RETURN");i++)actors.invoke(game,.05f);
            check(mode.invoke(territory).toString().equals("PATROL"),"did not return home");check(node.getLocalTranslation().distance(home)<1.1f,"return ended far from nest");
            System.out.println("HORNET_TERRITORY_HEADLESS_PASS patrol, pursuit, territory edge and return");getApplication().stop();
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
