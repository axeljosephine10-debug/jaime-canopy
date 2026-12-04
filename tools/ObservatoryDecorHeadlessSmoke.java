import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.light.PointLight;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import java.lang.reflect.*;
import java.util.*;
import java.util.function.Predicate;

/** Exercises actual loaded observatory props, voxel supports and existing-world safety. */
public class ObservatoryDecorHeadlessSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    static boolean visible(Spatial s){return s.getLocalCullHint()!=Spatial.CullHint.Always;}
    static long visibleNewRopes(Object ropes)throws Exception{long count=0;for(Object span:(List<?>)field(ropes,"spans"))if((Boolean)field(span,"observatoryOnly")&&visible((Spatial)field(span,"geometry")))count++;return count;}
    public static void main(String[] args){ObservatoryDecorHeadlessSmoke a=new ObservatoryDecorHeadlessSmoke();AppSettings s=new AppSettings(true);s.setAudioRenderer(null);s.setFrameRate(60);a.setSettings(s);a.setShowSettings(false);a.start(JmeContext.Type.Headless);}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){long started;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        @SuppressWarnings("unchecked") public void update(float dt){try{
            if(started==0)started=System.nanoTime();MonkeyGame g=getStateManager().getState(MonkeyGame.class);Object lighting=field(g,"lanternLighting"),decor=field(g,"villageDecor"),ropes=field(g,"villageRopes");List<PointLight> lights=(List<PointLight>)field(lighting,"lights");Node fixtures=(Node)field(lighting,"lanterns"),root=(Node)field(decor,"root");Spatial table=root.getChild("observatory-table"),crate=root.getChild("observatory-crate");
            if(lights.size()<9||table==null||crate==null){if(System.nanoTime()-started>40_000_000_000L)throw new AssertionError("assets did not load");return;}
            Spatial lamp=fixtures.getChild(8);PointLight light=lights.get(8);check(visible(table)&&visible(crate)&&visible(lamp)&&light.isEnabled(),"generated furnishings missing");check(visibleNewRopes(ropes)==8,"expected eight supported rope spans");
            Class<?> cell=Class.forName("com.mygame.terrain.Cell");Constructor<?> ctor=cell.getDeclaredConstructor(int.class,int.class,int.class);ctor.setAccessible(true);Method at=cell.getDeclaredMethod("at",Vector3f.class);at.setAccessible(true);Method supported=MonkeyGame.class.getDeclaredMethod("decorSupported",Vector3f.class);supported.setAccessible(true);Predicate<Vector3f> query=p->{try{return (Boolean)supported.invoke(g,p);}catch(Exception e){throw new RuntimeException(e);}};Method dr=decor.getClass().getDeclaredMethod("refresh",Predicate.class),lr=lighting.getClass().getDeclaredMethod("refresh",Predicate.class),rr=ropes.getClass().getDeclaredMethod("refresh",Predicate.class);dr.setAccessible(true);lr.setAccessible(true);rr.setAccessible(true);Map<Object,Integer> blocks=(Map<Object,Integer>)field(g,"blocks");
            Object support=at.invoke(null,table.getLocalTranslation().add(-.48f,-.02f,-.28f));Integer original=blocks.remove(support);check(original!=null,"table support missing");dr.invoke(decor,query);check(!visible(table),"table survived missing support");blocks.put(support,original);dr.invoke(decor,query);check(visible(table),"table did not return");
            Object obstacle=ctor.newInstance(-126,28,8);check(!blocks.containsKey(obstacle),"table obstacle fixture occupied");blocks.put(obstacle,5);dr.invoke(decor,query);check(!visible(table),"table overlaps slab construction");blocks.remove(obstacle);dr.invoke(decor,query);check(visible(table),"table did not return after obstacle removed");
            obstacle=ctor.newInstance(-120,28,9);check(!blocks.containsKey(obstacle),"crate obstacle fixture occupied");blocks.put(obstacle,7);dr.invoke(decor,query);check(!visible(crate),"crate overlaps ramp construction");blocks.remove(obstacle);dr.invoke(decor,query);check(visible(crate),"crate did not return");
            obstacle=ctor.newInstance(-137,48,9);check(!blocks.containsKey(obstacle),"lantern obstacle fixture occupied");blocks.put(obstacle,1);lr.invoke(lighting,query);check(!visible(lamp)&&!light.isEnabled(),"lantern overlaps construction");blocks.remove(obstacle);lr.invoke(lighting,query);check(visible(lamp)&&light.isEnabled(),"lantern did not return");
            support=at.invoke(null,lamp.getLocalTranslation().add(0,-.02f,0));original=blocks.remove(support);check(original!=null,"lamp support missing");lr.invoke(lighting,query);check(visible(lamp)&&light.isEnabled()&&((boolean[])field(lighting,"detached"))[8],"unsupported lamp did not detach");blocks.put(support,original);lr.invoke(lighting,query);check(((boolean[])field(lighting,"detached"))[8],"lamp reattached after support restoration");
            support=ctor.newInstance(-136,29,-12);original=blocks.remove(support);check(original!=null,"rope support missing");rr.invoke(ropes,query);check(visibleNewRopes(ropes)==7,"rope support not followed");blocks.put(support,original);rr.invoke(ropes,query);check(visibleNewRopes(ropes)==8,"rope support not restored");
            Method update=decor.getClass().getDeclaredMethod("updateTableColliders",Vector3f.class,float.class),collision=decor.getClass().getDeclaredMethod("tableCollision",Vector3f.class,float.class),resetColliders=decor.getClass().getDeclaredMethod("resetTableColliders");update.setAccessible(true);collision.setAccessible(true);resetColliders.setAccessible(true);Vector3f inside=table.getLocalTranslation().clone();resetColliders.invoke(decor);update.invoke(decor,inside,1.65f);check(!(Boolean)collision.invoke(decor,inside,1.65f),"table trapped overlapping player");update.invoke(decor,new Vector3f(-61,14,0),1.65f);check((Boolean)collision.invoke(decor,inside,1.65f),"table collision did not arm after exit");
            Method reset=MonkeyGame.class.getDeclaredMethod("reset",int.class);reset.setAccessible(true);reset.invoke(g,10);check(!visible(table)&&!visible(crate)&&!visible(lamp)&&!light.isEnabled()&&visibleNewRopes(ropes)==0,"legacy world gained new furnishings");reset.invoke(g,11);check(visible(table)&&visible(crate)&&visible(lamp)&&light.isEnabled()&&visibleNewRopes(ropes)==8,"new furnishings not restored");
            System.out.println("OBSERVATORY_DECOR_PASS assets, volume, supports, lights, ropes, collision and version");getApplication().stop();
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
