import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;

public class PlankSmoke extends Main {
    static Object field(Object o,String n) throws Exception { Field f=o.getClass().getDeclaredField(n); f.setAccessible(true);return f.get(o); }
    public static void main(String[] args) { PlankSmoke app=new PlankSmoke();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);app.setSettings(s);app.setShowSettings(false);app.start(); }
    @Override public void simpleInitApp() { super.simpleInitApp();getStateManager().attach(new BaseAppState() {
        int phase,frames;
        protected void initialize(Application a){} protected void cleanup(Application a){} protected void onEnable(){} protected void onDisable(){}
        public void update(float dt) { try {
            MonkeyGame game=getStateManager().getState(MonkeyGame.class);
            if(phase==0) { if(++frames<30)return;((Vector3f)field(game,"pos")).set(14.5f,14.01f,.5f);((Vector3f)field(game,"velocity")).set(0,0,0);phase=1;frames=0; }
            else if(phase==1) { if(++frames<3)return;getCamera().lookAtDirection(new Vector3f(.3f,-1,0).normalizeLocal(),Vector3f.UNIT_Y);game.onAction("four",true,0);game.onAction("use",true,0);if((Integer)field(game,"planks")!=1)throw new AssertionError("planks not collected");game.onAction("place",true,0);if((Integer)field(game,"planks")!=0)throw new AssertionError("planks not placed");System.out.println("PLANK_SMOKE_PASS: mine, collect, place");phase=2;getApplication().stop(); }
        }catch(Throwable t){t.printStackTrace();System.exit(2);} }
    }); }
}
