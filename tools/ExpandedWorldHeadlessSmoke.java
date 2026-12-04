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
import java.util.List;
import java.util.Map;

/** Tests exploration routes, editable landmarks and versioned save/load. */
public class ExpandedWorldHeadlessSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void set(Object o,String n,Object value)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.set(o,value);}
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    static void load(MonkeyGame g){g.onAction("load",true,0);g.onAction("load",false,0);g.onAction("load",true,0);g.onAction("load",false,0);}
    static void segment(Method collision,MonkeyGame g,float ax,float az,float bx,float bz)throws Exception{
        int steps=(int)Math.ceil(Math.hypot(bx-ax,bz-az)*8);for(int i=0;i<=steps;i++){float t=i/(float)Math.max(1,steps);Vector3f p=new Vector3f(ax+(bx-ax)*t,14.01f,az+(bz-az)*t);check(!(Boolean)collision.invoke(g,p),"blocked route "+p);check((Boolean)collision.invoke(g,p.add(0,-.08f,0)),"unsupported route "+p);}}
    public static void main(String[] args){ExpandedWorldHeadlessSmoke app=new ExpandedWorldHeadlessSmoke();AppSettings s=new AppSettings(true);s.setAudioRenderer(null);s.setFrameRate(60);app.setSettings(s);app.setShowSettings(false);app.start(JmeContext.Type.Headless);}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int stage,frames;Object edit;Constructor<?> cell;Method reset;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        @SuppressWarnings("unchecked") public void update(float dt){try{if(++frames<20)return;MonkeyGame g=getStateManager().getState(MonkeyGame.class);Map<Object,Integer> blocks=(Map<Object,Integer>)field(g,"blocks");
            if(stage==0){Class<?> c=Class.forName("com.mygame.terrain.Cell");cell=c.getDeclaredConstructor(int.class,int.class,int.class);cell.setAccessible(true);reset=MonkeyGame.class.getDeclaredMethod("reset",int.class);reset.setAccessible(true);reset.invoke(g,10);check((Integer)field(g,"worldVersion")==10,"wrong world version");
                for(int[] tree:new int[][]{{74,0},{-74,0},{0,74},{0,-74}})check(blocks.containsKey(cell.newInstance(tree[0]*2,0,tree[1]*2)),"missing outer tree");
                Method collision=MonkeyGame.class.getDeclaredMethod("collision",Vector3f.class);collision.setAccessible(true);
                segment(collision,g,44.5f,.25f,78.5f,.25f);segment(collision,g,.25f,44.5f,.25f,74.25f);segment(collision,g,.25f,74.25f,5.5f,74.25f);
                segment(collision,g,5.5f,74.25f,7.2f,74.25f);segment(collision,g,7.2f,74.25f,7.2f,77.75f);segment(collision,g,7.2f,77.75f,9.5f,77.75f);segment(collision,g,9.5f,77.75f,9.5f,70.5f);segment(collision,g,9.5f,70.5f,12f,70.5f);segment(collision,g,12f,70.5f,12f,77.75f);segment(collision,g,12f,77.75f,15.5f,77.75f);
                Vector3f p=(Vector3f)field(g,"pos");p.set(78.4f,14.01f,-2f);((Vector3f)field(g,"velocity")).set(0,0,0);set(g,"grounded",true);getCamera().setLocation(p.add(0,1.65f,0));getCamera().lookAtDirection(Vector3f.UNIT_X,Vector3f.UNIT_Y);g.onAction("forward",true,0);
                for(int i=0;i<500&&p.x<87.35f;i++)g.update(1f/60f);g.onAction("forward",false,0);check(p.x>=87.35f&&p.y>17.8f,"first staircase blocked "+p);
                ((Vector3f)field(g,"velocity")).set(0,0,0);getCamera().lookAtDirection(Vector3f.UNIT_Z,Vector3f.UNIT_Y);g.onAction("forward",true,0);for(int i=0;i<200&&p.z<1.6f;i++)g.update(1f/60f);g.onAction("forward",false,0);check(p.z>=1.6f&&p.y>17.8f,"landing blocked "+p);
                ((Vector3f)field(g,"velocity")).set(0,0,0);getCamera().lookAtDirection(Vector3f.UNIT_X.negate(),Vector3f.UNIT_Y);g.onAction("forward",true,0);for(int i=0;i<500&&p.x>79.5f;i++)g.update(1f/60f);g.onAction("forward",false,0);check(p.x<=79.5f&&p.y>21.8f,"second staircase blocked "+p);
                List<?> pickups=(List<?>)field(g,"pickups");int supported=0;for(Object pickup:pickups){NodeAccess n=new NodeAccess(pickup);if(n.x>70&&n.y>=18&&(Boolean)field(pickup,"supported"))supported++;}check(supported>=2,"upper rewards unsupported "+supported);
                edit=cell.newInstance(160,27,-7);check(blocks.containsKey(edit),"workshop edit fixture missing");blocks.remove(edit);((Map<Object,Integer>)field(g,"edits")).put(edit,0);g.onAction("save",true,0);stage=1;
            }else if(stage==1&&!(Boolean)field(g,"saveBusy")){check("Game saved".equals(field(g,"message")),"save failed");reset.invoke(g,9);blocks=(Map<Object,Integer>)field(g,"blocks");check(!blocks.containsKey(cell.newInstance(148,0,0)),"legacy world gained new tree");load(g);stage=2;
            }else if(stage==2&&!(Boolean)field(g,"saveBusy")){blocks=(Map<Object,Integer>)field(g,"blocks");check((Integer)field(g,"worldVersion")==10&&!blocks.containsKey(edit),"expanded world edit not restored");check(blocks.containsKey(cell.newInstance(148,0,0)),"expanded tree not restored");System.out.println("EXPANDED_WORLD_PASS routes, staircase, rewards, editable v10 and v9 isolation");stage=3;getApplication().stop();}
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
    static final class NodeAccess{final float x,y;NodeAccess(Object pickup)throws Exception{com.jme3.scene.Node node=(com.jme3.scene.Node)field(pickup,"node");x=node.getLocalTranslation().x;y=node.getLocalTranslation().y;}}
}
