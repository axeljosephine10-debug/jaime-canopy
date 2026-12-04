import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.scene.Node;
import com.jme3.system.AppSettings;
import com.simsilica.lemur.Button;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;

/** Observes real desktop title-menu input against isolated, pre-seeded saves. */
public class ExpansionBackupDesktopProbe extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    static Map<String,byte[]> files(Path dir)throws Exception{Map<String,byte[]> result=new HashMap<>();try(Stream<Path> paths=Files.list(dir)){for(Path p:(Iterable<Path>)paths.filter(Files::isRegularFile)::iterator)result.put(p.getFileName().toString(),Files.readAllBytes(p));}return result;}
    public static void main(String[] args){ExpansionBackupDesktopProbe a=new ExpansionBackupDesktopProbe();AppSettings s=new AppSettings(true);s.setTitle("Jaime's Canopy Backup Input 8628");s.setResolution(Integer.getInteger("backup.width",960),Integer.getInteger("backup.height",540));s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);s.setFrameRate(60);a.setSettings(s);a.setShowSettings(false);a.start();}
    @Override public void loseFocus(){}
    @Override public void simpleInitApp(){super.simpleInitApp();DisplayScreenshotAppState capture=new DisplayScreenshotAppState("docs/diagnostics/",System.getProperty("backup.capture","backup-menu"));getStateManager().attach(capture);getStateManager().attach(new BaseAppState(){int stage;long start;Map<String,byte[]> before;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);if(start==0)start=System.nanoTime();double elapsed=(System.nanoTime()-start)*1e-9;Path dir=Path.of(System.getProperty("jaimecanopy.saveDir"));
            if(stage==0 && elapsed>15 && ((EnvironmentProbeControl)field(field(g,"skyState"),"skyProbe")).isReady() && field(g,"bananaPlantPrototype")!=null){before=files(dir);Node root=(Node)field(field(g,"hud"),"root");final Button[] found={null};root.depthFirstTraversal(s->{if(s instanceof Button && "start-startExpansionBackup".equals(s.getName()))found[0]=(Button)s;});check(found[0]!=null&&found[0].isEnabled(),"backup button unavailable");capture.takeScreenshot();System.out.println("BACKUP_DESKTOP_READY");stage=1;}
            else if(stage==1&&(Boolean)field(g,"saveBusy")){System.out.println("BACKUP_DESKTOP_LOADING");stage=2;}
            else if(stage==2&&!(Boolean)field(g,"saveBusy")){check(!(Boolean)field(g,"opening"),"backup did not load");check((Integer)field(g,"worldVersion")==9&&(Integer)field(g,"bananas")==17&&(Integer)field(g,"health")==73,"wrong world loaded");Map<String,byte[]> after=files(dir);check(before.keySet().equals(after.keySet()),"files added or removed");for(String name:before.keySet())check(Arrays.equals(before.get(name),after.get(name)),"file changed: "+name);System.out.println("BACKUP_DESKTOP_PASS old world loaded; slots unchanged");stage=3;getApplication().stop();}
            if(elapsed>80 && stage<3)throw new AssertionError("timeout at stage "+stage);
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
