import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.bounding.BoundingBox;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import com.simsilica.lemur.Button;
import java.lang.reflect.Field;

/** Captures the interactive pause panel after the scene has fully loaded. */
public class StartMenuPreview extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-start-preview");StartMenuPreview a=new StartMenuPreview();AppSettings s=new AppSettings(true);s.setTitle("Jaime's Canopy Start Preview");s.setResolution(Integer.getInteger("start.width",960),Integer.getInteger("start.height",540));s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
    @Override public void simpleInitApp(){super.simpleInitApp();DisplayScreenshotAppState screen=new DisplayScreenshotAppState("docs/previews/",System.getProperty("start.output","start-menu-2026-12-03"));screen.setIsNumbered(false);getStateManager().attach(screen);getStateManager().attach(new BaseAppState(){long started,captured;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);if(started==0){started=System.nanoTime();}double t=(System.nanoTime()-started)*1e-9;boolean ready=((EnvironmentProbeControl)field(field(g,"skyState"),"skyProbe")).isReady() && field(g,"hornetPrototype")!=null && field(g,"bananaPlantPrototype")!=null;
            if(t>15 && ready && captured==0){Node gui=(Node)field(field(g,"hud"),"root");gui.updateGeometricState();com.simsilica.lemur.Container panel=(com.simsilica.lemur.Container)gui.getChild("start-menu");System.out.println("START_PANEL preferred="+panel.getPreferredSize()+" size="+panel.getSize()+" scale="+panel.getLocalScale()+" bound="+panel.getWorldBound());gui.depthFirstTraversal(s->{if(s instanceof Button && s.getName().startsWith("start-")){BoundingBox b=(BoundingBox)s.getWorldBound();System.out.printf("START_BUTTON %s center=%.1f,%.1f extents=%.1f,%.1f%n",s.getName(),b.getCenter().x,getCamera().getHeight()-b.getCenter().y,b.getXExtent(),b.getYExtent());}});if(!com.simsilica.lemur.GuiGlobals.getInstance().isCursorEventsEnabled())throw new AssertionError("Lemur mouse events disabled");screen.takeScreenshot();captured=System.nanoTime();}
            if(captured!=0 && System.nanoTime()-captured>2_000_000_000L){g.onAction("startNew",true,0);if(com.simsilica.lemur.GuiGlobals.getInstance().isCursorEventsEnabled())throw new AssertionError("Lemur mouse events still enabled after start");System.out.println("START_MENU_PREVIEW_PASS cursor transitions");getApplication().stop();}if(t>60&&captured==0)throw new AssertionError("assets did not load");
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
