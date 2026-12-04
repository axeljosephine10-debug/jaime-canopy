import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import java.lang.management.ManagementFactory;
import java.lang.reflect.Method;
import java.util.Arrays;

/** Fixed-state CPU timing and render-thread allocation; excludes rendering and asset loading. */
public class GameplayUpdateBenchmark extends Main {
    public static void main(String[] args) {
        GameplayUpdateBenchmark app = new GameplayUpdateBenchmark();
        AppSettings settings = new AppSettings(true);
        settings.setAudioRenderer(null);
        settings.setFrameRate(60);
        app.setSettings(settings);
        app.setShowSettings(false);
        app.start(JmeContext.Type.Headless);
    }
    @Override public void simpleInitApp() {
        super.simpleInitApp();
        getStateManager().attach(new BaseAppState() {
            int frames;
            @Override protected void initialize(Application app) {}
            @Override protected void cleanup(Application app) {}
            @Override protected void onEnable() {}
            @Override protected void onDisable() {}
            void measure(MonkeyGame game, String name, Method method, boolean withDt) throws Exception {
                int warmup = 500, count = 2500;
                Object[] args = withDt ? new Object[]{0f} : new Object[]{};
                for (int i=0;i<warmup;i++) method.invoke(game,args);
                com.sun.management.ThreadMXBean bean=(com.sun.management.ThreadMXBean)ManagementFactory.getThreadMXBean();
                long thread=Thread.currentThread().getId();
                long before=bean.getThreadAllocatedBytes(thread);
                long[] samples=new long[count];
                for(int i=0;i<count;i++){long start=System.nanoTime();method.invoke(game,args);samples[i]=System.nanoTime()-start;}
                long bytes=bean.getThreadAllocatedBytes(thread)-before;
                Arrays.sort(samples);
                System.out.printf("GAMEPLAY_BENCH %s median_us=%.2f p95_us=%.2f bytes_per_call=%.1f%n",name,samples[count/2]/1000.0,samples[(int)(count*.95)]/1000.0,bytes/(double)count);
            }
            @Override public void update(float dt) {
                try {
                    if (++frames < 30) return;
                    MonkeyGame game=getStateManager().getState(MonkeyGame.class);
                    Method actors=MonkeyGame.class.getDeclaredMethod("updateActors",float.class);
                    Method hud=MonkeyGame.class.getDeclaredMethod("updateHud");
                    Method selection=MonkeyGame.class.getDeclaredMethod("updateVoxelSelection");
                    Method update=MonkeyGame.class.getDeclaredMethod("update",float.class);
                    for(Method m:new Method[]{actors,hud,selection,update})m.setAccessible(true);
                    game.onAction("two",true,0);
                    measure(game,"actors",actors,true);
                    measure(game,"hud",hud,false);
                    measure(game,"selection",selection,false);
                    measure(game,"full_update",update,true);
                    System.out.println("GAMEPLAY_BENCH_PASS fixed-state CPU only");
                    getApplication().stop();
                } catch(Throwable e){e.printStackTrace();System.exit(2);}
            }
        });
    }
}
