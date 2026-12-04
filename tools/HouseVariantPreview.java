import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;

/** Compare a treehouse exterior and interior after the environment probe is ready. */
public class HouseVariantPreview extends Main {
    static Object field(Object o,String name)throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-house-variant-preview");HouseVariantPreview a=new HouseVariantPreview();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
    public void simpleInitApp(){super.simpleInitApp();String variant="v9";DisplayScreenshotAppState capture=new DisplayScreenshotAppState("docs/previews/","house-variant-"+variant+"-exterior");capture.setIsNumbered(false);getStateManager().attach(capture);getStateManager().attach(new BaseAppState(){long started,first;int stage;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);if(started==0){Field p=MonkeyGame.class.getDeclaredField("manualPause");p.setAccessible(true);p.setBoolean(g,true);started=System.nanoTime();}double elapsed=(System.nanoTime()-started)*1e-9;
        if(stage==0){getCamera().setLocation(new Vector3f(24,18.3f,-10));getCamera().lookAt(new Vector3f(30,17.4f,0),Vector3f.UNIT_Y);if(elapsed>15&&((EnvironmentProbeControl)field(field(g,"skyState"),"skyProbe")).isReady()&&field(g,"hornetPrototype")!=null&&field(g,"bananaPlantPrototype")!=null){capture.takeScreenshot();first=System.nanoTime();stage=1;}}
        else{getCamera().setLocation(new Vector3f(27.5f,15.55f,-.3f));getCamera().lookAt(new Vector3f(31,15.5f,2),Vector3f.UNIT_Y);if(stage==1&&System.nanoTime()-first>2_000_000_000L){capture.setFileName("house-variant-"+variant+"-interior");capture.takeScreenshot();stage=2;}if(stage==2&&System.nanoTime()-first>4_000_000_000L){System.out.println("HOUSE_VARIANT_PREVIEW_PASS "+variant);getApplication().stop();}}
        if(elapsed>55&&stage==0)throw new AssertionError("assets not ready");}catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
