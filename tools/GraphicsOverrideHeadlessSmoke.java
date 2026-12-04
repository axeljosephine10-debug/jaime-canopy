import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.post.FilterPostProcessor;
import com.jme3.post.filters.FXAAFilter;
import com.jme3.post.filters.SoftBloomFilter;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import java.lang.reflect.Field;

/** Checks launch overrides against actual processors and menu actions. */
public class GraphicsOverrideHeadlessSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    public static void main(String[] args){GraphicsOverrideHeadlessSmoke a=new GraphicsOverrideHeadlessSmoke();AppSettings s=new AppSettings(true);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start(JmeContext.Type.Headless);}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int frames;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{if(++frames<20)return;MonkeyGame g=getStateManager().getState(MonkeyGame.class);Object cfg=field(field(g,"graphicsState"),"graphicsSettings"),sun=field(field(g,"graphicsState"),"sunShadows");FilterPostProcessor post=(FilterPostProcessor)field(field(g,"graphicsState"),"postProcessor");SoftBloomFilter bloom=post.getFilter(SoftBloomFilter.class);FXAAFilter fxaa=post.getFilter(FXAAFilter.class);
            check(!(Boolean)field(field(cfg,"graphicsState"),"sun")&&!(Boolean)field(cfg,"bloom")&&!(Boolean)field(cfg,"fxaa"),"launch flags not reflected in settings");check(sun!=null&&!getViewPort().getProcessors().contains(sun),"sun override not applied");check(bloom!=null&&!bloom.isEnabled()&&fxaa!=null&&!fxaa.isEnabled(),"filter overrides not applied");
            g.onAction("pause",true,0);g.onAction("graphicsOpen",true,0);g.onAction("graphicsSun",true,0);g.onAction("graphicsBloom",true,0);g.onAction("graphicsFxaa",true,0);
            check((Boolean)field(field(cfg,"graphicsState"),"sun")&&(Boolean)field(cfg,"bloom")&&(Boolean)field(cfg,"fxaa"),"menu state not enabled");check(getViewPort().getProcessors().contains(sun)&&bloom.isEnabled()&&fxaa.isEnabled(),"menu did not enable rendering");
            System.out.println("GRAPHICS_OVERRIDE_PASS startup flags, menu state and render processors");getApplication().stop();
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
