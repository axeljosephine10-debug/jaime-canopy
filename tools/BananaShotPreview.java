import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.material.Material;
import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.VertexBuffer;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/** Comparison of the old banana and the new projectile under the game's lighting. */
public class BananaShotPreview extends Main {
    static Object field(Object o,String name)throws Exception { Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o); }
    static void check(boolean value,String why){if(!value)throw new AssertionError(why);}
    public static void main(String[] args) {
        System.setProperty("jaimecanopy.saveDir", "/tmp/jaimecanopy-banana-shot-preview");
        BananaShotPreview app=new BananaShotPreview(); AppSettings s=new AppSettings(true);
        s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);
        app.setSettings(s);app.setShowSettings(false);app.start();
    }
    @Override public void simpleInitApp() {
        super.simpleInitApp();
        DisplayScreenshotAppState capture=new DisplayScreenshotAppState("docs/diagnostics/","banana-shot-comparison-2026-12-03");
        capture.setIsNumbered(false);getStateManager().attach(capture);
        getStateManager().attach(new BaseAppState(){
            long started, captured; boolean staged;
            protected void initialize(Application app){} protected void cleanup(Application app){}
            protected void onEnable(){} protected void onDisable(){}
            public void update(float dt) {try {
                MonkeyGame game=getStateManager().getState(MonkeyGame.class);
                if(started==0){Field p=MonkeyGame.class.getDeclaredField("manualPause");p.setAccessible(true);p.setBoolean(game,true);started=System.nanoTime();}
                double seconds=(System.nanoTime()-started)*1e-9;
                if(seconds>15 && !staged && ((EnvironmentProbeControl)field(field(game,"skyState"),"skyProbe")).isReady() && field(game,"bananaShotPrototype")!=null){
                    Method oldMethod=MonkeyGame.class.getDeclaredMethod("bananaModel"),newMethod=MonkeyGame.class.getDeclaredMethod("bananaShotModel");
                    oldMethod.setAccessible(true);newMethod.setAccessible(true);
                    Node old=(Node)oldMethod.invoke(game), next=(Node)newMethod.invoke(game);
                    Vector3f center=getCamera().getLocation().add(getCamera().getDirection().mult(1.7f));
                    old.setLocalTranslation(center.add(getCamera().getLeft().mult(.45f)));
                    next.setLocalTranslation(center.add(getCamera().getLeft().mult(-.45f)));
                    old.rotate(0,FastMath.HALF_PI,0);next.rotate(0,FastMath.HALF_PI,0);
                    getRootNode().attachChild(old);getRootNode().attachChild(next);
                    List<Geometry> geometry=new ArrayList<>();jme3tools.optimize.GeometryBatchFactory.gatherGeoms(next,geometry);
                    check(geometry.size()==1,"expected one banana mesh: "+geometry.size());
                    Geometry banana=geometry.get(0); Material m=banana.getMaterial();
                    check(banana.getMesh().getBuffer(VertexBuffer.Type.Tangent)!=null,"missing normal-map tangents");
                    System.out.println("BANANA_MATERIAL " + m.getParams());
                    check(m.getParam("BaseColorMap")!=null && m.getParam("NormalMap")!=null && (m.getParam("RoughnessMap")!=null || m.getParam("MetallicRoughnessMap")!=null),"missing PBR maps");
                    System.out.println("BANANA_SHOT_ASSET triangles="+banana.getMesh().getTriangleCount()+" pbr=true tangent=true");
                    staged=true;capture.takeScreenshot();captured=System.nanoTime();
                }
                if(captured!=0 && System.nanoTime()-captured>2_000_000_000L){System.out.println("BANANA_SHOT_PREVIEW_PASS");getApplication().stop();}
                if(seconds>45 && !staged)throw new AssertionError("probe or banana not ready");
            }catch(Throwable e){e.printStackTrace();System.exit(2);}}
        });
    }
}
