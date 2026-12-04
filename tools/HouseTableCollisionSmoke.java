import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import java.lang.reflect.*;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
/** Exercises the actual swept movement path against a supported table. */
public class HouseTableCollisionSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-table-collision");HouseTableCollisionSmoke a=new HouseTableCollisionSmoke();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
    public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){long started;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
    @SuppressWarnings("unchecked") public void update(float dt){try{if(started==0)started=System.nanoTime();MonkeyGame game=getStateManager().getState(MonkeyGame.class);Object decor=field(game,"villageDecor");List<Spatial> tables=(List<Spatial>)field(decor,"tables");if(tables.size()!=4){if(System.nanoTime()-started>20_000_000_000L)throw new AssertionError("table did not load");return;}
        Field pause=MonkeyGame.class.getDeclaredField("manualPause");pause.setAccessible(true);pause.setBoolean(game,true);
        Method sync=decor.getClass().getDeclaredMethod("updateTableColliders",Vector3f.class,float.class);sync.setAccessible(true);
        Method reset=decor.getClass().getDeclaredMethod("resetTableColliders");reset.setAccessible(true);
        Method collision=MonkeyGame.class.getDeclaredMethod("collision",Vector3f.class);collision.setAccessible(true);
        Method move=MonkeyGame.class.getDeclaredMethod("moveAxis",int.class,float.class);move.setAccessible(true);
        Vector3f pos=(Vector3f)field(game,"pos");Vector3f table=tables.get(0).getLocalTranslation();
        pos.set(table.x-1.5f,14,table.z);sync.invoke(decor,pos,1.65f);move.invoke(game,0,2f);
        check(pos.x<table.x-.83f,"player crossed table: "+pos);
        pos.set(table.x,15f,table.z);move.invoke(game,1,-1f);
        check(pos.y>=14.8f && pos.y<15f,"player did not land on table: "+pos);
        pos.set(table.x,14f,table.z);reset.invoke(decor);sync.invoke(decor,pos,1.65f);
        check(!(Boolean)collision.invoke(game,pos),"new collider trapped overlapping player");
        move.invoke(game,0,-1.5f);sync.invoke(decor,pos,1.65f);
        check((Boolean)collision.invoke(game,new Vector3f(table.x,14f,table.z)),"collider failed to re-arm");
        Class<?> cell=Class.forName("com.mygame.terrain.Cell");Method at=cell.getDeclaredMethod("at",Vector3f.class);at.setAccessible(true);
        Map<Object,Integer> blocks=(Map<Object,Integer>)field(game,"blocks");Object foot=at.invoke(null,table.add(-.48f,-.02f,-.28f));Integer old=blocks.remove(foot);
        Method supported=MonkeyGame.class.getDeclaredMethod("decorSupported",Vector3f.class);supported.setAccessible(true);Predicate<Vector3f> check=v->{try{return (Boolean)supported.invoke(game,v);}catch(Exception e){throw new RuntimeException(e);}};
        Method refresh=decor.getClass().getDeclaredMethod("refresh",Predicate.class);refresh.setAccessible(true);refresh.invoke(decor,check);
        check(!(Boolean)collision.invoke(game,new Vector3f(table.x,14f,table.z)),"hidden table retained collision");blocks.put(foot,old);
        System.out.println("HOUSE_COLLISION_PASS: movement blocked, landing, overlap escape, support removal");getApplication().stop();
    }catch(Throwable e){e.printStackTrace();System.exit(2);}}});}
}
