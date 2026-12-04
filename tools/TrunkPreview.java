import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

/** Fixed-camera comparison between generator 7 and generator 8 trunks. */
public class TrunkPreview extends Main {
    static Object field(Object o, String name) throws Exception {
        Field f=o.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(o);
    }
    public static void main(String[] args) {
        System.setProperty("jaimecanopy.saveDir", "/tmp/jaimecanopy-trunk-preview");
        TrunkPreview app=new TrunkPreview(); AppSettings s=new AppSettings(true);
        s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);
        app.setSettings(s);app.setShowSettings(false);app.start();
    }
    @Override public void simpleInitApp() {
        super.simpleInitApp();
        int version=Integer.getInteger("trunk.version",8);
        DisplayScreenshotAppState capture=new DisplayScreenshotAppState("docs/diagnostics/","trunk-"+version+"-upper");
        capture.setIsNumbered(false);getStateManager().attach(capture);
        getStateManager().attach(new BaseAppState() {
            long started, first; int stage;
            protected void initialize(Application a){} protected void cleanup(Application a){}
            protected void onEnable(){} protected void onDisable(){}
            public void update(float dt) {
                try {
                    MonkeyGame g=getStateManager().getState(MonkeyGame.class);
                    if(started==0){
                        g.onAction("pause",true,0);
                        if(version!=8){Method reset=MonkeyGame.class.getDeclaredMethod("reset",int.class);reset.setAccessible(true);reset.invoke(g,version);}
                        started=System.nanoTime();
                        System.out.println("TRUNK_WORLD version="+version+" voxels="+((Map<?,?>)field(g,"blocks")).size());
                    }
                    if(stage<2){getCamera().setLocation(new Vector3f(14f,16.3f,6f));getCamera().lookAt(new Vector3f(22f,20f,0f),Vector3f.UNIT_Y);}
                    else {getCamera().setLocation(new Vector3f(14f,13.7f,8f));getCamera().lookAt(new Vector3f(22f,8f,0f),Vector3f.UNIT_Y);}
                    double t=(System.nanoTime()-started)*1e-9;
                    boolean ready=((EnvironmentProbeControl)field(field(g,"skyState"),"skyProbe")).isReady() && field(g,"hornetPrototype")!=null && field(g,"bananaPlantPrototype")!=null && ((List<?>)field(field(g,"lanternLighting"),"lights")).size()==6;
                    if(stage==0 && t>15 && ready){capture.takeScreenshot();first=System.nanoTime();stage=1;}
                    else if(stage==1 && System.nanoTime()-first>2_000_000_000L){capture.setFileName("trunk-"+version+"-lower");stage=2;first=System.nanoTime();}
                    else if(stage==2 && System.nanoTime()-first>1_000_000_000L){capture.takeScreenshot();stage=3;first=System.nanoTime();}
                    else if(stage==3 && System.nanoTime()-first>2_000_000_000L){System.out.println("TRUNK_PREVIEW_PASS version="+version);getApplication().stop();stage=4;}
                    if(t>60 && stage==0)throw new AssertionError("assets did not load");
                }catch(Throwable e){e.printStackTrace();System.exit(2);}
            }
        });
    }
}
