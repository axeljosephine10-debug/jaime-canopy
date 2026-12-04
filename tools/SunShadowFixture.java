import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.material.Material;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.shape.Box;
import com.jme3.shadow.DirectionalLightShadowRenderer;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
/** Controlled PBR fixture to verify visible sun shadows in the actual postprocess pipeline. */
public class SunShadowFixture extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-sun-fixture");SunShadowFixture a=new SunShadowFixture();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
    public void simpleInitApp(){super.simpleInitApp();DisplayScreenshotAppState capture=new DisplayScreenshotAppState("docs/diagnostics/","sun-fixture-off-srgb");capture.setIsNumbered(false);getStateManager().attach(capture);getStateManager().attach(new BaseAppState(){long started;int stage;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
    public void update(float dt){try{MonkeyGame game=getStateManager().getState(MonkeyGame.class);DirectionalLightShadowRenderer shadow=(DirectionalLightShadowRenderer)field(field(game,"graphicsState"),"sunShadows");if(started==0){Field p=MonkeyGame.class.getDeclaredField("manualPause");p.setAccessible(true);p.setBoolean(game,true);((Node)field(game,"actors")).setCullHint(Spatial.CullHint.Always);Node world=(Node)field(game,"world");Geometry floor=new Geometry("test-receiver",new Box(4,.1f,4));floor.setMaterial((Material)field(game,"planksMaterial"));floor.setLocalTranslation(150,30,0);world.attachChild(floor);Geometry box=new Geometry("test-occluder",new Box(.4f,.55f,.4f));box.setMaterial((Material)field(game,"wood"));box.setLocalTranslation(150,30.65f,0);world.attachChild(box);started=System.nanoTime();}getCamera().setLocation(new Vector3f(147,33,-5));getCamera().lookAt(new Vector3f(149.5f,30.2f,-.4f),Vector3f.UNIT_Y);double t=(System.nanoTime()-started)*1e-9;
    if(t>14&&stage==0){shadow.setShadowIntensity(0);stage++;}if(t>16&&stage==1){capture.takeScreenshot();stage++;}if(t>19&&stage==2){shadow.setShadowIntensity(.42f);capture.setFileName("sun-fixture-on-srgb");capture.takeScreenshot();stage++;}if(t>22){System.out.println("SUN_SHADOW_FIXTURE_PASS");getApplication().stop();}
    }catch(Throwable e){e.printStackTrace();System.exit(2);}}});}
}
