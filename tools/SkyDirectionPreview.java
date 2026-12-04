import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.app.state.ScreenshotAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;

/** Fixed-camera comparison of sky diffuse directionality, not a production setting. */
public class SkyDirectionPreview extends Main {
    static Object field(Object o,String n)throws Exception { Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o); }
    public static void main(String[] args) { System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-sky-direction");SkyDirectionPreview a=new SkyDirectionPreview();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start(); }
    public void simpleInitApp() { super.simpleInitApp();ScreenshotAppState screen=new ScreenshotAppState("/tmp/","sky-direction");screen.setIsNumbered(false);getStateManager().attach(screen);getStateManager().attach(new BaseAppState(){long started;int step;Vector3f[] original;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{MonkeyGame game=getStateManager().getState(MonkeyGame.class);if(started==0){Field pause=MonkeyGame.class.getDeclaredField("manualPause");pause.setAccessible(true);pause.setBoolean(game,true);((Node)field(game,"actors")).setCullHint(Spatial.CullHint.Always);started=System.nanoTime();}double t=(System.nanoTime()-started)*1e-9;
        if(step<3){getCamera().setLocation(new Vector3f(14,31,20));getCamera().lookAt(new Vector3f(0,25,0),Vector3f.UNIT_Y);}else{getCamera().setLocation(new Vector3f(27,16.3f,5));getCamera().lookAt(new Vector3f(22,16.2f,0),Vector3f.UNIT_Y);}
        EnvironmentProbeControl probe=getRootNode().getControl(EnvironmentProbeControl.class);
        if(step==0&&t>15){if(!probe.isReady())throw new AssertionError("probe not ready");original=new Vector3f[9];for(int i=0;i<9;i++)original[i]=probe.getShCoeffs()[i].clone();screen.setFileName("sky-direction-wide-original");screen.takeScreenshot();step=1;}
        else if(step==1&&t>17){for(int i=1;i<9;i++)probe.getShCoeffs()[i].set(original[i]).multLocal(.5f);step=2;}
        else if(step==2&&t>19){screen.setFileName("sky-direction-wide-soft");screen.takeScreenshot();step=3;}
        else if(step==3&&t>21){screen.setFileName("sky-direction-bark-soft");screen.takeScreenshot();step=4;}
        else if(step==4&&t>23){for(int i=1;i<9;i++)probe.getShCoeffs()[i].set(original[i]);step=5;}
        else if(step==5&&t>25){screen.setFileName("sky-direction-bark-original");screen.takeScreenshot();step=6;}
        else if(step==6&&t>27){System.out.println("SKY_DIRECTION_PREVIEW_PASS");getApplication().stop();step=7;}
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
