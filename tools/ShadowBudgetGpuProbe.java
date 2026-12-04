import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.light.PointLight;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import com.jme3.shadow.PointLightShadowRenderer;
import java.lang.reflect.*;
import java.nio.file.*;
/**
 * Verifies on the GPU that the pipeline spends at most one shadow-map view per frame across both lights.
 */
public class ShadowBudgetGpuProbe extends Main {
 static Object f(Object o,String n)throws Exception{Field x=o.getClass().getDeclaredField(n);x.setAccessible(true);return x.get(o);}
 public static void main(String[] args)throws Exception{Path p=Path.of("/tmp/jaimes-shadow-budget");Files.createDirectories(p);Files.writeString(p.resolve("graphics-settings.properties"),"sun=true\nlantern=false\nbloom=false\nfxaa=false\nambientOcclusion=0\nvsync=false\nmotionBlur=false\n");System.setProperty("jaimecanopy.saveDir",p.toString());System.setProperty("jaimecanopy.skipMenu","true");ShadowBudgetGpuProbe a=new ShadowBudgetGpuProbe();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);s.setVSync(false);s.setFrameRate(-1);a.setSettings(s);a.setShowSettings(false);a.start(JmeContext.Type.OffscreenSurface);}
 public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){long started=System.nanoTime(),since,lastSun,lastPoint,baseSun,basePoint;int stage,frames;Object sun,point;PointLight lamp;
 protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
 public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);Object gs=f(g,"graphicsState"),pipe=f(gs,"customPipeline");double t=(System.nanoTime()-started)*1e-9;
 if(stage==0 && t>15 && ((EnvironmentProbeControl)f(f(g,"skyState"),"skyProbe")).isReady() && f(pipe,"geometryPass")!=null){Field p=MonkeyGame.class.getDeclaredField("manualPause");p.setAccessible(true);p.setBoolean(g,true);getGuiNode().setCullHint(Spatial.CullHint.Always);sun=f(gs,"sunShadows");point=f(gs,"lanternShadows");lamp=new PointLight();lamp.setPosition(new Vector3f(7.5f,17f,.5f));lamp.setRadius(25);lamp.setColor(ColorRGBA.White);getRootNode().addLight(lamp);((PointLightShadowRenderer)point).setLight(lamp);Method change=gs.getClass().getDeclaredMethod("changeGraphicsSetting",String.class);change.setAccessible(true);change.invoke(gs,"graphicsLantern");for(com.jme3.post.SceneProcessor proc:getViewPort().getProcessors())if(proc instanceof com.jme3.shadow.AbstractShadowRenderer||proc instanceof com.jme3.post.FilterPostProcessor)throw new Error("external shadow or filter processor");lastSun=baseSun=(Long)f(sun,"renderedViews");lastPoint=basePoint=(Long)f(point,"renderedViews");stage=1;since=System.nanoTime();}
 if(stage==1){getCamera().setLocation(new Vector3f(7.5f,15.7f,.5f));getCamera().lookAtDirection(new Vector3f(1,-.25f,0).normalizeLocal(),Vector3f.UNIT_Y);((PointLightShadowRenderer)point).setLight(lamp);long a=(Long)f(sun,"renderedViews"),b=(Long)f(point,"renderedViews");if(a-lastSun+b-lastPoint>1)throw new Error("more than one shadow view in a frame");lastSun=a;lastPoint=b;frames++;if(System.nanoTime()-since>5_000_000_000L){if(a-baseSun<2||b-basePoint<6)throw new Error("one light failed to update: "+(a-baseSun)+"/"+(b-basePoint));System.out.println("SHADOW_BUDGET_GPU_PASS frames="+frames+" sunViews="+(a-baseSun)+" pointViews="+(b-basePoint));getApplication().stop();stage=2;}}
 if(t>90)throw new Error("timeout");}catch(Throwable e){e.printStackTrace();System.exit(2);}}});}
}
