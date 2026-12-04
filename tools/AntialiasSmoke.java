import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.post.FilterPostProcessor;
import com.jme3.post.filters.FXAAFilter;
import com.jme3.post.filters.KHRToneMapFilter;
import com.jme3.post.filters.SoftBloomFilter;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
/** Verifies the production postprocess filter order on a real renderer. */
public class AntialiasSmoke extends Main {
    public static void main(String[] args) { System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-aa-smoke"); AntialiasSmoke a=new AntialiasSmoke(); AppSettings s=new AppSettings(true); s.setResolution(960,540); s.setRenderer(AppSettings.LWJGL_OPENGL3); s.setAudioRenderer(null); a.setSettings(s); a.setShowSettings(false); a.start(); }
    public void simpleInitApp() { super.simpleInitApp(); getStateManager().attach(new BaseAppState() {
        int frames; protected void initialize(Application a){} protected void cleanup(Application a){} protected void onEnable(){} protected void onDisable(){}
        public void update(float dt) { try { if(++frames<30)return; MonkeyGame game=getStateManager().getState(MonkeyGame.class); Field owner=MonkeyGame.class.getDeclaredField("graphicsState"); owner.setAccessible(true); Object state=owner.get(game); Field f=state.getClass().getDeclaredField("postProcessor"); f.setAccessible(true); FilterPostProcessor p=(FilterPostProcessor)f.get(state);
            boolean bloom = Boolean.parseBoolean(System.getProperty("jaimecanopy.softBloom", "true"));
            boolean haze = Boolean.parseBoolean(System.getProperty("jaimecanopy.altitudeHaze", "true"));
            int hazeOffset = 1 + (haze ? 1 : 0);
            int offset = hazeOffset + 1;
            if(p.getFilterList().size()!=2+offset || !(p.getFilterList().get(0) instanceof com.jme3.post.ssao.SSAOFilter) || (haze && !p.getFilterList().get(1).getClass().getSimpleName().equals("AltitudeHazeFilter")) || !(p.getFilterList().get(hazeOffset) instanceof SoftBloomFilter) || p.getFilterList().get(hazeOffset).isEnabled()!=bloom || !(p.getFilterList().get(offset) instanceof KHRToneMapFilter) || !(p.getFilterList().get(offset+1) instanceof FXAAFilter)) throw new AssertionError("wrong postprocess order or bloom state");
            for (com.jme3.post.SceneProcessor processor : getGuiViewPort().getProcessors()) if (processor instanceof FilterPostProcessor) throw new AssertionError("postprocess attached to GUI");
            System.out.println("ANTIALIAS_PASS: haze="+haze+", bloom="+bloom+", Khronos Neutral then FXAA, GUI separate"); getApplication().stop();
        } catch(Throwable e){e.printStackTrace();System.exit(2);} }
    }); }
}
