import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.app.state.ScreenshotAppState;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import java.lang.reflect.*;
import java.util.Map;

/** Fixed camera comparison of legacy and current canopy generators. */
public class CanopyPresetPreview extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-canopy-preview");CanopyPresetPreview a=new CanopyPresetPreview();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
    public void simpleInitApp(){super.simpleInitApp();int version=Integer.getInteger("canopy.version",7);ScreenshotAppState screen=new ScreenshotAppState("/tmp/","canopy-compare-v"+version);screen.setIsNumbered(false);getStateManager().attach(screen);getStateManager().attach(new BaseAppState(){long started;boolean captured;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{MonkeyGame game=getStateManager().getState(MonkeyGame.class);if(started==0){if(version!=7){Method reset=MonkeyGame.class.getDeclaredMethod("reset",int.class);reset.setAccessible(true);reset.invoke(game,version);}Field pause=MonkeyGame.class.getDeclaredField("manualPause");pause.setAccessible(true);pause.setBoolean(game,true);((Node)field(game,"actors")).setCullHint(Spatial.CullHint.Always);System.out.println("CANOPY_VERSION="+field(game,"worldVersion")+" BLOCKS="+((Map<?,?>)field(game,"blocks")).size());started=System.nanoTime();}if(Boolean.getBoolean("canopy.warm")){getCamera().setLocation(new Vector3f(36,31,20));getCamera().lookAt(new Vector3f(22,25,0),Vector3f.UNIT_Y);}else{getCamera().setLocation(new Vector3f(14,31,20));getCamera().lookAt(new Vector3f(0,25,0),Vector3f.UNIT_Y);}double elapsed=(System.nanoTime()-started)*1e-9;if(elapsed>15&&!captured){screen.takeScreenshot();captured=true;}if(elapsed>17){System.out.println("CANOPY_PREVIEW_PASS version="+version);getApplication().stop();}}catch(Throwable error){error.printStackTrace();System.exit(2);}}
    });}
}
