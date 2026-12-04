import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.LostFocusBehavior;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.math.Vector3f;
import com.jme3.post.SceneProcessor;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Alternates actual shadow passes within one warm, active fixed-camera scene. */
public class LeafShadowProfile extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){LeafShadowProfile a=new LeafShadowProfile();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);s.setVSync(false);s.setFrameRate(-1);a.setLostFocusBehavior(LostFocusBehavior.Disabled);a.setSettings(s);a.setShowSettings(false);a.start();}
    @Override public void loseFocus() {}
    @Override public void simpleInitApp(){super.simpleInitApp();DisplayScreenshotAppState capture=new DisplayScreenshotAppState("docs/diagnostics/","leaf-shadow-cost");getStateManager().attach(capture);getStateManager().attach(new BaseAppState(){
        final String[] modes={"both","leaves-off","both","distance-8","both"};int phase=-1;long started,phaseStart;boolean captured;List<Float> frames=new ArrayList<>();SceneProcessor point,sun,post;java.util.Map<com.jme3.scene.Spatial,com.jme3.renderer.queue.RenderQueue.ShadowMode> originals=new java.util.IdentityHashMap<>();
        protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        void setMode(String mode){com.jme3.shadow.DirectionalLightShadowRenderer shadow=(com.jme3.shadow.DirectionalLightShadowRenderer)sun;float distance=mode.equals("distance-8")?8f:16f;shadow.setShadowZExtend(distance);shadow.setShadowZFadeLength(distance*.25f);for(java.util.Map.Entry<com.jme3.scene.Spatial,com.jme3.renderer.queue.RenderQueue.ShadowMode> entry:originals.entrySet())entry.getKey().setShadowMode(mode.equals("leaves-off")?com.jme3.renderer.queue.RenderQueue.ShadowMode.Receive:entry.getValue());}
        public void update(float dt){try{if(started==0)started=System.nanoTime();double elapsed=(System.nanoTime()-started)*1e-9;MonkeyGame g=getStateManager().getState(MonkeyGame.class);
            if(phase<0){if(elapsed<15 || !((EnvironmentProbeControl)field(field(g,"skyState"),"skyProbe")).isReady() || ((List<?>)field(field(g,"lanternLighting"),"lights")).size()<9)return;point=(SceneProcessor)field(field(g,"graphicsState"),"lanternShadows");sun=(SceneProcessor)field(field(g,"graphicsState"),"sunShadows");post=(SceneProcessor)field(field(g,"graphicsState"),"postProcessor");((com.jme3.scene.Node)field(g,"world")).depthFirstTraversal(spatial->{if(spatial instanceof com.jme3.scene.Geometry && ("jaimecanopy-2".equals(spatial.getName()) || "jaimecanopy-3".equals(spatial.getName())))originals.put(spatial,spatial.getLocalShadowMode());});System.out.println("LEAF_SHADOW_TARGETS "+originals.size());phase=0;setMode(modes[phase]);phaseStart=System.nanoTime();}
            Vector3f p=(Vector3f)field(g,"pos");p.set(-69.3f,24.01f,2.7f);((Vector3f)field(g,"velocity")).set(0,0,0);getCamera().setLocation(p.add(0,1.65f,0));getCamera().lookAt(new Vector3f(-67.4f,24.8f,4.6f),Vector3f.UNIT_Y);
            double t=(System.nanoTime()-phaseStart)*1e-9;if(t>1.5 && dt>0)frames.add(dt*1000f);if(t>3 && !captured){capture.takeScreenshot();captured=true;}if(t<6)return;
            Collections.sort(frames);if(frames.size()<20)throw new AssertionError("too few frames");System.out.printf(Locale.ROOT,"LEAF_SHADOW_COST mode=%s phase=%d n=%d median_ms=%.3f p95_ms=%.3f%n",modes[phase],phase,frames.size(),frames.get(frames.size()/2),frames.get((int)(frames.size()*.95)));frames.clear();captured=false;if(++phase==modes.length){setMode("both");System.out.println("LEAF_SHADOW_COST_PASS");getApplication().stop();}else{setMode(modes[phase]);phaseStart=System.nanoTime();}
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
