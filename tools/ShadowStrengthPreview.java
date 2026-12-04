import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.light.AmbientLight;
import com.jme3.light.DirectionalLight;
import com.jme3.math.Vector3f;
import com.jme3.shadow.DirectionalLightShadowRenderer;
import com.jme3.system.AppSettings;
import com.jme3.post.FilterPostProcessor;
import com.jme3.shadow.EdgeFilteringMode;
import java.lang.reflect.Field;
/** Compare directional shadows in a real house with display-encoded captures. */
public class ShadowStrengthPreview extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-shadow-strength");ShadowStrengthPreview a=new ShadowStrengthPreview();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
    public void simpleInitApp(){super.simpleInitApp();DisplayScreenshotAppState capture=new DisplayScreenshotAppState("docs/diagnostics/","house-shadow-zero");capture.setIsNumbered(false);getStateManager().attach(capture);getStateManager().attach(new BaseAppState(){long started;int stage;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
    public void update(float dt){try{MonkeyGame game=getStateManager().getState(MonkeyGame.class);DirectionalLightShadowRenderer shadow=(DirectionalLightShadowRenderer)field(field(game,"graphicsState"),"sunShadows");if(started==0){Field p=MonkeyGame.class.getDeclaredField("manualPause");p.setAccessible(true);p.setBoolean(game,true);started=System.nanoTime();}getCamera().setLocation(new Vector3f(27.5f,15.55f,-.3f));getCamera().lookAt(new Vector3f(29.5f,14.7f,2.25f),Vector3f.UNIT_Y);double t=(System.nanoTime()-started)*1e-9;
    if(t>14&&stage==0){EnvironmentProbeControl probe=(EnvironmentProbeControl)field(field(game,"skyState"),"skyProbe");((AmbientLight)field(field(game,"graphicsState"),"ambient")).getColor().multLocal(.5f);((DirectionalLight)field(field(game,"graphicsState"),"fill")).getColor().multLocal(.6f);probe.getShCoeffs()[0].subtractLocal(1,1,1);shadow.setShadowIntensity(0f);stage++;}
    if(t>16&&stage==1){capture.takeScreenshot();stage++;}
    if(t>19&&stage==2){shadow.setShadowIntensity(.2f);capture.setFileName("house-shadow-current");capture.takeScreenshot();stage++;}
    if(t>22&&stage==3){shadow.setShadowIntensity(.65f);capture.setFileName("house-shadow-strong");capture.takeScreenshot();stage++;}
    if(t>25&&stage==4){FilterPostProcessor post=(FilterPostProcessor)field(field(game,"graphicsState"),"postProcessor");getViewPort().removeProcessor(shadow);getViewPort().removeProcessor(post);DirectionalLightShadowRenderer replacement=new DirectionalLightShadowRenderer(getAssetManager(),1024,1);replacement.setLight((DirectionalLight)field(field(game,"graphicsState"),"sun"));replacement.setShadowZExtend(26f);replacement.setShadowZFadeLength(6f);replacement.setShadowIntensity(.5f);replacement.setEdgeFilteringMode(EdgeFilteringMode.PCF4);getViewPort().addProcessor(replacement);getViewPort().addProcessor(post);stage++;}
    if(t>28&&stage==5){capture.setFileName("house-shadow-1024-pcf4");capture.takeScreenshot();stage++;}
    if(t>31){System.out.println("SHADOW_STRENGTH_PREVIEW_PASS");getApplication().stop();}
    }catch(Throwable e){e.printStackTrace();System.exit(2);}}});}
}
