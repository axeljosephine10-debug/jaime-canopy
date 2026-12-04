import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Random;

/** Tests a deliberately grazing construction ray in the running game. */
public class ConstructionRaySmoke extends Main {
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-construction-ray");ConstructionRaySmoke a=new ConstructionRaySmoke();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int frames;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        @SuppressWarnings("unchecked") public void update(float dt){if(++frames<30)return;try{
            MonkeyGame game=getStateManager().getState(MonkeyGame.class);
            java.lang.reflect.Field f=MonkeyGame.class.getDeclaredField("blocks");f.setAccessible(true);Map<Object,Integer> blocks=(Map<Object,Integer>)f.get(game);
            Class<?> cell=Class.forName("com.mygame.terrain.Cell");Constructor<?> ctor=cell.getDeclaredConstructor(int.class,int.class,int.class);ctor.setAccessible(true);Object block=ctor.newInstance(200,40,200);blocks.put(block,1);
            Method trace=MonkeyGame.class.getDeclaredMethod("traceSelection",float.class,float.class);trace.setAccessible(true);Method hit=MonkeyGame.class.getDeclaredMethod("hit",float.class);hit.setAccessible(true);Method placement=MonkeyGame.class.getDeclaredMethod("placement",float.class);placement.setAccessible(true);
            Random random=new Random(98765);boolean found=false;
            for(int i=0;i<20000&&!found;i++){
                Vector3f origin=new Vector3f(98.8f,20+random.nextFloat()*.5f,100+random.nextFloat()*.5f);
                Vector3f target=new Vector3f(100+random.nextFloat()*.5f,20+random.nextFloat()*.5f,100+random.nextFloat()*.5f);
                getCamera().setLocation(origin);getCamera().lookAtDirection(target.subtract(origin).normalizeLocal(),Vector3f.UNIT_Y);
                Object coarse=trace.invoke(game,6f,.1f),fine=trace.invoke(game,6f,.05f);
                if(coarse==null&&fine!=null){Object selected=hit.invoke(game,6f);Object destination=placement.invoke(game,6f);check(block.equals(selected),"mining did not select grazing block");check(destination!=null,"placement lost preceding empty cell");System.out.println("CONSTRUCTION_GRAZING_PASS sample="+i+" origin="+origin+" target="+target);found=true;}
            }
            check(found,"no reproducible grazing ray found");blocks.remove(block);getApplication().stop();
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
