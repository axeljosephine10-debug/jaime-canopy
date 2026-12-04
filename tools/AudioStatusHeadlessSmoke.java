import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.scene.Node;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import com.simsilica.lemur.Button;
import java.lang.reflect.Field;

/** Verifies that an absent renderer is reported in the real pause menu. */
public class AudioStatusHeadlessSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    public static void main(String[] args){AudioStatusHeadlessSmoke a=new AudioStatusHeadlessSmoke();AppSettings s=new AppSettings(true);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start(JmeContext.Type.Headless);}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int frames;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{if(++frames<20)return;MonkeyGame g=getStateManager().getState(MonkeyGame.class);check(getAudioRenderer()==null,"unexpected audio device");g.onAction("pause",true,0);g.update(.016f);Node hud=(Node)field(field(g,"hud"),"root");final Button[] sound={null};hud.depthFirstTraversal(s->{if(s instanceof Button && "pause-mute".equals(s.getName()))sound[0]=(Button)s;});check(sound[0]!=null && sound[0].getText().contains("UNAVAILABLE"),"missing audio not reported in menu");g.onAction("mute",true,0);g.onAction("volumeUp",true,0);g.update(.016f);check(sound[0].getText().contains("UNAVAILABLE"),"controls concealed audio failure");System.out.println("AUDIO_STATUS_PASS missing renderer reported in pause menu");getApplication().stop();
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
