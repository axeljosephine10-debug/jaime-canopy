import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.audio.AudioNode;
import com.jme3.audio.AudioSource;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.util.List;

/** Exercises one positional hornet source with actual OpenAL. */
public class HornetAudioSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void setInt(Object o,String n,int v)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.setInt(o,v);}
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    public static void main(String[] args){HornetAudioSmoke a=new HornetAudioSmoke();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(AppSettings.LWJGL_OPENAL);a.setSettings(s);a.setShowSettings(false);a.start();}
    public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){long started,changed;int stage;Object first,second;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);setInt(g,"health",100);((Vector3f)field(g,"pos")).set(7.5f,14.01f,.5f);((Vector3f)field(g,"velocity")).set(0,0,0);if(started==0)started=System.nanoTime();double elapsed=(System.nanoTime()-started)*1e-9;List<?> enemies=(List<?>)field(g,"enemies");if(first==null){first=enemies.get(0);second=enemies.get(1);}for(int i=0;i<enemies.size();i++){Node n=(Node)field(enemies.get(i),"node");if((stage<2 || stage==4) && i==0)n.setLocalTranslation(12f,15f,.5f);else if(stage<3 && i==1)n.setLocalTranslation(13f,15f,.5f);else n.setLocalTranslation(1000+i*2,50,1000);}
            AudioNode buzz=(AudioNode)field(field(field(g,"audio"),"sounds"),"hornetBuzz");check(buzz!=null && buzz.isPositional(),"positional source unavailable");
            if(stage==0 && elapsed>2){check(field(g,"buzzTarget")==first,"nearest hornet not selected");check(buzz.getStatus()==AudioSource.Status.Playing && buzz.getVolume()>0,"buzz not playing");check(buzz.getLocalTranslation().distance(((Node)field(first,"node")).getLocalTranslation())<.2f,"source not following");g.onAction("mute",true,0);check(buzz.getVolume()==0,"mute ignored");g.onAction("mute",true,0);g.onAction("pause",true,0);check(buzz.getStatus()==AudioSource.Status.Paused,"buzz not paused");stage=1;changed=System.nanoTime();}
            else if(stage==1 && (System.nanoTime()-changed)*1e-9>.5){g.onAction("pause",true,0);check(buzz.getStatus()==AudioSource.Status.Playing,"buzz not resumed");stage=2;changed=System.nanoTime();}
            else if(stage==2 && (System.nanoTime()-changed)*1e-9>1){check(field(g,"buzzTarget")==second,"source did not switch to nearer hornet");stage=3;changed=System.nanoTime();}
            else if(stage==3 && (System.nanoTime()-changed)*1e-9>2){check(field(g,"buzzTarget")==null,"distant target retained");check(buzz.getStatus()==AudioSource.Status.Stopped,"distant buzz did not stop");stage=4;changed=System.nanoTime();} else if(stage==4 && (System.nanoTime()-changed)*1e-9>1){check(buzz.getStatus()==AudioSource.Status.Playing,"buzz did not restart");g.onAction("restart",true,0);g.onAction("restart",false,0);g.onAction("restart",true,0);g.onAction("restart",false,0);check(buzz.getStatus()==AudioSource.Status.Stopped,"restart did not stop buzz");System.out.println("HORNET_AUDIO_PASS spatial source, nearest target, mute, pause, switch, fade-out and restart");stage=5;getApplication().stop();}
            if(elapsed>15)throw new AssertionError("audio test timed out");
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
