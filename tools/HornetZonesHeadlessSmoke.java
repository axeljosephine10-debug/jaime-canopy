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
import java.util.ArrayList;
import java.util.List;

/** Audits generated hornet groups against the actual collision world. */
public class HornetZonesHeadlessSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void check(boolean value,String reason){if(!value)throw new AssertionError(reason);}
    public static void main(String[] args){if(System.getProperty("jaimecanopy.saveDir")==null)System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-zone-headless");HornetZonesHeadlessSmoke app=new HornetZonesHeadlessSmoke();AppSettings s=new AppSettings(true);s.setAudioRenderer(null);s.setFrameRate(60);app.setSettings(s);app.setShowSettings(false);app.start(JmeContext.Type.Headless);}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int frames;protected void initialize(Application app){}protected void cleanup(Application app){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{if(++frames<5)return;MonkeyGame game=getStateManager().getState(MonkeyGame.class);List<?> enemies=(List<?>)field(game,"enemies");check(enemies.size()==24,"expected 24 hornets: "+enemies.size());
            int[][] nests={{-25,-24},{25,-25},{-26,24},{26,25},{48,0},{-24,-49}};int[] counts=new int[nests.length];List<Vector3f> positions=new ArrayList<>();Method collision=MonkeyGame.class.getDeclaredMethod("hornetCollision",Vector3f.class);collision.setAccessible(true);
            for(Object enemy:enemies){Vector3f p=((Vector3f)field(enemy,"home")).clone();check(!(Boolean)collision.invoke(game,p),"blocked hornet "+p);int closest=-1;float best=Float.POSITIVE_INFINITY;for(int i=0;i<nests.length;i++){float dx=p.x-nests[i][0],dz=p.z-nests[i][1],d=dx*dx+dz*dz;if(d<best){best=d;closest=i;}}check(best<100,"hornet too far from nest: "+p);counts[closest]++;for(Vector3f previous:positions)check(previous.distance(p)>.76f,"overlapping hornets");positions.add(p);}
            for(int count:counts)check(count==4,"uneven group count "+java.util.Arrays.toString(counts));System.out.println("HORNET_ZONES_HEADLESS_PASS six groups of four, clear and separated");getApplication().stop();
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
