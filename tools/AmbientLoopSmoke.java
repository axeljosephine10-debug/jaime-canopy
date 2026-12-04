import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.audio.AudioNode;
import com.jme3.audio.AudioSource;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
public class AmbientLoopSmoke extends Main {
 static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
 static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
 public static void main(String[] args){AmbientLoopSmoke a=new AmbientLoopSmoke();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setFrameRate(60);a.setSettings(s);a.setShowSettings(false);a.start();}
 public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){long started;int stage;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
 public void update(float dt){try{if(started==0)started=System.nanoTime();double elapsed=(System.nanoTime()-started)*1e-9;MonkeyGame g=getStateManager().getState(MonkeyGame.class);Object audio=field(field(g,"audio"),"sounds");AudioNode ambience=(AudioNode)field(audio,"ambience");check(ambience!=null,"ambient stream missing");
 if(stage==0 && elapsed>2){check(ambience.getStatus()==AudioSource.Status.Playing,"not playing");float old=ambience.getVolume();g.onAction("mute",true,0);check(ambience.getVolume()==0,"mute failed");g.onAction("mute",true,0);check(Math.abs(ambience.getVolume()-old)<.0001,"unmute failed");g.setEnabled(false);check(ambience.getStatus()==AudioSource.Status.Paused,"pause failed");g.setEnabled(true);stage=1;}
 if(stage==1 && elapsed>4){check(ambience.getStatus()==AudioSource.Status.Playing,"resume failed");System.out.println("AMBIENT_STARTED playback="+ambience.getPlaybackTime()+" gain="+ambience.getVolume());stage=2;}
 if(stage==2 && elapsed>33){check(ambience.getStatus()==AudioSource.Status.Playing,"stream stopped after loop boundary");System.out.println("AMBIENT_LOOP_PASS status="+ambience.getStatus()+" playback="+ambience.getPlaybackTime()+" elapsed="+elapsed);stage=3;getApplication().stop();}
 }catch(Throwable e){e.printStackTrace();System.exit(2);}}
 });}
}
