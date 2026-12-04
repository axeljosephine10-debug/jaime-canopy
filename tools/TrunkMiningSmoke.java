import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.util.Map;

/** Tests editing a generated trunk using normal action handlers. */
public class TrunkMiningSmoke extends Main {
    static Object field(Object o,String name)throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-trunk-mining");TrunkMiningSmoke a=new TrunkMiningSmoke();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
    @Override public void loseFocus() { System.out.println("TRUNK_TEST_FOCUS_LOST: continuing isolated simulation"); }
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int stage,frames;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);if(stage==0 && ++frames>25){((Vector3f)field(g,"pos")).set(22.5f,14.01f,6.5f);getCamera().setLocation(new Vector3f(22.5f,15.66f,6.5f));getCamera().lookAtDirection(new Vector3f(0,0,-1),Vector3f.UNIT_Y);stage=1;frames=0;}else if(stage==1 && ++frames>2){Map<?,?> blocks=(Map<?,?>)field(g,"blocks");int before=blocks.size();g.onAction("two",true,0);g.onAction("use",true,0);if((Integer)field(g,"logs")!=1 || blocks.size()!=before-1)throw new AssertionError("trunk mining failed: "+field(g,"message"));g.onAction("place",true,0);if((Integer)field(g,"logs")!=0 || blocks.size()!=before)throw new AssertionError("trunk placement failed: "+field(g,"message"));System.out.println("TRUNK_MINING_PASS: mined and replaced one trunk voxel");stage=2;getApplication().stop();}}catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
