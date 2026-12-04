import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.math.Vector3f;
import com.jme3.scene.*;
import com.jme3.renderer.queue.RenderQueue.ShadowMode;
import com.jme3.system.*;
import java.nio.file.*;
import java.lang.reflect.*;
import java.util.*;
public class ShadowPerformanceProbe extends Main {
 static Object f(Object o,String n)throws Exception{Field x=o.getClass().getDeclaredField(n);x.setAccessible(true);return x.get(o);}
 public static void main(String[] args)throws Exception{
  Path p=Path.of("/tmp/jaimecanopy-shadow-probe");Files.createDirectories(p);Files.writeString(p.resolve("graphics-settings.properties"),"sun=true\nlantern=false\nbloom=true\nfxaa=false\nambientOcclusion=1\nvsync=false\nfullscreen=false\noptimizedPipeline=true\nmotionBlur=false\n");
  System.setProperty("jaimecanopy.saveDir",p.toString());System.setProperty("jaimecanopy.skipMenu","true");
  ShadowPerformanceProbe app=new ShadowPerformanceProbe();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);s.setVSync(false);s.setFrameRate(-1);s.setUseJoysticks(false);app.setSettings(s);app.setShowSettings(false);app.start(JmeContext.Type.OffscreenSurface);
 }
 public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){
  long start=System.nanoTime(), phaseStart,last;int stage;ArrayList<Double> frames=new ArrayList<>();
  protected void initialize(Application a){} protected void cleanup(Application a){} protected void onEnable(){} protected void onDisable(){}
  void count(Spatial s,int[] c){if(s instanceof Geometry && s.getName()!=null && s.getName().startsWith("jaimecanopy-")){c[0]++;if(s.getShadowMode()==ShadowMode.Off)c[1]++;}if(s instanceof Node)for(Spatial child:((Node)s).getChildren())count(child,c);}
  public void update(float dt){try{long now=System.nanoTime();double elapsed=(now-start)*1e-9;MonkeyGame g=getStateManager().getState(MonkeyGame.class);Object graphics=f(g,"graphicsState");Object pipe=f(graphics,"customPipeline");if((Boolean)f(pipe,"disabled"))throw new Error("fallback");
   if(stage==0 && elapsed>15 && ((EnvironmentProbeControl)f(f(g,"skyState"),"skyProbe")).isReady() && f(pipe,"geometryPass")!=null){Field pause=MonkeyGame.class.getDeclaredField("manualPause");pause.setAccessible(true);pause.setBoolean(g,true);getGuiNode().setCullHint(Spatial.CullHint.Always);stage=1;phaseStart=now;}
   if(stage==1){getCamera().setLocation(new Vector3f(7.5f,15.7f,.5f));getCamera().lookAtDirection(new Vector3f(1,-.25f,0).normalizeLocal(),Vector3f.UNIT_Y);if(now-phaseStart>3_000_000_000L){stage=2;phaseStart=now;last=now;}}
   else if(stage==2){frames.add((now-last)/1e6);last=now;if(now-phaseStart>7_000_000_000L){int[] c={0,0};count((Spatial)f(g,"world"),c);Collections.sort(frames);System.out.println("SHADOW_BENCH median_ms="+frames.get(frames.size()/2)+" p95_ms="+frames.get((int)(frames.size()*.95))+" chunks="+c[0]+" off="+c[1]+" frames="+frames.size());stage=3;phaseStart=now;}}
   else if(stage==3){getCamera().setLocation(new Vector3f(47.5f,15.7f,.5f));if(now-phaseStart>2_000_000_000L){int[] c={0,0};count((Spatial)f(g,"world"),c);System.out.println("SHADOW_MOVED chunks="+c[0]+" off="+c[1]);getApplication().stop();stage=4;}}
   if(elapsed>100)throw new Error("timeout");}catch(Throwable e){e.printStackTrace();System.exit(2);}}
 });}
}
