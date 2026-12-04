import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.scene.Node;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import com.simsilica.lemur.Button;
import java.lang.reflect.Field;

public class PauseExitHeadlessSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){PauseExitHeadlessSmoke a=new PauseExitHeadlessSmoke();AppSettings s=new AppSettings(true);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start(JmeContext.Type.Headless);}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int frames;protected void initialize(Application a){}protected void cleanup(Application a){System.out.println("PAUSE_EXIT_CLEANUP_PASS");}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{if(++frames<20)return;MonkeyGame g=getStateManager().getState(MonkeyGame.class);g.onAction("pause",true,0);Node root=(Node)field(field(g,"hud"),"root");final Button[] exit={null};root.depthFirstTraversal(s->{if(s instanceof Button && "pause-pauseExit".equals(s.getName()))exit[0]=(Button)s;});if(exit[0]==null)throw new AssertionError("exit button missing");System.out.println("PAUSE_EXIT_CLICK");exit[0].click();
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
