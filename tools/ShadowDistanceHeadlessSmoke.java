import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.shadow.DirectionalLightShadowRenderer;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import java.lang.reflect.Field;

/** Checks the actual engine shadow renderer and its configured range. */
public class ShadowDistanceHeadlessSmoke extends Main {
    public static void main(String[] args){ShadowDistanceHeadlessSmoke app=new ShadowDistanceHeadlessSmoke();AppSettings settings=new AppSettings(true);settings.setAudioRenderer(null);settings.setFrameRate(60);app.setSettings(settings);app.setShowSettings(false);app.start(JmeContext.Type.Headless);}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int frames;
        protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{if(++frames<20)return;MonkeyGame g=getStateManager().getState(MonkeyGame.class);Field owner=MonkeyGame.class.getDeclaredField("graphicsState");owner.setAccessible(true);Object state=owner.get(g);Field f=state.getClass().getDeclaredField("sunShadows");f.setAccessible(true);DirectionalLightShadowRenderer shadow=(DirectionalLightShadowRenderer)f.get(state);float expected=Float.parseFloat(System.getProperty("test.expectedShadow","16"));
            if(shadow==null||shadow.getNumShadowMaps()!=1||shadow.getShadowMapSize()!=1024||Math.abs(shadow.getShadowZExtend()-expected)>.001f)throw new AssertionError("sun shadow range or quality differs");
            System.out.printf("SHADOW_DISTANCE_PASS distance=%.1f map=%d%n",shadow.getShadowZExtend(),shadow.getShadowMapSize());getApplication().stop();
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
