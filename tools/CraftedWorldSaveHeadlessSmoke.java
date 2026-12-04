import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.util.Map;

/** Places a crafted slab and restores it through the real asynchronous save path. */
public class CraftedWorldSaveHeadlessSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void set(Object o,String n,Object value)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.set(o,value);}
    static void check(boolean value,String reason){if(!value)throw new AssertionError(reason);}
    public static void main(String[] args)throws Exception{System.setProperty("jaimecanopy.saveDir",Files.createTempDirectory("jaimecanopy-craft-world-").toString());CraftedWorldSaveHeadlessSmoke app=new CraftedWorldSaveHeadlessSmoke();AppSettings s=new AppSettings(true);s.setAudioRenderer(null);s.setFrameRate(60);app.setSettings(s);app.setShowSettings(false);app.start(JmeContext.Type.Headless);}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int stage,frames;Object front;protected void initialize(Application app){}protected void cleanup(Application app){}protected void onEnable(){}protected void onDisable(){}
        @SuppressWarnings("unchecked") public void update(float dt){try{MonkeyGame game=getStateManager().getState(MonkeyGame.class);
            if(stage==0 && ++frames>10){Vector3f p=(Vector3f)field(game,"pos");p.set(100,20,100.25f);getCamera().setLocation(p.add(0,1.65f,0));getCamera().lookAtDirection(Vector3f.UNIT_X,Vector3f.UNIT_Y);
                Class<?> cell=Class.forName("com.mygame.terrain.Cell");Constructor<?> constructor=cell.getDeclaredConstructor(int.class,int.class,int.class);constructor.setAccessible(true);front=constructor.newInstance(204,43,200);Object behind=constructor.newInstance(205,43,200);Map<Object,Integer> blocks=(Map<Object,Integer>)field(game,"blocks");blocks.put(behind,1);
                Object chunks=field(game,"voxelChunks");Method block=chunks.getClass().getDeclaredMethod("set",int.class,int.class,int.class,int.class);block.setAccessible(true);block.invoke(chunks,205,43,200,1);
                set(game,"thatch",2);game.onAction("eight",true,0);game.onAction("shape",true,0);game.onAction("place",true,0);check(Integer.valueOf(14).equals(blocks.get(front)),"failed to place thatch slab");check((Integer)field(game,"thatch")==1,"slab did not spend material");game.onAction("pause",true,0);game.onAction("save",true,0);stage=1;
            }else if(stage==1&&!(Boolean)field(game,"saveBusy")){check("Game saved".equals(field(game,"message")),"save failed");((Map<?,?>)field(game,"blocks")).remove(front);set(game,"thatch",0);game.onAction("load",true,0);game.onAction("load",false,0);game.onAction("load",true,0);game.onAction("load",false,0);stage=2;
            }else if(stage==2&&!(Boolean)field(game,"saveBusy")){check("Game loaded".equals(field(game,"message")),"load failed");check(Integer.valueOf(14).equals(((Map<?,?>)field(game,"blocks")).get(front)),"saved slab missing");check((Integer)field(game,"thatch")==1&&(Integer)field(game,"selected")==8&&(Boolean)field(game,"slabSelected"),"saved inventory or shape lost");System.out.println("CRAFTED_WORLD_SAVE_PASS placed slab, selected shape and inventory restored");stage=3;getApplication().stop();}
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
