import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import java.lang.management.ManagementFactory;
import java.lang.reflect.*;
import java.util.*;

/** Profiles the actual search with edited support using an isolated headless world. */
public class RespawnProfile extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){RespawnProfile app=new RespawnProfile();AppSettings settings=new AppSettings(true);settings.setAudioRenderer(null);app.setSettings(settings);app.setShowSettings(false);app.start(JmeContext.Type.Headless);}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int frames;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        @SuppressWarnings("unchecked") public void update(float dt){try{if(++frames<20)return;MonkeyGame g=getStateManager().getState(MonkeyGame.class);Map<Object,Integer> blocks=(Map<Object,Integer>)field(g,"blocks");Class<?> cell=Class.forName("com.mygame.terrain.Cell");Constructor<?> ctor=cell.getDeclaredConstructor(int.class,int.class,int.class);ctor.setAccessible(true);Method find=MonkeyGame.class.getDeclaredMethod("safeRespawn"),safe=MonkeyGame.class.getDeclaredMethod("safeLanding",Vector3f.class);find.setAccessible(true);safe.setAccessible(true);
            for(int radius:new int[]{1,3,7}){for(int x=15-radius;x<=15+radius;x++)for(int z=-radius;z<=radius;z++)for(int y=26;y<=27;y++)blocks.remove(ctor.newInstance(x,y,z));
                Vector3f spawn=(Vector3f)field(g,"spawn");if((Boolean)safe.invoke(g,spawn))throw new AssertionError("spawn still supported");
                Vector3f expected=null;for(int i=0;i<5;i++)expected=(Vector3f)find.invoke(g);
                com.sun.management.ThreadMXBean bean=(com.sun.management.ThreadMXBean)ManagementFactory.getThreadMXBean();long thread=Thread.currentThread().getId();long allocation=bean.getThreadAllocatedBytes(thread),start=System.nanoTime();for(int i=0;i<15;i++){Vector3f actual=(Vector3f)find.invoke(g);if(!actual.equals(expected)||(Boolean)safe.invoke(g,actual)==false)throw new AssertionError("unstable or unsafe recovery");}long elapsed=System.nanoTime()-start;allocation=bean.getThreadAllocatedBytes(thread)-allocation;
                System.out.printf(Locale.ROOT,"RESPAWN_PROFILE radius=%d position=%.2f,%.2f,%.2f mean_ms=%.3f bytes_per_call=%d blocks=%d%n",radius,expected.x,expected.y,expected.z,elapsed/15e6,allocation/15,blocks.size());
            }System.out.println("RESPAWN_PROFILE_PASS");getApplication().stop();
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
