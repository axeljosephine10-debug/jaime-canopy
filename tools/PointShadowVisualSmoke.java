import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.app.state.ScreenshotAppState;
import com.jme3.light.PointLight;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.post.FilterPostProcessor;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.shape.Box;
import com.jme3.shadow.PointLightShadowRenderer;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;

/** Temporary controlled occluder and receiver isolate point-shadow rendering. */
public class PointShadowVisualSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-point-shadow-visual");PointShadowVisualSmoke app=new PointShadowVisualSmoke();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);app.setSettings(s);app.setShowSettings(false);app.start();}
    public void simpleInitApp(){super.simpleInitApp();ScreenshotAppState screen=new ScreenshotAppState("/tmp/","point-shadow");screen.setIsNumbered(false);getStateManager().attach(screen);getStateManager().attach(new BaseAppState(){long started;int step;PointLightShadowRenderer shadow;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);if(started==0){Field pause=MonkeyGame.class.getDeclaredField("manualPause");pause.setAccessible(true);pause.setBoolean(g,true);((Node)field(g,"actors")).setCullHint(Spatial.CullHint.Always);Node world=(Node)field(g,"world");Geometry floor=new Geometry("test-receiver",new Box(3,.1f,3));floor.setMaterial((com.jme3.material.Material)field(g,"planksMaterial"));floor.setLocalTranslation(150,30,0);world.attachChild(floor);Geometry box=new Geometry("test-occluder",new Box(.4f,.55f,.4f));box.setMaterial((com.jme3.material.Material)field(g,"wood"));box.setLocalTranslation(150,30.65f,0);world.attachChild(box);PointLight light=new PointLight(new Vector3f(149,32.4f,0),8);light.setColor(new ColorRGBA(3,2,1,1));getRootNode().addLight(light);shadow=(PointLightShadowRenderer)field(field(g,"graphicsState"),"lanternShadows");shadow.setLight(light);getViewPort().removeProcessor(shadow);getViewPort().removeProcessor((com.jme3.post.SceneProcessor)field(field(g,"graphicsState"),"sunShadows"));started=System.nanoTime();}getCamera().setLocation(new Vector3f(153,33,5));getCamera().lookAt(new Vector3f(150,30.2f,0),Vector3f.UNIT_Y);double t=(System.nanoTime()-started)*1e-9;
        if(step==0&&t>15){screen.setFileName("point-shadow-off");screen.takeScreenshot();step=1;}
        else if(step==1&&t>17){FilterPostProcessor post=(FilterPostProcessor)field(field(g,"graphicsState"),"postProcessor");getViewPort().removeProcessor(post);getViewPort().addProcessor(shadow);getViewPort().addProcessor(post);step=2;}
        else if(step==2&&t>20){screen.setFileName("point-shadow-on");screen.takeScreenshot();step=3;}
        else if(step==3&&t>22){System.out.println("POINT_SHADOW_CAPTURE_PASS");getApplication().stop();step=4;}
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
