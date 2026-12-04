import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.util.Map;
public class AudioSmoke extends Main {
 public static void main(String[] args) { AudioSmoke a=new AudioSmoke();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);a.setSettings(s);a.setShowSettings(false);a.start(); }
 public void simpleInitApp() {super.simpleInitApp();getStateManager().attach(new BaseAppState(){
  int stage;long started;protected void initialize(Application a){} protected void cleanup(Application a){} protected void onEnable(){} protected void onDisable(){}
  public void update(float dt){try {if(started==0)started=System.nanoTime();double elapsed=(System.nanoTime()-started)*1e-9;MonkeyGame g=getStateManager().getState(MonkeyGame.class);
   if(stage==0 && elapsed>2){Field f=MonkeyGame.class.getDeclaredField("audio");f.setAccessible(true);Object state=f.get(g);Field delegate=state.getClass().getDeclaredField("sounds");delegate.setAccessible(true);Object audio=delegate.get(state);Field nodes=audio.getClass().getDeclaredField("sounds");nodes.setAccessible(true);int count=((Map<?,?>)nodes.get(audio)).size();if(getAudioRenderer()==null||count!=13)throw new AssertionError("audio renderer or cues missing: "+count);g.onAction("one",true,0);g.onAction("use",true,0);g.onAction("mute",true,0);g.onAction("volumeDown",true,0);System.out.println("AUDIO_SMOKE_PASS renderer="+getAudioRenderer().getClass().getName()+" cues="+count+" throw_and_controls_invoked");stage=1;}
   if(elapsed>4)getApplication().stop();
  }catch(Throwable e){e.printStackTrace();System.exit(2);}}
 });}
}
