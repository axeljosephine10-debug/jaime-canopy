import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.LostFocusBehavior;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.shadow.DirectionalLightShadowRenderer;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Alternates sun-shadow distances within one loaded, fixed camera scene. */
public class SunShadowDistanceBenchmark extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){SunShadowDistanceBenchmark app=new SunShadowDistanceBenchmark();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);s.setVSync(false);s.setFrameRate(-1);app.setLostFocusBehavior(LostFocusBehavior.Disabled);app.setSettings(s);app.setShowSettings(false);app.start();}
    @Override public void simpleInitApp(){super.simpleInitApp();
        DisplayScreenshotAppState capture=new DisplayScreenshotAppState("docs/diagnostics/","shadow-distance-house");getStateManager().attach(capture);
        getStateManager().attach(new BaseAppState(){
            final float[] distances={26,16,26,16};final List<Float> samples=new ArrayList<>();int phase=-1;long start,phaseStart;boolean captured;
            protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
            public void update(float dt){try{
                MonkeyGame game=getStateManager().getState(MonkeyGame.class);
                if(start==0){start=System.nanoTime();Field pause=game.getClass().getDeclaredField("manualPause");pause.setAccessible(true);pause.setBoolean(game,true);}
                long now=System.nanoTime();
                if(phase<0){if((now-start)*1e-9<15||!((EnvironmentProbeControl)field(field(game,"skyState"),"skyProbe")).isReady())return;
                    getCamera().setLocation(new com.jme3.math.Vector3f(22.5f,15.66f,6.5f));
                    getCamera().lookAtDirection(new com.jme3.math.Vector3f(0,0,-1),com.jme3.math.Vector3f.UNIT_Y);
                    Object lights=field(game,"lanternLighting");java.lang.reflect.Method update=lights.getClass().getDeclaredMethod("update",float.class,com.jme3.math.Vector3f.class,com.jme3.math.Vector3f.class);update.setAccessible(true);update.invoke(lights,0f,getCamera().getLocation(),((com.jme3.math.Vector3f)field(game,"pos")));
                    phase=0;phaseStart=now;}
                DirectionalLightShadowRenderer shadow=(DirectionalLightShadowRenderer)field(field(game,"graphicsState"),"sunShadows");
                float distance=distances[phase];shadow.setShadowZExtend(distance);shadow.setShadowZFadeLength(Math.min(6f,distance*.25f));
                double seconds=(now-phaseStart)*1e-9;
                if(seconds>1 && dt>0)samples.add(dt*1000f);
                if(seconds>2 && phase<2 && !captured){capture.takeScreenshot();captured=true;}
                if(seconds<5)return;
                Collections.sort(samples);int n=samples.size();check(n>20,"insufficient frames");
                System.out.printf("SUN_DISTANCE distance=%.0f phase=%d frames=%d median_ms=%.3f p95_ms=%.3f%n",distance,phase,n,samples.get(n/2),samples.get((int)(n*.95)));
                samples.clear();captured=false;phaseStart=now;
                if(++phase==distances.length){System.out.println("SUN_DISTANCE_PASS alternating fixed-camera scene");getApplication().stop();}
            }catch(Throwable e){e.printStackTrace();System.exit(2);}}
            void check(boolean b,String why){if(!b)throw new AssertionError(why);}
        });
    }
}
