import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
/** Two fixed canopy views, captured after warmup and the SDL display transfer. */
public class TropicalCardPreview extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-tropical-card-preview");TropicalCardPreview app=new TropicalCardPreview();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);app.setSettings(s);app.setShowSettings(false);app.start();}
    public void simpleInitApp(){super.simpleInitApp();String label=Boolean.getBoolean("jaimecanopy.tropicalLeaves")?"on":"off";DisplayScreenshotAppState capture=new DisplayScreenshotAppState("docs/diagnostics/","tropical-card-"+label+"-canopy");capture.setIsNumbered(false);getStateManager().attach(capture);getStateManager().attach(new BaseAppState(){long started,first;int stage;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
    public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);if(started==0){Field f=MonkeyGame.class.getDeclaredField("manualPause");f.setAccessible(true);f.setBoolean(g,true);((Node)field(g,"actors")).setCullHint(Spatial.CullHint.Always);started=System.nanoTime();}double elapsed=(System.nanoTime()-started)*1e-9;if(stage==0){getCamera().setLocation(new Vector3f(14,19,20));getCamera().lookAt(new Vector3f(0,25,0),Vector3f.UNIT_Y);if(elapsed>15&&((EnvironmentProbeControl)field(field(g,"skyState"),"skyProbe")).isReady()){capture.takeScreenshot();first=System.nanoTime();stage=1;}}else{getCamera().setLocation(new Vector3f(8,23,9));getCamera().lookAt(new Vector3f(0,25,0),Vector3f.UNIT_Y);if(stage==1&&System.nanoTime()-first>2_000_000_000L){capture.setFileName("tropical-card-"+label+"-close");capture.takeScreenshot();stage=2;}if(stage==2&&System.nanoTime()-first>4_000_000_000L){System.out.println("TROPICAL_CARD_PREVIEW_PASS "+label);getApplication().stop();}}if(elapsed>45&&stage==0)throw new AssertionError("probe not ready");}catch(Throwable e){e.printStackTrace();System.exit(2);}}});}
}
