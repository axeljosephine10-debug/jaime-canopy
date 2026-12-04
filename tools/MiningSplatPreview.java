import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.audio.AudioNode;
import com.jme3.audio.AudioSource;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Staged rendered splat and audio lifecycle check, in an isolated saved world. */
public class MiningSplatPreview extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void check(boolean c,String message){if(!c)throw new AssertionError(message);}
    public static void main(String[] args){MiningSplatPreview app=new MiningSplatPreview();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(AppSettings.LWJGL_OPENAL);app.setSettings(s);app.setShowSettings(false);app.start();}
    @Override public void loseFocus(){System.out.println("PREVIEW_FOCUS_LOST: continuing isolated test");}
    @Override public void simpleInitApp(){super.simpleInitApp();
        DisplayScreenshotAppState capture=new DisplayScreenshotAppState("docs/previews/","banana-splat-2026-12-03");capture.setIsNumbered(false);getStateManager().attach(capture);
        getStateManager().attach(new BaseAppState(){long started,captured;int stage;AudioNode music;
            protected void initialize(Application app){} protected void cleanup(Application app){} protected void onEnable(){} protected void onDisable(){}
            public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);if(started==0)started=System.nanoTime();double elapsed=(System.nanoTime()-started)*1e-9;
                if(stage==0 && elapsed>15 && ((EnvironmentProbeControl)field(field(g,"skyState"),"skyProbe")).isReady()){
                    Object audio=field(field(g,"audio"),"sounds");music=(AudioNode)field(audio,"music");check(music!=null && music.getStatus()==AudioSource.Status.Playing,"music not playing: "+(music==null?"null":music.getStatus())+" manualPause="+field(g,"manualPause"));
                    g.onAction("pause",true,0);check(music.getStatus()==AudioSource.Status.Paused,"music did not pause");g.onAction("pause",true,0);check(music.getStatus()==AudioSource.Status.Playing,"music did not resume");
                    g.onAction("mute",true,0);check(music.getVolume()==0,"music did not mute");g.onAction("mute",true,0);check(music.getVolume()>0,"music did not unmute");
                    ((Vector3f)field(g,"pos")).set(22.5f,14.01f,6.5f);getCamera().setLocation(new Vector3f(22.5f,15.66f,6.5f));getCamera().lookAtDirection(new Vector3f(0,0,-1),Vector3f.UNIT_Y);
                    g.onAction("one",true,0);g.onAction("use",true,0);
                    Method actors=MonkeyGame.class.getDeclaredMethod("updateActors",float.class);actors.setAccessible(true);for(int i=0;i<20;i++)actors.invoke(g,.04f);
                    check(((com.jme3.scene.Node)field(g,"actors")).getChild("banana-splat")!=null,"splat not visible");
                    Field pause=MonkeyGame.class.getDeclaredField("manualPause");pause.setAccessible(true);pause.setBoolean(g,true);
                    stage=1;captured=System.nanoTime();
                }else if(stage==1 && System.nanoTime()-captured>2_000_000_000L){capture.takeScreenshot();stage=2;captured=System.nanoTime();}
                else if(stage==2 && System.nanoTime()-captured>2_000_000_000L){System.out.println("MINING_SPLAT_RENDER_PASS music play pause resume mute; displayed surface splat");stage=3;getApplication().stop();}
                if(elapsed>60 && stage<2)throw new AssertionError("render/probe timed out");
            }catch(Throwable e){e.printStackTrace();System.exit(2);}}
        });
    }
}
