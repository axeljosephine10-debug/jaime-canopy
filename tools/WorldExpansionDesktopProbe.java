import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.system.AppSettings;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.stream.Stream;

/** Stages an old round and observes the real desktop menu and expansion operation. */
public class WorldExpansionDesktopProbe extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void set(Object o,String n,Object v)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.set(o,v);}
    static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    public static void main(String[] args){System.setProperty("jaimecanopy.skipMenu","true");WorldExpansionDesktopProbe a=new WorldExpansionDesktopProbe();AppSettings s=new AppSettings(true);s.setTitle("Jaime's Canopy Expand Input 8627");s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);s.setFrameRate(60);a.setSettings(s);a.setShowSettings(false);a.start();}
    @Override public void loseFocus(){}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int stage;long start;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);if(start==0){Method reset=MonkeyGame.class.getDeclaredMethod("reset",int.class);reset.setAccessible(true);reset.invoke(g,9);set(g,"bananas",17);set(g,"health",73);g.onAction("pause",true,0);start=System.nanoTime();}long elapsed=System.nanoTime()-start;
            if(stage==0 && elapsed>15_000_000_000L && ((EnvironmentProbeControl)field(field(g,"skyState"),"skyProbe")).isReady() && field(g,"bananaPlantPrototype")!=null){System.out.println("EXPAND_DESKTOP_READY");stage=1;}
            else if(stage==1 && (Long)field(g,"expandDeadline")!=0){check(!(Boolean)field(g,"expandingWorld"),"first key started expansion");System.out.println("EXPAND_DESKTOP_CONFIRM");stage=2;}
            else if(stage==2 && (Boolean)field(g,"expandingWorld")){System.out.println("EXPAND_DESKTOP_STARTED");stage=3;}
            else if(stage==3 && !(Boolean)field(g,"expandingWorld") && !(Boolean)field(g,"saveBusy")){check((Integer)field(g,"worldVersion")==10,"world was not expanded");check((Integer)field(g,"health")==73&&(Integer)field(g,"bananas")==17,"progress changed");Path dir=Path.of(System.getProperty("jaimecanopy.saveDir"));try(Stream<Path> files=Files.list(dir)){check(files.filter(p->p.getFileName().toString().startsWith("pre-expansion-")).count()==1,"backup missing");}System.out.println("EXPAND_DESKTOP_PASS");stage=4;getApplication().stop();}
            if(elapsed>100_000_000_000L && stage<4)throw new AssertionError("timeout at stage "+stage);
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
