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
/** Simultaneously captures the ordinary framebuffer and the SDL display-blit equivalent. */
public class DisplayCaptureDiagnostic extends Main {
    public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-display-capture");DisplayCaptureDiagnostic app=new DisplayCaptureDiagnostic();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);app.setSettings(s);app.setShowSettings(false);app.start();}
    public void simpleInitApp(){super.simpleInitApp();ScreenshotAppState raw=new ScreenshotAppState("docs/diagnostics/","display-raw-linear");raw.setIsNumbered(false);getStateManager().attach(raw);DisplayScreenshotAppState display=new DisplayScreenshotAppState("docs/diagnostics/","display-encoded-srgb");display.setIsNumbered(false);getStateManager().attach(display);getStateManager().attach(new BaseAppState(){long started;boolean captured;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
    public void update(float dt){try{MonkeyGame game=getStateManager().getState(MonkeyGame.class);if(started==0){Field f=MonkeyGame.class.getDeclaredField("manualPause");f.setAccessible(true);f.setBoolean(game,true);f=MonkeyGame.class.getDeclaredField("actors");f.setAccessible(true);((Node)f.get(game)).setCullHint(Spatial.CullHint.Always);started=System.nanoTime();}getCamera().setLocation(new Vector3f(7.5f,15.7f,.5f));getCamera().lookAtDirection(new Vector3f(1,-1.2f,0).normalizeLocal(),Vector3f.UNIT_Y);double t=(System.nanoTime()-started)*1e-9;if(t>15&&!captured){raw.takeScreenshot();display.takeScreenshot();captured=true;}if(t>18){System.out.println("DISPLAY_CAPTURE_DIAGNOSTIC_PASS");getApplication().stop();}}catch(Throwable e){e.printStackTrace();System.exit(2);}}});}
}
