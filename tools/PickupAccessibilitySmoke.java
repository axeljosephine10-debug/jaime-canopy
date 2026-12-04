import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.system.AppSettings;
import java.lang.reflect.*;
import java.util.*;

/** Audits nearby standing room and verifies a voxel blocks pickup through a wall. */
public class PickupAccessibilitySmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    public static void main(String[] args){PickupAccessibilitySmoke a=new PickupAccessibilitySmoke();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
    public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int f;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        @SuppressWarnings("unchecked") public void update(float dt){if(++f<10)return;try{
            MonkeyGame g=getStateManager().getState(MonkeyGame.class);Method solid=MonkeyGame.class.getDeclaredMethod("isSolidAt",Vector3f.class),collision=MonkeyGame.class.getDeclaredMethod("collision",Vector3f.class);solid.setAccessible(true);collision.setAccessible(true);int count=0;
            for(Object pickup:(List<?>)field(g,"pickups")){Vector3f p=((Node)field(pickup,"node")).getLocalTranslation();check(!(Boolean)solid.invoke(g,p),"pickup embedded: "+p);boolean reachable=false;
                for(float dx=-1.25f;dx<=1.25f;dx+=.5f)for(float dz=-1.25f;dz<=1.25f;dz+=.5f){if(dx*dx+dz*dz>=2.4f)continue;Vector3f feet=p.add(dx,-.99f,dz);if((Boolean)collision.invoke(g,feet)||!(Boolean)collision.invoke(g,feet.add(0,-.04f,0)))continue;Vector3f start=feet.add(0,1,0);boolean clear=true;for(int i=0;i<=40;i++)if((Boolean)solid.invoke(g,start.add(p.subtract(start).mult(i/40f)))){clear=false;break;}if(clear)reachable=true;}
                check(reachable,"no supported clear approach: "+p);count++;}
            check(count==50,"unexpected pickup count: "+count);
            Vector3f pos=(Vector3f)field(g,"pos");pos.set(7.5f,14.02f,.5f);Method add=MonkeyGame.class.getDeclaredMethod("addPickup",Vector3f.class);add.setAccessible(true);add.invoke(g,new Vector3f(8.8f,15.02f,.5f));
            Class<?> cell=Class.forName("com.mygame.terrain.Cell");Constructor<?> constructor=cell.getDeclaredConstructor(int.class,int.class,int.class);constructor.setAccessible(true);Object wall=constructor.newInstance(16,30,0);Map<Object,Integer> blocks=(Map<Object,Integer>)field(g,"blocks");Integer old=blocks.put(wall,1);check(old==null,"test space unexpectedly occupied");Method actors=MonkeyGame.class.getDeclaredMethod("updateActors",float.class);actors.setAccessible(true);int before=(Integer)field(g,"bananas");actors.invoke(g,.01f);check((Integer)field(g,"bananas")==before,"collected through wall");blocks.remove(wall);actors.invoke(g,.01f);check((Integer)field(g,"bananas")==before+3,"clear pickup failed");
            System.out.println("PICKUP_ACCESS_PASS 50 supported clear approaches; wall blocks collection");getApplication().stop();
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
