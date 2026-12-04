import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import java.lang.reflect.Field;
import java.util.List;

/** Saves the unacknowledged result, reloads it and then continues. */
public class VictorySavedResultHeadlessSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    public static void main(String[] args){VictorySavedResultHeadlessSmoke a=new VictorySavedResultHeadlessSmoke();AppSettings s=new AppSettings(true);s.setAudioRenderer(null);s.setFrameRate(60);a.setSettings(s);a.setShowSettings(false);a.start(JmeContext.Type.Headless);}
    public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int stage,frames;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{if(++frames<20)return;MonkeyGame g=getStateManager().getState(MonkeyGame.class);
            if(stage==0){((List<?>)field(g,"enemies")).clear();g.update(.016f);check((Boolean)field(g,"ended"),"victory result absent");g.onAction("save",true,0);stage=1;}
            else if(stage==1&&!(Boolean)field(g,"saveBusy")){check("Game saved".equals(field(g,"message")),"result save failed");if(Boolean.getBoolean("victory.legacy")){java.nio.file.Path file=java.nio.file.Path.of(System.getProperty("jaimecanopy.saveDir"),"world.save");byte[] source=java.nio.file.Files.readAllBytes(file);int payload=source.length-25;java.nio.ByteBuffer old=java.nio.ByteBuffer.allocate(source.length-5);old.putInt(0x4d4b4352).putInt(7).putInt(payload);old.put(source,12,payload);java.util.zip.CRC32 crc=new java.util.zip.CRC32();crc.update(old.array(),12,payload);old.putLong(crc.getValue());java.nio.file.Files.write(file,old.array());}g.onAction("resultRestart",true,0);check(((List<?>)field(g,"enemies")).size()==24,"restart failed");g.onAction("load",true,0);g.onAction("load",false,0);g.onAction("load",true,0);g.onAction("load",false,0);stage=2;}
            else if(stage==2&&!(Boolean)field(g,"saveBusy")){check((Boolean)field(g,"ended")&&!(Boolean)field(g,"victoryContinued"),"result state not restored");check(((List<?>)field(g,"enemies")).isEmpty(),"enemies incorrectly restored");g.onAction("resultContinue",true,0);check(!(Boolean)field(g,"ended")&&(Boolean)field(g,"victoryContinued"),"loaded result could not continue");for(int i=0;i<10;i++)g.update(.05f);check(!(Boolean)field(g,"ended"),"continued result repeated");System.out.println("VICTORY_SAVED_RESULT_PASS save, restart, load and continue legacy="+Boolean.getBoolean("victory.legacy")+"");stage=3;getApplication().stop();}
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
