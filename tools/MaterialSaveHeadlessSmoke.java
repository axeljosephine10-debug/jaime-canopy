import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import java.lang.reflect.Field;
import java.nio.file.Files;

/** Tests asynchronous saving and loading of both new inventory types. */
public class MaterialSaveHeadlessSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void set(Object o,String n,Object value)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.set(o,value);}
    static void check(boolean value,String reason){if(!value)throw new AssertionError(reason);}
    public static void main(String[] args)throws Exception{System.setProperty("jaimecanopy.saveDir",Files.createTempDirectory("jaimecanopy-material-save-").toString());MaterialSaveHeadlessSmoke app=new MaterialSaveHeadlessSmoke();AppSettings s=new AppSettings(true);s.setAudioRenderer(null);s.setFrameRate(60);app.setSettings(s);app.setShowSettings(false);app.start(JmeContext.Type.Headless);}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int stage,frames;protected void initialize(Application app){}protected void cleanup(Application app){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{MonkeyGame game=getStateManager().getState(MonkeyGame.class);
            if(stage==0 && ++frames>10){set(game,"paleLogs",12);set(game,"warmLeaves",7);game.onAction("six",true,0);game.onAction("save",true,0);stage=1;}
            else if(stage==1 && !(Boolean)field(game,"saveBusy")){check("Game saved".equals(field(game,"message")),"save failed");set(game,"paleLogs",0);set(game,"warmLeaves",0);game.onAction("one",true,0);game.onAction("load",true,0);game.onAction("load",false,0);game.onAction("load",true,0);game.onAction("load",false,0);stage=2;}
            else if(stage==2 && !(Boolean)field(game,"saveBusy")){check("Game loaded".equals(field(game,"message")),"load failed");check((Integer)field(game,"paleLogs")==12 && (Integer)field(game,"warmLeaves")==7,"new materials not restored");check((Integer)field(game,"selected")==6,"new slot not restored");System.out.println("MATERIAL_SAVE_HEADLESS_PASS both counts and selected slot survive actual save/load");getApplication().stop();stage=3;}
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
