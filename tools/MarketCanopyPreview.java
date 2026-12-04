import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;

/** Capture the market after the environment and awning have loaded. */
public class MarketCanopyPreview extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-market-canopy-preview");MarketCanopyPreview a=new MarketCanopyPreview();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
    public void simpleInitApp(){super.simpleInitApp();DisplayScreenshotAppState screen=new DisplayScreenshotAppState("docs/diagnostics/","market-canopy-approach-2026-12-03");screen.setIsNumbered(false);getStateManager().attach(screen);getStateManager().attach(new BaseAppState(){long started,first;int stage;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);if(started==0){Field p=MonkeyGame.class.getDeclaredField("manualPause");p.setAccessible(true);p.setBoolean(g,true);((Node)field(g,"actors")).setCullHint(Spatial.CullHint.Always);started=System.nanoTime();}double elapsed=(System.nanoTime()-started)*1e-9;
        if(stage==0){getCamera().setLocation(new Vector3f(-2,17.4f,-17));getCamera().lookAt(new Vector3f(5,18.3f,-24),Vector3f.UNIT_Y);if(elapsed>15&&((EnvironmentProbeControl)field(field(g,"skyState"),"skyProbe")).isReady()&&field(g,"marketCanopy")!=null&&field(g,"bananaPlantPrototype")!=null&&field(g,"hornetPrototype")!=null){Geometry awning=(Geometry)getRootNode().getChild("market-fabric-awning");if(awning==null||awning.getLocalCullHint()==Spatial.CullHint.Always)throw new AssertionError("awning not visible");screen.takeScreenshot();first=System.nanoTime();stage=1;}}
        else{getCamera().setLocation(new Vector3f(2.5f,15.8f,-23));getCamera().lookAt(new Vector3f(4.5f,18.4f,-24),Vector3f.UNIT_Y);if(stage==1&&System.nanoTime()-first>2_000_000_000L){screen.setFileName("market-canopy-under-2026-12-03");screen.takeScreenshot();stage=2;}if(stage==2&&System.nanoTime()-first>4_000_000_000L){System.out.println("MARKET_CANOPY_PREVIEW_PASS");getApplication().stop();stage=3;}}if(elapsed>60&&stage==0)throw new AssertionError("assets did not load");
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
