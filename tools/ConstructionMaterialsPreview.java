import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;

/** Stages two small editable sample walls in a temporary world for a loaded visual comparison. */
public class ConstructionMaterialsPreview extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void set(Object o,String n,Object value)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.set(o,value);}
    public static void main(String[] args)throws Exception{System.setProperty("jaimecanopy.saveDir",java.nio.file.Files.createTempDirectory("jaimecanopy-material-preview-").toString());ConstructionMaterialsPreview app=new ConstructionMaterialsPreview();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setAudioRenderer(null);s.setRenderer(AppSettings.LWJGL_OPENGL3);app.setSettings(s);app.setShowSettings(false);app.start();}
    @Override public void simpleInitApp(){super.simpleInitApp();DisplayScreenshotAppState capture=new DisplayScreenshotAppState("docs/previews/","construction-materials-2026-12-03");capture.setIsNumbered(false);getStateManager().attach(capture);getStateManager().attach(new BaseAppState(){long started,captured;boolean staged;protected void initialize(Application app){}protected void cleanup(Application app){}protected void onEnable(){}protected void onDisable(){}
        @SuppressWarnings("unchecked") public void update(float dt){try{MonkeyGame game=getStateManager().getState(MonkeyGame.class);if(started==0){set(game,"manualPause",true);started=System.nanoTime();}double seconds=(System.nanoTime()-started)*1e-9;
            if(!staged&&seconds>15&&((EnvironmentProbeControl)field(field(game,"skyState"),"skyProbe")).isReady()&&field(game,"bananaPlantPrototype")!=null){
                Map<Object,Integer> blocks=(Map<Object,Integer>)field(game,"blocks");Class<?> cell=Class.forName("com.mygame.terrain.Cell");Constructor<?> constructor=cell.getDeclaredConstructor(int.class,int.class,int.class);constructor.setAccessible(true);Object chunks=field(game,"voxelChunks");Method setBlock=chunks.getClass().getDeclaredMethod("set",int.class,int.class,int.class,int.class),rebuild=chunks.getClass().getDeclaredMethod("rebuildAround",int.class,int.class,int.class);setBlock.setAccessible(true);rebuild.setAccessible(true);
                for(int y=29;y<=32;y++)for(int z=-3;z<=3;z++){int type=z<0?(y==32?13:11):(y==32?14:12);blocks.put(constructor.newInstance(28,y,z),type);setBlock.invoke(chunks,28,y,z,type);}
                rebuild.invoke(chunks,28,30,0);set(game,"palePlanks",12);set(game,"thatch",9);set(game,"selected",8);set(game,"slabSelected",true);
                getCamera().setLocation(new Vector3f(9.8f,15.65f,.1f));getCamera().lookAt(new Vector3f(14,15.4f,0),Vector3f.UNIT_Y);staged=true;
            }
            if(staged&&captured==0&&seconds>17){capture.takeScreenshot();captured=System.nanoTime();}
            if(captured!=0&&System.nanoTime()-captured>2_000_000_000L){System.out.println("CONSTRUCTION_MATERIALS_PREVIEW_PASS");getApplication().stop();}
            if(seconds>60&&!staged)throw new AssertionError("assets or probe did not become ready");
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
