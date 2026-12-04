import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import java.lang.reflect.Method;
import java.util.Arrays;

/** Measures the existing gameplay ray, excluding rendering and game updates. */
public class VineRayBudget extends Main {
 public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-vine-ray-budget");VineRayBudget app=new VineRayBudget();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);app.setSettings(s);app.setShowSettings(false);app.start();}
 public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int frames;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
 public void update(float dt){if(++frames<60)return;try{MonkeyGame game=getStateManager().getState(MonkeyGame.class);Method hit=MonkeyGame.class.getDeclaredMethod("hit",float.class);hit.setAccessible(true);getCamera().lookAtDirection(new Vector3f(0,1,-1).normalizeLocal(),Vector3f.UNIT_Y);for(int i=0;i<200;i++)hit.invoke(game,38f);long[] samples=new long[1000];for(int i=0;i<samples.length;i++){long start=System.nanoTime();hit.invoke(game,38f);samples[i]=System.nanoTime()-start;}Arrays.sort(samples);System.out.printf("VINE_RAY_BUDGET median_ms=%.4f p95_ms=%.4f hit=%s%n",samples[500]/1e6,samples[950]/1e6,hit.invoke(game,38f)!=null);getApplication().stop();}catch(Throwable e){e.printStackTrace();System.exit(2);}}
 });}
}
