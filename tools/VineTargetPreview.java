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

/** A staged first-person view aimed at the upper trunk after scene loading. */
public class VineTargetPreview extends Main {
 static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
 public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-vine-target-preview");VineTargetPreview app=new VineTargetPreview();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);app.setSettings(s);app.setShowSettings(false);app.start();}
 public void simpleInitApp(){super.simpleInitApp();ScreenshotAppState screen=new ScreenshotAppState("/tmp/","vine-target-scene");screen.setIsNumbered(false);getStateManager().attach(screen);getStateManager().attach(new BaseAppState(){long started;boolean captured;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
 public void update(float dt){try{MonkeyGame game=getStateManager().getState(MonkeyGame.class);if(started==0){((Node)field(game,"actors")).setCullHint(Spatial.CullHint.Always);started=System.nanoTime();}((Vector3f)field(game,"pos")).set(7.5f,14.01f,.5f);((Vector3f)field(game,"velocity")).set(0,0,0);getCamera().lookAtDirection(new Vector3f(1,.28f,0).normalizeLocal(),Vector3f.UNIT_Y);double elapsed=(System.nanoTime()-started)*1e-9;if(elapsed>15&&!captured){Object hud=field(game,"hud");if(!(Boolean)field(hud,"vineTarget"))throw new AssertionError("no anchor in preview");screen.takeScreenshot();captured=true;}if(elapsed>17){System.out.println("VINE_TARGET_PREVIEW_PASS");getApplication().stop();}}catch(Throwable e){e.printStackTrace();System.exit(2);}}
 });}
}
