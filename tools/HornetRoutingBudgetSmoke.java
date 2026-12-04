import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.system.AppSettings;
import java.lang.reflect.*;
import java.util.*;

/** Tests real voxel collision and incremental flight search with a wide wall. */
public class HornetRoutingBudgetSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-route-budget-smoke");HornetRoutingBudgetSmoke app=new HornetRoutingBudgetSmoke();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);app.setSettings(s);app.setShowSettings(false);app.start();}
    public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int frames;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        @SuppressWarnings("unchecked") public void update(float dt){if(++frames<30)return;try{
            MonkeyGame game=getStateManager().getState(MonkeyGame.class);((Vector3f)field(game,"pos")).set(1005,39,1000);List<?> enemies=(List<?>)field(game,"enemies");List<Node> nodes=new ArrayList<>();for(Object enemy:enemies){Node n=(Node)field(enemy,"node");n.setLocalTranslation(1000,40,1000);nodes.add(n);}
            Class<?> cell=Class.forName("com.mygame.terrain.Cell");Constructor<?> constructor=cell.getDeclaredConstructor(int.class,int.class,int.class);constructor.setAccessible(true);Map<Object,Integer> blocks=(Map<Object,Integer>)field(game,"blocks");for(int x=2002;x<=2003;x++)for(int y=74;y<=86;y++)for(int z=1988;z<=2012;z++)blocks.put(constructor.newInstance(x,y,z),1);
            Method actors=MonkeyGame.class.getDeclaredMethod("updateActors",float.class);actors.setAccessible(true);Method collision=MonkeyGame.class.getDeclaredMethod("hornetCollision",Vector3f.class);collision.setAccessible(true);Vector3f target=new Vector3f(1005,40,1000);long max=0,total=0;int count=0;
            int reached=0;while(count++<2500 && reached<nodes.size()){long start=System.nanoTime();actors.invoke(game,.05f);long spent=System.nanoTime()-start;max=Math.max(max,spent);total+=spent;reached=0;for(Node node:nodes){check(!(Boolean)collision.invoke(game,node.getLocalTranslation()),"hornet entered wall: "+node.getLocalTranslation());if(node.getLocalTranslation().distance(target)<=1.35f)reached++;}}
            check(reached==nodes.size(),"only "+reached+" hornets routed");System.out.printf("HORNET_BUDGET_PASS hornets=%d frames=%d avg_ms=%.3f max_ms=%.3f%n",reached,count,total/1e6/count,max/1e6);getApplication().stop();
        }catch(Throwable error){error.printStackTrace();System.exit(2);}}
    });}
}
