import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import java.lang.reflect.*;
import java.util.*;

/** CPU-only fixed-step comparison with all nine lanterns detached in an isolated world. */
public class DynamicLanternLoadProfile extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){DynamicLanternLoadProfile a=new DynamicLanternLoadProfile();AppSettings s=new AppSettings(true);s.setAudioRenderer(null);s.setFrameRate(60);a.setSettings(s);a.setShowSettings(false);a.start(JmeContext.Type.Headless);}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){long started;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{if(started==0)started=System.nanoTime();MonkeyGame game=getStateManager().getState(MonkeyGame.class);Object lighting=field(game,"lanternLighting");List<?> lights=(List<?>)field(lighting,"lights");if(lights.size()<9){if(System.nanoTime()-started>40_000_000_000L)throw new AssertionError("models did not load");return;}
            List<Double> before=new ArrayList<>(),after=new ArrayList<>();for(int i=0;i<80;i++){long n=System.nanoTime();game.update(1f/60f);if(i>=20)before.add((System.nanoTime()-n)/1e6);}
            Class<?> hitClass=Class.forName("com.mygame.LanternLighting$Hit");Constructor<?> hit=hitClass.getDeclaredConstructor(int.class);hit.setAccessible(true);Method strike=lighting.getClass().getDeclaredMethod("strike",hitClass,Vector3f.class,Vector3f.class);strike.setAccessible(true);Node fixtures=(Node)field(lighting,"lanterns");for(int i=0;i<Integer.getInteger("lantern.count",9);i++){Vector3f at=fixtures.getChild(i).getLocalTranslation().add(0,.35f,0);strike.invoke(lighting,hit.newInstance(i),at,new Vector3f(2,0,3));}
            long initial=System.nanoTime();game.update(1f/60f);double first=(System.nanoTime()-initial)/1e6;Object physics=field(lighting,"physics");int staticCount=((Map<?,?>)field(physics,"terrain")).size();for(int i=0;i<80;i++){long n=System.nanoTime();game.update(1f/60f);if(i>=20)after.add((System.nanoTime()-n)/1e6);}Collections.sort(before);Collections.sort(after);System.out.printf(Locale.ROOT,"LANTERN_LOAD first_ms=%.3f static_chunks=%d before_median=%.3f after_median=%.3f after_p95=%.3f%n",first,staticCount,before.get(before.size()/2),after.get(after.size()/2),after.get((int)(after.size()*.95)));System.out.println("LANTERN_LOAD_PASS");getApplication().stop();
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
