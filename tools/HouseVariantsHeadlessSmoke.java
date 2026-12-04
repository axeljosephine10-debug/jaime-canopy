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
import java.util.Map;

/** Exercises versioned house voxels, clearance, harvesting and real asynchronous save/load. */
public class HouseVariantsHeadlessSmoke extends Main {
    static Object field(Object o,String name)throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    static void load(MonkeyGame g){g.onAction("load",true,0);g.onAction("load",false,0);g.onAction("load",true,0);g.onAction("load",false,0);}
    public static void main(String[] args){HouseVariantsHeadlessSmoke a=new HouseVariantsHeadlessSmoke();AppSettings s=new AppSettings(true);s.setAudioRenderer(null);s.setFrameRate(60);a.setSettings(s);a.setShowSettings(false);a.start(JmeContext.Type.Headless);}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int stage,frames;Object changed;int legacyCount;Method reset;Constructor<?> cell;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        @SuppressWarnings("unchecked") public void update(float dt){try{if(++frames<12)return;MonkeyGame g=getStateManager().getState(MonkeyGame.class);Map<Object,Integer> blocks=(Map<Object,Integer>)field(g,"blocks");
            if(stage==0){Class<?> c=Class.forName("com.mygame.terrain.Cell");cell=c.getDeclaredConstructor(int.class,int.class,int.class);cell.setAccessible(true);reset=MonkeyGame.class.getDeclaredMethod("reset",int.class);reset.setAccessible(true);reset.invoke(g,9);blocks=(Map<Object,Integer>)field(g,"blocks");check((Integer)field(g,"worldVersion")==9,"wrong generator");
                Method collision=MonkeyGame.class.getDeclaredMethod("collision",Vector3f.class);collision.setAccessible(true);
                for(int[] h:new int[][]{{22,0},{-25,-24},{0,24},{48,25}}){int x0=(h[0]+5)*2,x1=(h[0]+12)*2-1,z0=(h[1]-3)*2,z1=(h[1]+4)*2+1;int expected=(h[0]==0||h[0]==48)?11:6;
                    for(int x=x0-2;x<=x1+2;x++)for(int z=z0-2;z<=z1;z++){int d=Math.min(z-(z0-2),z1-z),y=38+Math.max(0,d/2);check(Integer.valueOf(expected).equals(blocks.get(cell.newInstance(x,y,z))),"missing roof upper "+h[0]+" "+x+","+y+","+z);check(blocks.containsKey(cell.newInstance(x,y-1,z)),"missing roof underside "+h[0]);}
                    for(float x=h[0]+4.2f;x<=h[0]+5.7f;x+=.25f){Vector3f p=new Vector3f(x,14.01f,h[1]+.5f);check(!(Boolean)collision.invoke(g,p),"blocked doorway "+h[0]+" at "+p);check((Boolean)collision.invoke(g,p.add(0,-.02f,0)),"unsupported doorway "+h[0]+" at "+p);}}
                changed=cell.newInstance(56,31,-6);check(Integer.valueOf(11).equals(blocks.get(changed)),"first house not pale");Vector3f pos=(Vector3f)field(g,"pos");Vector3f original=pos.clone();pos.set(28.25f,14.01f,-4.25f);getCamera().setLocation(pos.add(0,1.65f,0));getCamera().lookAtDirection(Vector3f.UNIT_Z,Vector3f.UNIT_Y);g.onAction("two",true,0);MiningSmokeSupport.mine(g);check(!blocks.containsKey(changed),"house wall did not mine");check((Integer)field(g,"palePlanks")==1,"wrong mined inventory");pos.set(original);getCamera().setLocation(pos.add(0,1.65f,0));g.onAction("save",true,0);stage=1;
            }else if(stage==1&&!(Boolean)field(g,"saveBusy")){check("Game saved".equals(field(g,"message")),"new save failed");reset.invoke(g,8);blocks=(Map<Object,Integer>)field(g,"blocks");check(Integer.valueOf(6).equals(blocks.get(changed)),"version 8 wall changed");legacyCount=blocks.size();check(legacyCount==356728,"version 8 terrain differs from baseline: "+legacyCount);load(g);stage=2;
            }else if(stage==2&&!(Boolean)field(g,"saveBusy")){blocks=(Map<Object,Integer>)field(g,"blocks");check((Integer)field(g,"worldVersion")==9&&!blocks.containsKey(changed)&&(Integer)field(g,"palePlanks")==1,"version 9 edit not restored");reset.invoke(g,8);blocks=(Map<Object,Integer>)field(g,"blocks");blocks.remove(changed);((Map<Object,Integer>)field(g,"edits")).put(changed,0);g.onAction("save",true,0);stage=3;
            }else if(stage==3&&!(Boolean)field(g,"saveBusy")){check("Game saved".equals(field(g,"message")),"legacy save failed");reset.invoke(g,9);load(g);stage=4;
            }else if(stage==4&&!(Boolean)field(g,"saveBusy")){blocks=(Map<Object,Integer>)field(g,"blocks");check((Integer)field(g,"worldVersion")==8&&blocks.size()==legacyCount-1&&!blocks.containsKey(changed),"legacy world or edit not preserved");System.out.println("HOUSE_VARIANTS_PASS continuous roofs, four doorways, editable pale wall, v9 and v8 saves");stage=5;getApplication().stop();}
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
