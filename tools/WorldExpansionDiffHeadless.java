import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.system.AppSettings;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.system.JmeContext;
import java.lang.reflect.*;
import java.util.*;

/** Compare generator-9 and generator-10 terrain without touching the player's saves. */
public class WorldExpansionDiffHeadless extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){WorldExpansionDiffHeadless a=new WorldExpansionDiffHeadless();AppSettings s=new AppSettings(true);s.setAudioRenderer(null);s.setFrameRate(60);a.setSettings(s);a.setShowSettings(false);a.start(JmeContext.Type.Headless);}
    public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int frames;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        @SuppressWarnings("unchecked") public void update(float dt){try{if(++frames<15)return;MonkeyGame g=getStateManager().getState(MonkeyGame.class);Method reset=MonkeyGame.class.getDeclaredMethod("reset",int.class);reset.setAccessible(true);reset.invoke(g,9);Map<Object,Integer> before=new HashMap<>((Map<Object,Integer>)field(g,"blocks"));List<Vector3f> oldEnemy=new ArrayList<>(),oldPlants=new ArrayList<>();for(Object e:(List<?>)field(g,"enemies"))oldEnemy.add(((Node)field(e,"node")).getLocalTranslation().clone());for(Object p:(List<?>)field(g,"pickups"))oldPlants.add(((Node)field(p,"node")).getLocalTranslation().clone());reset.invoke(g,10);Method enemyCollision=MonkeyGame.class.getDeclaredMethod("hornetCollision",Vector3f.class);enemyCollision.setAccessible(true);Method solid=MonkeyGame.class.getDeclaredMethod("isSolidAt",Vector3f.class);solid.setAccessible(true);int blockedEnemies=0,blockedPlants=0;for(Vector3f at:oldEnemy)if((Boolean)enemyCollision.invoke(g,at)){blockedEnemies++;System.out.println("DIFF_ENEMY_BLOCKED "+at);}for(Vector3f at:oldPlants)if((Boolean)solid.invoke(g,at)){blockedPlants++;System.out.println("DIFF_PLANT_BLOCKED "+at);}System.out.printf("WORLD_EXPANSION_ACTORS enemies=%d blocked=%d plants=%d blocked=%d%n",oldEnemy.size(),blockedEnemies,oldPlants.size(),blockedPlants);Map<Object,Integer> after=(Map<Object,Integer>)field(g,"blocks");Class<?> cell=Class.forName("com.mygame.terrain.Cell");Field fx=cell.getDeclaredField("x"),fy=cell.getDeclaredField("y"),fz=cell.getDeclaredField("z");fx.setAccessible(true);fy.setAccessible(true);fz.setAccessible(true);long removed=0,changed=0,added=0,shared=0,removedInner=0,changedInner=0;int samples=0;for(Map.Entry<Object,Integer> e:before.entrySet()){Integer next=after.get(e.getKey());int x=fx.getInt(e.getKey()),y=fy.getInt(e.getKey()),z=fz.getInt(e.getKey());boolean inner=Math.abs(x)<100&&Math.abs(z)<100;if(next==null){removed++;if(inner)removedInner++;if(samples++<5)System.out.printf("DIFF_REMOVED %d %d %d old=%d%n",x,y,z,e.getValue());}else if(!next.equals(e.getValue())){changed++;if(inner)changedInner++;}else shared++;}for(Object key:after.keySet())if(!before.containsKey(key))added++;System.out.printf("WORLD_EXPANSION_DIFF before=%d after=%d shared=%d removed=%d changed=%d added=%d innerRemoved=%d innerChanged=%d%n",before.size(),after.size(),shared,removed,changed,added,removedInner,changedInner);System.out.println("WORLD_EXPANSION_DIFF_PASS");getApplication().stop();
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
