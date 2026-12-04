import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.light.PointLight;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.shadow.PointLightShadowRenderer;
import com.jme3.system.AppSettings;
import java.lang.reflect.*;
import java.util.*;
import java.util.function.Predicate;

/** Tests model, light and shadow ownership as a support voxel is removed and restored. */
public class LanternSupportSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    public static void main(String[] args){LanternSupportSmoke a=new LanternSupportSmoke();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
    public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){long started;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        @SuppressWarnings("unchecked") public void update(float dt){try{
            if(started==0)started=System.nanoTime();MonkeyGame g=getStateManager().getState(MonkeyGame.class);Object lighting=field(g,"lanternLighting");Node fixtures=(Node)field(lighting,"lanterns");List<PointLight> lights=(List<PointLight>)field(lighting,"lights");if(lights.size()<9){if(System.nanoTime()-started>20000000000L)throw new AssertionError("models did not load");return;}
            Spatial fixture=fixtures.getChild(0);PointLight light=lights.get(0);PointLightShadowRenderer shadow=(PointLightShadowRenderer)field(field(g,"graphicsState"),"lanternShadows");check(light.isEnabled() && fixture.getLocalCullHint()!=Spatial.CullHint.Always,"supported lantern hidden");
            Method update=lighting.getClass().getDeclaredMethod("update",float.class,Vector3f.class,Vector3f.class);update.setAccessible(true);update.invoke(lighting,.016f,light.getPosition(),new Vector3f(100,100,100));check(shadow.getLight()==light,"nearby lantern not selected for shadow");
            Class<?> cell=Class.forName("com.mygame.terrain.Cell");Method at=cell.getDeclaredMethod("at",Vector3f.class);at.setAccessible(true);Object key=at.invoke(null,fixture.getLocalTranslation().add(0,-.02f,0));Map<Object,Integer> blocks=(Map<Object,Integer>)field(g,"blocks");Integer type=blocks.remove(key);check(type!=null,"support absent");
            Method support=MonkeyGame.class.getDeclaredMethod("decorSupported",Vector3f.class);support.setAccessible(true);Predicate<Vector3f> predicate=p->{try{return (Boolean)support.invoke(g,p);}catch(Exception e){throw new RuntimeException(e);}};Method refresh=lighting.getClass().getDeclaredMethod("refresh",Predicate.class);refresh.setAccessible(true);refresh.invoke(lighting,predicate);update.invoke(lighting,.016f,light.getPosition(),new Vector3f(100,100,100));check(light.isEnabled() && ((boolean[])field(lighting,"detached"))[0] && shadow.getLight()==light,"unsupported fixture did not detach");
            blocks.put(key,type);refresh.invoke(lighting,predicate);update.invoke(lighting,.016f,light.getPosition(),new Vector3f(100,100,100));check(light.isEnabled() && ((boolean[])field(lighting,"detached"))[0] && shadow.getLight()==light,"restored support reattached fixture");
            System.out.println("LANTERN_SUPPORT_PASS fixtures detach on support removal and retain their moving light and shadow");getApplication().stop();
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
