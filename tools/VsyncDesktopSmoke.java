import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.system.AppSettings;
import org.lwjgl.BufferUtils;
import org.lwjgl.sdl.SDLVideo;
import java.nio.IntBuffer;

/** Verifies VSync menu changes against SDL's actual current swap interval. */
public class VsyncDesktopSmoke extends Main {
    public static void main(String[] args){VsyncDesktopSmoke a=new VsyncDesktopSmoke();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);s.setVSync(true);a.setSettings(s);a.setShowSettings(false);a.start();}
    @Override public void loseFocus(){}
    static int interval(){IntBuffer b=BufferUtils.createIntBuffer(1);if(!SDLVideo.SDL_GL_GetSwapInterval(b))return -99;return b.get(0);}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){long started=System.nanoTime(),since;int stage;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);double elapsed=(System.nanoTime()-started)*1e-9;
            if(stage==0 && elapsed>8){g.onAction("pause",true,0);g.onAction("graphicsOpen",true,0);System.out.println("VSYNC_START requested="+getContext().getSettings().isVSync()+" interval="+interval());g.onAction("graphicsVsync",true,0);stage=1;since=System.nanoTime();}
            else if(stage==1&&System.nanoTime()-since>3_000_000_000L){if(getContext().getSettings().isVSync())throw new AssertionError("VSync still requested on");System.out.println("VSYNC_OFF interval="+interval());g.onAction("graphicsVsync",true,0);stage=2;since=System.nanoTime();}
            else if(stage==2&&System.nanoTime()-since>3_000_000_000L){if(!getContext().getSettings().isVSync())throw new AssertionError("VSync still requested off");System.out.println("VSYNC_ON interval="+interval());System.out.println("VSYNC_DESKTOP_PASS requested state changed");getApplication().stop();}
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
