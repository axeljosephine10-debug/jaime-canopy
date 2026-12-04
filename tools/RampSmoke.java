import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.app.state.ScreenshotAppState;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.util.Map;
public class RampSmoke extends Main {
 static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
 static void setInt(Object o,String n,int v)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.setInt(o,v);}
 static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
 public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-ramp-save");RampSmoke a=new RampSmoke();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
 public void simpleInitApp(){super.simpleInitApp();ScreenshotAppState screen=new ScreenshotAppState("/tmp/","monkey-ramp");screen.setIsNumbered(false);getStateManager().attach(screen);getStateManager().attach(new BaseAppState(){int stage,frames;Object key;long start;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
 public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);if(stage==0){if(++frames<30)return;getCamera().lookAtDirection(new Vector3f(1,-2,0).normalizeLocal(),Vector3f.UNIT_Y);g.onAction("two",true,0);g.onAction("use",true,0);g.onAction("shape",true,0);g.onAction("shape",true,0);g.onAction("rotateShape",true,0);g.onAction("place",true,0);Map<?,?> edits=(Map<?,?>)field(g,"edits");for(Map.Entry<?,?> e:edits.entrySet())if(e.getValue().equals(8))key=e.getKey();check(key!=null,"east ramp not placed");check(((Integer)field(g,"logs"))==0,"wood not spent");g.onAction("save",true,0);stage=1;}
 else if(stage==1 && !(Boolean)field(g,"saveBusy")){check("Game saved".equals(field(g,"message")),"save failed");g.onAction("restart",true,0);g.onAction("restart",false,0);g.onAction("restart",true,0);g.onAction("restart",false,0);g.onAction("load",true,0);stage=2;}
 else if(stage==2 && !(Boolean)field(g,"saveBusy")){check("Game loaded".equals(field(g,"message")),"load failed");check(((Map<?,?>)field(g,"blocks")).get(key).equals(8),"ramp not restored");check((Boolean)field(g,"rampSelected")&&((Integer)field(g,"rampFacing"))==1,"selection not restored");((Node)field(g,"actors")).setCullHint(Spatial.CullHint.Always);start=System.nanoTime();stage=3;}
 else if(stage==3){setInt(g,"health",100);if((System.nanoTime()-start)*1e-9>15){screen.takeScreenshot();stage=4;}}
 else if(stage==4){if(++frames<35)return;g.onAction("use",true,0);check(((Integer)field(g,"logs"))==1,"breaking ramp did not return wood");System.out.println("RAMP_SMOKE_PASS: place, rotate, save, reload, break, recover wood");stage=5;getApplication().stop();}
 }catch(Throwable e){e.printStackTrace();System.exit(2);}}
 });}
}
