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
public class VillageDecorSmoke extends Main {
 static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
 public static void main(String[] args){VillageDecorSmoke a=new VillageDecorSmoke();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
 public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){long started;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
 @SuppressWarnings("unchecked") public void update(float dt){try{if(started==0)started=System.nanoTime();double elapsed=(System.nanoTime()-started)*1e-9;MonkeyGame g=getStateManager().getState(MonkeyGame.class);Object decor=field(g,"villageDecor");List<Spatial> crates=(List<Spatial>)field(decor,"crates");List<Spatial> plants=(List<Spatial>)field(decor,"plants");List<Spatial> baskets=(List<Spatial>)field(decor,"baskets");if(crates.size()!=4 || plants.size()!=8 || baskets.size()!=2){if(elapsed>20)throw new AssertionError("models did not load, counts="+crates.size()+"/"+plants.size());return;}
 Spatial crate=baskets.get(0);if(crate.getCullHint()==Spatial.CullHint.Always)throw new AssertionError("crate is hidden while supported");Class<?> cell=Class.forName("com.mygame.terrain.Cell");Method at=cell.getDeclaredMethod("at",Vector3f.class);at.setAccessible(true);Object support=at.invoke(null,crate.getLocalTranslation().add(0,-.02f,0));Map<Object,Integer> blocks=(Map<Object,Integer>)field(g,"blocks");Integer type=blocks.remove(support);if(type==null)throw new AssertionError("support not found");Method supported=MonkeyGame.class.getDeclaredMethod("decorSupported",Vector3f.class);supported.setAccessible(true);Predicate<Vector3f> check=v->{try{return (Boolean)supported.invoke(g,v);}catch(Exception e){throw new RuntimeException(e);}};Method refresh=decor.getClass().getDeclaredMethod("refresh",Predicate.class);refresh.setAccessible(true);refresh.invoke(decor,check);if(crate.getCullHint()!=Spatial.CullHint.Always)throw new AssertionError("floating crate visible");blocks.put(support,type);refresh.invoke(decor,check);if(crate.getCullHint()==Spatial.CullHint.Always)throw new AssertionError("replaced support did not restore crate");Method gate=decor.getClass().getDeclaredMethod("setMarketEnabled",boolean.class);gate.setAccessible(true);gate.invoke(decor,false);refresh.invoke(decor,check);if(crate.getCullHint()!=Spatial.CullHint.Always)throw new AssertionError("basket visible in legacy world");gate.invoke(decor,true);refresh.invoke(decor,check);if(crate.getCullHint()==Spatial.CullHint.Always)throw new AssertionError("basket not restored in market world");System.out.println("VILLAGE_DECOR_PASS: crates, ferns and two PBR baskets loaded; basket support and legacy gate verified");getApplication().stop();}catch(Throwable e){e.printStackTrace();System.exit(2);}}
 });}
}
