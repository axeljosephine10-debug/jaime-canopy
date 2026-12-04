import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.light.AmbientLight;
import com.jme3.light.DirectionalLight;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
/** Controlled, display-encoded comparison of ambient fill and wood normal strength. */
public class LightingReliefPreview extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-relief-preview");LightingReliefPreview app=new LightingReliefPreview();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);app.setSettings(s);app.setShowSettings(false);app.start();}
    public void simpleInitApp(){super.simpleInitApp();DisplayScreenshotAppState capture=new DisplayScreenshotAppState("docs/diagnostics/",(Boolean.getBoolean("lighting.house")?"house-lighting-current-srgb":"lighting-current-srgb"));capture.setIsNumbered(false);getStateManager().attach(capture);getStateManager().attach(new BaseAppState(){long started;int stage;ColorRGBA ambientColor,fillColor;Vector3f sh0;
        protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{MonkeyGame game=getStateManager().getState(MonkeyGame.class);if(started==0){Field p=MonkeyGame.class.getDeclaredField("manualPause");p.setAccessible(true);p.setBoolean(game,true);started=System.nanoTime();}if(Boolean.getBoolean("lighting.house")){getCamera().setLocation(new Vector3f(27.5f,15.55f,-.3f));getCamera().lookAt(new Vector3f(29.5f,14.7f,2.25f),Vector3f.UNIT_Y);}else{getCamera().setLocation(new Vector3f(7.5f,15.65f,.5f));getCamera().lookAtDirection(new Vector3f(1,.035f,0).normalizeLocal(),Vector3f.UNIT_Y);}double t=(System.nanoTime()-started)*1e-9;
        AmbientLight ambient=(AmbientLight)field(field(game,"graphicsState"),"ambient");DirectionalLight fill=(DirectionalLight)field(field(game,"graphicsState"),"fill");EnvironmentProbeControl probe=(EnvironmentProbeControl)field(field(game,"skyState"),"skyProbe");
        if(t>15 && stage==0){if(!probe.isReady())throw new AssertionError("probe not ready");ambientColor=ambient.getColor().clone();fillColor=fill.getColor().clone();sh0=probe.getShCoeffs()[0].clone();capture.takeScreenshot();stage++;}
        if(t>18 && stage==1){ambient.setColor(ambientColor.mult(.5f));fill.setColor(fillColor.mult(.6f));probe.getShCoeffs()[0].set(sh0).subtractLocal(1,1,1);capture.setFileName(Boolean.getBoolean("lighting.house")?"house-lighting-reduced-srgb":"lighting-reduced-fill-srgb");capture.takeScreenshot();stage++;}
        if(t>21 && stage==2){for(String n:new String[]{"wood","paleWood","planksMaterial"})((Material)field(game,n)).setFloat("NormalScale",1f);capture.setFileName(Boolean.getBoolean("lighting.house")?"house-lighting-reduced-normal1-srgb":"lighting-reduced-fill-normal1-srgb");capture.takeScreenshot();stage++;}
        if(t>24 && stage==3){ambient.setColor(ambientColor);fill.setColor(fillColor);probe.getShCoeffs()[0].set(sh0);capture.setFileName(Boolean.getBoolean("lighting.house")?"house-lighting-current-normal1-srgb":"lighting-current-normal1-srgb");capture.takeScreenshot();stage++;}
        if(t>27){System.out.println("LIGHTING_RELIEF_PREVIEW_PASS");getApplication().stop();}
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}});}
}
