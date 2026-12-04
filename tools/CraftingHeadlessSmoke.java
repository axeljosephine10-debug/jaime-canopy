import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import java.lang.reflect.Field;
import java.nio.file.Files;

/** Exercises all recipes and an actual asynchronous save/load without a window. */
public class CraftingHeadlessSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void set(Object o,String n,Object value)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.set(o,value);}
    static void check(boolean value,String reason){if(!value)throw new AssertionError(reason);}
    public static void main(String[] args)throws Exception{System.setProperty("jaimecanopy.saveDir",Files.createTempDirectory("jaimecanopy-craft-save-").toString());CraftingHeadlessSmoke app=new CraftingHeadlessSmoke();AppSettings s=new AppSettings(true);s.setAudioRenderer(null);s.setFrameRate(60);app.setSettings(s);app.setShowSettings(false);app.start(JmeContext.Type.Headless);}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int stage,frames;protected void initialize(Application app){}protected void cleanup(Application app){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{MonkeyGame game=getStateManager().getState(MonkeyGame.class);
            if(stage==0 && ++frames>10){
                set(game,"logs",1);set(game,"paleLogs",1);set(game,"leaves",1);set(game,"warmLeaves",1);
                game.onAction("two",true,0);game.onAction("craft",true,0);check((Integer)field(game,"logs")==0&&(Integer)field(game,"planks")==2&&(Integer)field(game,"selected")==4,"dark plank recipe");
                game.onAction("five",true,0);game.onAction("craft",true,0);check((Integer)field(game,"paleLogs")==0&&(Integer)field(game,"palePlanks")==2&&(Integer)field(game,"selected")==7,"pale plank recipe");
                game.onAction("six",true,0);game.onAction("craft",true,0);check((Integer)field(game,"leaves")==0&&(Integer)field(game,"warmLeaves")==0&&(Integer)field(game,"thatch")==1&&(Integer)field(game,"selected")==8,"mixed leaf recipe");
                game.onAction("craft",true,0);check((Integer)field(game,"thatch")==1&&((String)field(game,"message")).contains("Need 2 leaves"),"insufficient material");
                game.onAction("save",true,0);stage=1;
            }else if(stage==1&&!(Boolean)field(game,"saveBusy")){
                check("Game saved".equals(field(game,"message")),"save failed");set(game,"palePlanks",0);set(game,"thatch",0);game.onAction("one",true,0);
                game.onAction("load",true,0);game.onAction("load",false,0);game.onAction("load",true,0);game.onAction("load",false,0);stage=2;
            }else if(stage==2&&!(Boolean)field(game,"saveBusy")){
                check("Game loaded".equals(field(game,"message")),"load failed");check((Integer)field(game,"palePlanks")==2&&(Integer)field(game,"thatch")==1&&(Integer)field(game,"selected")==8,"crafted inventory not restored");
                System.out.println("CRAFTING_HEADLESS_PASS recipes, insufficient resources and save/load");stage=3;getApplication().stop();
            }
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
