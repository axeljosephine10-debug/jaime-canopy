import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.app.state.ScreenshotAppState;
import com.jme3.light.DirectionalLight;
import com.jme3.math.Vector3f;
import com.jme3.post.FilterPostProcessor;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.shadow.DirectionalLightShadowRenderer;
import com.jme3.shadow.EdgeFilteringMode;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Fixed camera comparison of local directional shadows and inherited voxel shadow modes. */
public class SunShadowPreview extends Main {
    static Object field(Object o,String n)throws Exception { Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o); }
    public static void main(String[] args) { System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-sun-shadow");SunShadowPreview a=new SunShadowPreview();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);s.setVSync(false);s.setFrameRate(-1);a.setSettings(s);a.setShowSettings(false);a.start(); }
    public void simpleInitApp() { super.simpleInitApp();ScreenshotAppState screen=new ScreenshotAppState("/tmp/","sun-shadow");screen.setIsNumbered(false);getStateManager().attach(screen);getStateManager().attach(new BaseAppState(){long started;int step;boolean pointSet;List<Float> before=new ArrayList<>(),after=new ArrayList<>();protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        void stats(String name,List<Float> frames){Collections.sort(frames);System.out.printf("SUN_SHADOW_%s frames=%d median_ms=%.3f p95_ms=%.3f%n",name,frames.size(),frames.get(frames.size()/2),frames.get((int)(frames.size()*.95)));}
        public void update(float dt){try{MonkeyGame game=getStateManager().getState(MonkeyGame.class);if(started==0){Field pause=MonkeyGame.class.getDeclaredField("manualPause");pause.setAccessible(true);pause.setBoolean(game,true);((Node)field(game,"actors")).setCullHint(Spatial.CullHint.Always);DirectionalLightShadowRenderer existing=(DirectionalLightShadowRenderer)field(field(game,"graphicsState"),"sunShadows");getViewPort().removeProcessor(existing);((Node)field(game,"world")).setShadowMode(RenderQueue.ShadowMode.Off);started=System.nanoTime();}getCamera().setLocation(new Vector3f(27,16.3f,5));getCamera().lookAt(new Vector3f(22,16.2f,0),Vector3f.UNIT_Y);double t=(System.nanoTime()-started)*1e-9;
        if(!pointSet && t>7){Object lighting=field(game,"lanternLighting");java.util.List<?> lights=(java.util.List<?>)field(lighting,"lights");if(lights.size()==6){((com.jme3.shadow.PointLightShadowRenderer)field(field(game,"graphicsState"),"lanternShadows")).setLight((com.jme3.light.PointLight)lights.get(1));pointSet=true;System.out.println("POINT_SHADOW_ACTIVE");}}if(t>10&&t<15&&dt>0)before.add(dt*1000);if(t>20&&t<28&&dt>0)after.add(dt*1000);
        if(step==0&&t>15){System.out.println("WORLD_SHADOW_BEFORE="+((Node)field(game,"world")).getShadowMode());screen.setFileName("sun-shadow-before");screen.takeScreenshot();step=1;}
        else if(step==1&&t>17){((Node)field(game,"world")).setShadowMode(RenderQueue.ShadowMode.CastAndReceive);DirectionalLightShadowRenderer shadows=(DirectionalLightShadowRenderer)field(field(game,"graphicsState"),"sunShadows");FilterPostProcessor post=(FilterPostProcessor)field(field(game,"graphicsState"),"postProcessor");getViewPort().removeProcessor(post);getViewPort().addProcessor(shadows);getViewPort().addProcessor(post);step=2;}
        else if(step==2&&t>28){stats("BEFORE",before);stats("AFTER",after);screen.setFileName("sun-shadow-after");screen.takeScreenshot();step=3;}
        else if(step==3&&t>30){System.out.println("SUN_SHADOW_PREVIEW_PASS");getApplication().stop();step=4;}
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
