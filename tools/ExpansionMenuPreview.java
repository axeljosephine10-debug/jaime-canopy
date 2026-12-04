import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.scene.Node;
import com.jme3.system.AppSettings;
import com.simsilica.lemur.Button;
import java.lang.reflect.*;

/** Captures the old-world pause menu and its confirmation without changing the saved world. */
public class ExpansionMenuPreview extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){ExpansionMenuPreview a=new ExpansionMenuPreview();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
    @Override public void loseFocus(){}
    @Override public void simpleInitApp(){super.simpleInitApp();DisplayScreenshotAppState capture=new DisplayScreenshotAppState("docs/diagnostics/","expand-menu");getStateManager().attach(capture);getStateManager().attach(new BaseAppState(){int stage;long start,last;Button expand;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);if(start==0){Method reset=MonkeyGame.class.getDeclaredMethod("reset",int.class);reset.setAccessible(true);reset.invoke(g,9);g.onAction("pause",true,0);start=System.nanoTime();}double elapsed=(System.nanoTime()-start)*1e-9;
            if(stage==0 && elapsed>15 && ((EnvironmentProbeControl)field(field(g,"skyState"),"skyProbe")).isReady() && field(g,"bananaPlantPrototype")!=null){Node root=(Node)field(field(g,"hud"),"root");final Button[] found={null};root.depthFirstTraversal(s->{if(s instanceof Button&&"pause-expandWorld".equals(s.getName()))found[0]=(Button)s;});expand=found[0];if(expand==null||!expand.isEnabled())throw new AssertionError("expansion button absent");capture.takeScreenshot();stage=1;last=System.nanoTime();}
            else if(stage==1 && System.nanoTime()-last>1_500_000_000L){expand.click();stage=2;last=System.nanoTime();}
            else if(stage==2 && System.nanoTime()-last>1_500_000_000L){capture.takeScreenshot();stage=3;last=System.nanoTime();}
            else if(stage==3 && System.nanoTime()-last>1_500_000_000L){if((Boolean)field(g,"expandingWorld"))throw new AssertionError("first click started expansion");System.out.println("EXPANSION_MENU_PREVIEW_PASS");stage=4;getApplication().stop();}
            if(elapsed>80 && stage<4)throw new AssertionError("preview timeout");
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
