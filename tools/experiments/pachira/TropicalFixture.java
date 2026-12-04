import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import java.lang.reflect.*;

/** Shows one genuine extracted spray in isolation to diagnose texture and geometry. */
public class TropicalFixture extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-tropical-fixture");TropicalFixture a=new TropicalFixture();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
    @Override public void simpleInitApp(){super.simpleInitApp();DisplayScreenshotAppState capture=new DisplayScreenshotAppState("docs/diagnostics/","tropical-fixture");capture.setIsNumbered(false);getStateManager().attach(capture);getStateManager().attach(new BaseAppState(){long started,last;int stage;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);if(started==0){g.onAction("pause",true,0);((Node)field(g,"world")).setCullHint(Spatial.CullHint.Always);((Node)field(g,"actors")).setCullHint(Spatial.CullHint.Always);
            Class<?> builder=Class.forName("com.mygame.TropicalSprays"), surface=Class.forName("com.mygame.terrain.FoliageDetails$Surface");Constructor<?> constructor=builder.getDeclaredConstructor(com.jme3.asset.AssetManager.class);constructor.setAccessible(true);Object t=constructor.newInstance(getAssetManager());Object proxy=Proxy.newProxyInstance(surface.getClassLoader(),new Class<?>[]{surface},(o,m,args)->m.getName().equals("leaf") ? ((int)args[0]==0 && (int)args[1]==0 && (int)args[2]==0) : true);Method build=builder.getDeclaredMethod("build",int.class,int.class,int.class,int.class,surface);build.setAccessible(true);Geometry geom=(Geometry)build.invoke(t,0,0,0,1,proxy);if(geom==null)throw new AssertionError("no fixture");geom.setLocalTranslation(0,20,0);getRootNode().attachChild(geom);started=System.nanoTime();}
            getCamera().setLocation(new Vector3f(0,21.5f,1.8f));getCamera().lookAt(new Vector3f(0,19.74f,0),Vector3f.UNIT_Y);double t=(System.nanoTime()-started)*1e-9;if(stage==0 && t>15 && ((EnvironmentProbeControl)field(field(g,"skyState"),"skyProbe")).isReady()){capture.takeScreenshot();last=System.nanoTime();stage=1;}else if(stage==1 && System.nanoTime()-last>2_000_000_000L){System.out.println("TROPICAL_FIXTURE_PASS");stage=2;getApplication().stop();}}
        catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
