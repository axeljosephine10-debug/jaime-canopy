import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.system.AppSettings;
import com.simsilica.lemur.GuiGlobals;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Observes game state while desktop mouse and keyboard events drive the pause panel. */
public class PauseMenuInputProbe extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){PauseMenuInputProbe a=new PauseMenuInputProbe();AppSettings s=new AppSettings(true);s.setTitle("Jaime's Canopy Pause Input 8622");s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){long started,last;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{long now=System.nanoTime();if(started==0)started=now;if(now-last>250_000_000L){MonkeyGame g=getStateManager().getState(MonkeyGame.class);Object hud=field(g,"hud"),audio=field(g,"audio"),look=field(g,"cameraLook");Method help=hud.getClass().getDeclaredMethod("isHelpVisible"),status=audio.getClass().getDeclaredMethod("status"),enabled=look.getClass().getDeclaredMethod("isEnabled");help.setAccessible(true);status.setAccessible(true);enabled.setAccessible(true);System.out.printf("MENU_STATE manual=%s guide=%s cursor=%s events=%s look=%s bananas=%s wood=%s audio=%s busy=%s direction=%s message=%s%n",field(g,"manualPause"),help.invoke(hud),getInputManager().isCursorVisible(),GuiGlobals.getInstance().isCursorEventsEnabled(),enabled.invoke(look),field(g,"bananas"),field(g,"logs"),status.invoke(audio),field(g,"saveBusy"),getCamera().getDirection(),field(g,"message"));last=now;}if(now-started>70_000_000_000L){System.out.println("MENU_PROBE_TIMEOUT");getApplication().stop();}}
        catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
