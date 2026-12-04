import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.math.Vector3f;
import com.jme3.post.FilterPostProcessor;
import com.jme3.post.filters.SoftBloomFilter;
import com.jme3.post.filters.KHRToneMapFilter;
import com.jme3.post.filters.FXAAFilter;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.util.List;

/** Fixed scene comparison of HDR bloom with the same renderer, lighting and camera. */
public class BloomComparison extends Main {
    static Object field(Object o, String name) throws Exception {
        Field f = o.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(o);
    }
    public static void main(String[] args) {
        System.setProperty("jaimecanopy.saveDir", "/tmp/jaimecanopy-bloom-comparison");
        System.setProperty("jaimecanopy.softBloom", "true");
        System.setProperty("jaimecanopy.altitudeHaze", "false");
        BloomComparison app = new BloomComparison(); AppSettings s = new AppSettings(true);
        s.setResolution(1280,720); s.setRenderer(AppSettings.LWJGL_OPENGL3); s.setAudioRenderer(null);
        app.setSettings(s); app.setShowSettings(false); app.start();
    }
    @Override public void simpleInitApp() {
        super.simpleInitApp();
        DisplayScreenshotAppState capture = new DisplayScreenshotAppState("docs/diagnostics/", "bloom-spawn-off");
        capture.setIsNumbered(false); getStateManager().attach(capture);
        getStateManager().attach(new BaseAppState() {
            long started; int stage; SoftBloomFilter bloom;
            protected void initialize(Application a) {} protected void cleanup(Application a) {}
            protected void onEnable() {} protected void onDisable() {}
            public void update(float dt) {
                try {
                    MonkeyGame g = getStateManager().getState(MonkeyGame.class);
                    if (started == 0) {
                        g.onAction("pause", true, 0); started = System.nanoTime();
                        FilterPostProcessor p = (FilterPostProcessor) field(field(g,"graphicsState"),"postProcessor");
                        if (p.getFilterList().size() != 3 || !(p.getFilterList().get(0) instanceof SoftBloomFilter)
                                || !(p.getFilterList().get(1) instanceof KHRToneMapFilter)
                                || !(p.getFilterList().get(2) instanceof FXAAFilter)) throw new AssertionError("filter order");
                        bloom = (SoftBloomFilter) p.getFilterList().get(0);
                        if (bloom.getNumSamplingPasses() != 4 || Math.abs(bloom.getGlowFactor() - .035f) > .0001f) throw new AssertionError("bloom settings");
                        bloom.setEnabled(false);
                    }
                    double t = (System.nanoTime()-started)*1e-9;
                    boolean ready = ((EnvironmentProbeControl)field(field(g,"skyState"),"skyProbe")).isReady()
                            && field(g,"hornetPrototype") != null && field(g,"bananaPlantPrototype") != null
                            && ((List<?>)field(field(g,"lanternLighting"),"lights")).size() == 6;
                    if (stage==0 && t>15 && ready) { capture.takeScreenshot(); stage=1; }
                    else if(stage==1 && t>18) { bloom.setEnabled(true); capture.setFileName("bloom-spawn-on"); capture.takeScreenshot(); stage=2; }
                    else if(stage==2 && t>21) { getCamera().setLocation(new Vector3f(9.0f,14.8f,.3f)); getCamera().lookAt(new Vector3f(10.5f,14.3f,1.3f),Vector3f.UNIT_Y); bloom.setEnabled(false); capture.setFileName("bloom-lantern-off"); stage=3; }
                    else if(stage==3 && t>23) { capture.takeScreenshot(); stage=4; }
                    else if(stage==4 && t>26) { bloom.setEnabled(true); capture.setFileName("bloom-lantern-on"); capture.takeScreenshot(); stage=5; }
                    else if(stage==5 && t>29) { System.out.println("BLOOM_COMPARISON_PASS order=Bloom,Khronos,FXAA passes=4 glow=.035"); getApplication().stop(); stage=6; }
                    if(t>50 && stage<5) throw new AssertionError("assets did not become ready");
                } catch(Throwable e) { e.printStackTrace(); System.exit(2); }
            }
        });
    }
}
