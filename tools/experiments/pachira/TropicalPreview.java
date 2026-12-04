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
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/** Fixed camera comparison of sparse 3D leaf sprays on editable canopy voxels. */
public class TropicalPreview extends Main {
    static Object field(Object o,String name)throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-tropical-preview");System.setProperty("jaimecanopy.tropicalSprays","true");TropicalPreview a=new TropicalPreview();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
    @Override public void simpleInitApp(){super.simpleInitApp();DisplayScreenshotAppState capture=new DisplayScreenshotAppState("docs/diagnostics/","tropical-canopy-off");capture.setIsNumbered(false);getStateManager().attach(capture);getStateManager().attach(new BaseAppState(){long started,last;int stage;List<Geometry> sprays=new ArrayList<>();
        protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        void visible(boolean show){for(Geometry g:sprays)g.setCullHint(show?Spatial.CullHint.Inherit:Spatial.CullHint.Always);}
        public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);if(started==0){g.onAction("pause",true,0);((Node)field(g,"actors")).setCullHint(Spatial.CullHint.Always);((Node)field(g,"world")).depthFirstTraversal(s->{if(s instanceof Geometry && s.getName().equals("tropical-sprays"))sprays.add((Geometry)s);});int tri=0;for(Geometry s:sprays)tri+=s.getMesh().getTriangleCount();if(sprays.isEmpty())throw new AssertionError("no sprays generated");System.out.println("TROPICAL_MESHES chunks="+sprays.size()+" tris="+tri);visible(false);started=System.nanoTime();}double t=(System.nanoTime()-started)*1e-9;boolean ready=((EnvironmentProbeControl)field(field(g,"skyState"),"skyProbe")).isReady() && field(g,"hornetPrototype")!=null && field(g,"bananaPlantPrototype")!=null;
            if(stage<2){getCamera().setLocation(new Vector3f(14,19,20));getCamera().lookAt(new Vector3f(0,25,0),Vector3f.UNIT_Y);}else{getCamera().setLocation(new Vector3f(8,23,9));getCamera().lookAt(new Vector3f(0,25,0),Vector3f.UNIT_Y);}
            if(stage==0 && t>15 && ready){capture.takeScreenshot();last=System.nanoTime();stage=1;}
            else if(stage==1 && System.nanoTime()-last>2_000_000_000L){visible(true);capture.setFileName("tropical-canopy-on");capture.takeScreenshot();last=System.nanoTime();stage=2;}
            else if(stage==2 && System.nanoTime()-last>2_000_000_000L){visible(false);capture.setFileName("tropical-close-off");capture.takeScreenshot();last=System.nanoTime();stage=3;}
            else if(stage==3 && System.nanoTime()-last>2_000_000_000L){visible(true);capture.setFileName("tropical-close-on");capture.takeScreenshot();last=System.nanoTime();stage=4;}
            else if(stage==4 && System.nanoTime()-last>2_000_000_000L){System.out.println("TROPICAL_PREVIEW_PASS");stage=5;getApplication().stop();}
            if(t>60 && stage==0)throw new AssertionError("scene not ready");
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
