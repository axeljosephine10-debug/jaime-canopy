import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;

/** Captures the chart only after the scene's lighting is ready. */
public class CanopyChartPreview extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){CanopyChartPreview app=new CanopyChartPreview();AppSettings s=new AppSettings(true);s.setResolution(Integer.getInteger("chart.width",1280),Integer.getInteger("chart.height",720));s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);app.setSettings(s);app.setShowSettings(false);app.start();}
    @Override public void loseFocus() {}
    @Override public void simpleInitApp(){super.simpleInitApp();DisplayScreenshotAppState capture=new DisplayScreenshotAppState("docs/diagnostics/",System.getProperty("chart.prefix","chart"));getStateManager().attach(capture);
        getStateManager().attach(new BaseAppState(){int stage;long start,last;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
            public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);if(start==0)start=System.nanoTime();double elapsed=(System.nanoTime()-start)*1e-9;
                if(stage==0 && elapsed>15 && ((EnvironmentProbeControl)field(field(g,"skyState"),"skyProbe")).isReady()){g.onAction("chart",true,0);g.onAction("chart",false,0);stage=1;last=System.nanoTime();}
                else if(stage==1 && System.nanoTime()-last>2_000_000_000L){capture.takeScreenshot();stage=2;last=System.nanoTime();}
                else if(stage==2 && System.nanoTime()-last>2_000_000_000L){System.out.println("CHART_PREVIEW_PASS");getApplication().stop();stage=3;}
                if(elapsed>80 && stage<3)throw new AssertionError("preview timed out");
            }catch(Throwable e){e.printStackTrace();System.exit(2);}}
        });
    }
}
