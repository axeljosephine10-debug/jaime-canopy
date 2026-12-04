import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
public class SaveSmoke extends Main {
 static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
 static void setInt(Object o,String n,int v)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.setInt(o,v);}
 static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
 public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-save-test");SaveSmoke a=new SaveSmoke();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
 public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int stage,frames;Object editKey;Vector3f savedDirection;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
 public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);if(stage==0){if(++frames<30)return;getCamera().lookAtDirection(new Vector3f(1,-2,0).normalizeLocal(),Vector3f.UNIT_Y);g.onAction("two",true,0);g.onAction("use",true,0);g.onAction("shape",true,0);g.onAction("place",true,0);Map<?,?> edits=(Map<?,?>)field(g,"edits");check(edits.containsValue(5),"slab was not placed");for(Map.Entry<?,?> e:edits.entrySet())if(e.getValue().equals(5))editKey=e.getKey();savedDirection=getCamera().getDirection().clone();setInt(g,"bananas",17);List<?> enemies=(List<?>)field(g,"enemies");setInt(enemies.get(0),"hp",2);g.onAction("save",true,0);stage=1;}
 else if(stage==1 && !(Boolean)field(g,"saveBusy")){check("Game saved".equals(field(g,"message")),"save failed: "+field(g,"message"));g.onAction("restart",true,0);check(((Map<?,?>)field(g,"edits")).containsKey(editKey),"single restart destroyed edits");g.onAction("restart",true,0);check(((Map<?,?>)field(g,"edits")).containsKey(editKey),"held restart destroyed edits");g.onAction("restart",false,0);Field deadline=MonkeyGame.class.getDeclaredField("restartDeadline");deadline.setAccessible(true);deadline.setLong(g,System.nanoTime()-1);g.onAction("restart",true,0);check(((Map<?,?>)field(g,"edits")).containsKey(editKey),"expired restart destroyed edits");g.onAction("restart",false,0);g.onAction("restart",true,0);g.onAction("restart",false,0);check(((Map<?,?>)field(g,"edits")).isEmpty(),"confirmed restart did not clear edits");g.onAction("load",true,0);g.onAction("load",false,0);g.onAction("load",true,0);g.onAction("load",false,0);stage=2;}
 else if(stage==2 && !(Boolean)field(g,"saveBusy")){check("Game loaded".equals(field(g,"message")),"load failed: "+field(g,"message"));check(getCamera().getDirection().distance(savedDirection)<.001f,"saved camera direction was not restored");check(((Integer)field(g,"bananas"))==17,"inventory was not restored");check(((Map<?,?>)field(g,"blocks")).get(editKey).equals(5),"slab was not restored");check(((Integer)field(((List<?>)field(g,"enemies")).get(0),"hp"))==2,"enemy health was not restored");System.out.println("SAVE_SMOKE_PASS: single/held/expired restart protected; confirmed restart and save restore");stage=3;getApplication().stop();}
 }catch(Throwable e){e.printStackTrace();System.exit(2);}}
 });}
}
