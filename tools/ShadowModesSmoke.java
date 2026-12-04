import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.shadow.DirectionalLightShadowRenderer;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;

/** Checks the production shadow setup and its inheritance after a chunk edit. */
public class ShadowModesSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-shadow-mode");ShadowModesSmoke app=new ShadowModesSmoke();AppSettings settings=new AppSettings(true);settings.setResolution(960,540);settings.setRenderer(AppSettings.LWJGL_OPENGL3);settings.setAudioRenderer(null);app.setSettings(settings);app.setShowSettings(false);app.start();}
    public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int frames;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{if(++frames<30)return;MonkeyGame g=getStateManager().getState(MonkeyGame.class);Node world=(Node)field(g,"world");if(world.getShadowMode()!=RenderQueue.ShadowMode.CastAndReceive)throw new AssertionError("world does not cast/receive shadows");DirectionalLightShadowRenderer shadow=(DirectionalLightShadowRenderer)field(field(g,"graphicsState"),"sunShadows");if(shadow==null||shadow.getLight()!=field(field(g,"graphicsState"),"sun")||shadow.getNumShadowMaps()!=2||shadow.getShadowMapSize()!=512||shadow.getShadowZExtend()!=0f||shadow.getShadowZFadeLength()!=0f||Math.abs(shadow.getShadowIntensity()-(Boolean.parseBoolean(System.getProperty("jaimecanopy.night","true"))?.60f:.32f))>.001f)throw new AssertionError("incorrect sun shadow budget");int[] blocks={0}, details={0};world.depthFirstTraversal(s->{if(s instanceof com.jme3.scene.Geometry){if(s.getName().startsWith("jaimecanopy-")){if(s.getShadowMode()!=RenderQueue.ShadowMode.CastAndReceive)throw new AssertionError("voxel must retain shadow participation");blocks[0]++;}if(s.getName().equals("foliage-details")){if(s.getShadowMode()!=RenderQueue.ShadowMode.Off)throw new AssertionError("foliage cards cast shadows");details[0]++;}}});if(blocks[0]==0||details[0]==0)throw new AssertionError("scene missing geometry");System.out.println("SHADOW_MODES_PASS: stable voxel shadows, foliage cards off, two full-frustum sun cascades");getApplication().stop();}catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
