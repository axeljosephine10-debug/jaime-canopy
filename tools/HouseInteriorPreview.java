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
/** Captures the first treehouse interior after assets and PBR lighting load. */
public class HouseInteriorPreview extends Main {
    public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-house-preview");HouseInteriorPreview a=new HouseInteriorPreview();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
    public void simpleInitApp(){super.simpleInitApp();ScreenshotAppState screen=new ScreenshotAppState("/tmp/","jaimecanopy-house-interior");screen.setIsNumbered(false);getStateManager().attach(screen);getStateManager().attach(new BaseAppState(){long started;boolean captured;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
    public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);if(started==0){Field f=MonkeyGame.class.getDeclaredField("manualPause");f.setAccessible(true);f.setBoolean(g,true);f=MonkeyGame.class.getDeclaredField("actors");f.setAccessible(true);((Node)f.get(g)).setCullHint(Spatial.CullHint.Always);started=System.nanoTime();}getCamera().setLocation(new Vector3f(27.5f,15.55f,-.3f));getCamera().lookAt(new Vector3f(29.5f,14.7f,2.25f),Vector3f.UNIT_Y);double elapsed=(System.nanoTime()-started)*1e-9;if(elapsed>15&&!captured){screen.takeScreenshot();captured=true;}if(elapsed>17){System.out.println("HOUSE_PREVIEW_PASS");getApplication().stop();}}catch(Throwable e){e.printStackTrace();System.exit(2);}}});}
}
