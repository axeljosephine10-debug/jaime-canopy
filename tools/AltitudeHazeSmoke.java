import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.material.Material;
import com.jme3.math.Matrix4f;
import com.jme3.math.Vector3f;
import com.jme3.post.Filter;
import com.jme3.post.FilterPostProcessor;
import com.jme3.post.SceneProcessor;
import com.jme3.post.filters.KHRToneMapFilter;
import com.jme3.post.filters.SoftBloomFilter;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Checks the rendered haze filter follows movement and uses the existing HDR sky. */
public class AltitudeHazeSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-haze-smoke");System.setProperty("jaimecanopy.altitudeHaze","true");AltitudeHazeSmoke a=new AltitudeHazeSmoke();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int stage,frames;Filter haze;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);if(stage==0 && ++frames>20){g.onAction("pause",true,0);FilterPostProcessor p=(FilterPostProcessor)field(field(g,"graphicsState"),"postProcessor");if(p.getFilterList().size()!=4||!p.getFilterList().get(0).getClass().getSimpleName().equals("AltitudeHazeFilter")||!(p.getFilterList().get(1) instanceof SoftBloomFilter)||!(p.getFilterList().get(2) instanceof KHRToneMapFilter))throw new AssertionError("filter ordering");for(SceneProcessor proc:getGuiViewPort().getProcessors())if(proc instanceof FilterPostProcessor)throw new AssertionError("GUI filter");haze=p.getFilterList().get(0);getCamera().setLocation(new Vector3f(24,7,-18));getCamera().lookAtDirection(new Vector3f(-1,.35f,.2f).normalizeLocal(),Vector3f.UNIT_Y);stage=1;frames=0;}
        else if(stage==1 && ++frames>10){Method m=haze.getClass().getDeclaredMethod("getMaterial");m.setAccessible(true);Material material=(Material)m.invoke(haze);Matrix4f actual=(Matrix4f)material.getParam("InverseViewProjection").getValue();Matrix4f expected=getCamera().getViewProjectionMatrix().invert();for(int row=0;row<4;row++)for(int col=0;col<4;col++)if(Math.abs(actual.get(row,col)-expected.get(row,col))>.0005f)throw new AssertionError("camera matrix stale");Vector3f pos=(Vector3f)material.getParam("CameraPosition").getValue();if(pos.distance(getCamera().getLocation())>.001f || material.getParam("SkyTexture")==null || material.getParam("DepthTexture")==null)throw new AssertionError("camera, sky or depth missing");System.out.println("ALTITUDE_HAZE_PASS camera matrix, depth, HDR sky, ordering and GUI separation");stage=2;getApplication().stop();}}
        catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
