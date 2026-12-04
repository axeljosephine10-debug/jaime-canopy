import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import java.lang.reflect.*;
import java.util.*;

/** A/B/A fixed-camera render comparison; does not modify game source or save files. */
public class SanctuaryProfile extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){SanctuaryProfile a=new SanctuaryProfile();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);s.setVSync(false);s.setFrameRate(-1);a.setSettings(s);a.setShowSettings(false);a.start();}
    @Override public void loseFocus() {}
    @Override public void simpleInitApp(){super.simpleInitApp();DisplayScreenshotAppState capture=new DisplayScreenshotAppState("docs/diagnostics/",System.getProperty("profile.output","sanctuary-profile"));getStateManager().attach(capture);getStateManager().attach(new BaseAppState(){long started,stageStart;int stage;List<Float> frames=new ArrayList<>();List<Spatial> distant=new ArrayList<>();boolean captured;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        void stats(String label){Collections.sort(frames);System.out.printf(Locale.ROOT,"SANCTUARY_SAMPLE %s count=%d median_ms=%.3f p95_ms=%.3f distant=%d%n",label,frames.size(),frames.get(frames.size()/2),frames.get((int)(frames.size()*.95)),distant.size());frames.clear();}
        public void update(float dt){try{if(started==0)started=System.nanoTime();double elapsed=(System.nanoTime()-started)*1e-9;MonkeyGame g=getStateManager().getState(MonkeyGame.class);
            if(stage==0 && elapsed>15 && ((EnvironmentProbeControl)field(field(g,"skyState"),"skyProbe")).isReady() && field(g,"bananaPlantPrototype")!=null){Field pause=MonkeyGame.class.getDeclaredField("manualPause");pause.setAccessible(true);pause.setBoolean(g,true);if(Boolean.getBoolean("profile.panorama")){getCamera().setLocation(new Vector3f(72f,21f,4f));getCamera().lookAt(new Vector3f(0,16,0),Vector3f.UNIT_Y);}else{getCamera().setLocation(new Vector3f(7.2f,16.1f,74.2f));getCamera().lookAt(new Vector3f(6.25f,14.5f,71.25f),Vector3f.UNIT_Y);}Object lighting=field(g,"lanternLighting");Method update=lighting.getClass().getDeclaredMethod("update",float.class,Vector3f.class,Vector3f.class);update.setAccessible(true);update.invoke(lighting,.016f,getCamera().getLocation(),((Vector3f)field(g,"pos")));stage=1;stageStart=System.nanoTime();}
            else if(stage>0){double t=(System.nanoTime()-stageStart)*1e-9;if(t>2 && dt>0)frames.add(dt*1000);if(t>3 && !captured){capture.takeScreenshot();captured=true;}if(t>=8){if(stage==1){stats("baseline-1");getRootNode().depthFirstTraversal(s->{if(s instanceof Geometry && ("foliage-details".equals(s.getName())||"canopy-vines".equals(s.getName())) && s.getWorldBound()!=null && s.getWorldBound().getCenter().distanceSquared(getCamera().getLocation())>60f*60f && s.getLocalCullHint()==Spatial.CullHint.Inherit){distant.add(s);s.setCullHint(Spatial.CullHint.Always);}});stage=2;}else if(stage==2){stats("far-details-hidden");for(Spatial s:distant)s.setCullHint(Spatial.CullHint.Inherit);stage=3;}else{stats("baseline-2");System.out.println("SANCTUARY_PROFILE_PASS");getApplication().stop();stage=4;return;}stageStart=System.nanoTime();captured=false;}}
            if(elapsed>80 && stage<4)throw new AssertionError("profile timed out");
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
