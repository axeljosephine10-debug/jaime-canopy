import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;

/** Observes game state while desktop input is sent to this isolated window. */
public class DesktopInputProbe extends Main {
    static Object field(Object o,String name)throws Exception { Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o); }
    public static void main(String[] args) { System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-desktop-input");DesktopInputProbe a=new DesktopInputProbe();AppSettings s=new AppSettings(true);s.setTitle("Jaime's Canopy Input Probe 8621");s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start(); }
    public void simpleInitApp() { super.simpleInitApp();getStateManager().attach(new BaseAppState(){long started,last;protected void initialize(Application app){}protected void cleanup(Application app){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt) { try { long now=System.nanoTime();if(started==0)started=now;if(now-last>500000000L){MonkeyGame g=getStateManager().getState(MonkeyGame.class);Vector3f p=(Vector3f)field(g,"pos");System.out.printf("INPUT_STATE %.1f pos=%.2f,%.2f,%.2f selected=%s forward=%s grounded=%s anchor=%s bananas=%s wood=%s dir=%s notice=%s%n",(now-started)*1e-9,p.x,p.y,p.z,field(g,"selected"),field(g,"forward"),field(g,"grounded"),field(g,"anchor")!=null,field(g,"bananas"),field(g,"logs"),getCamera().getDirection(),field(g,"message"));last=now;}if((now-started)*1e-9>50)getApplication().stop(); }catch(Exception e){e.printStackTrace();System.exit(2);}}
    });}
}
