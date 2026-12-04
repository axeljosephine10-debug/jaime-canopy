import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import java.lang.reflect.*;
import java.util.*;

/** Tests actual generated terrain, traversal and version isolation for the western lookout. */
public class ObservatoryHeadlessSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void set(Object o,String n,Object v)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.set(o,v);}
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    public static void main(String[] args){ObservatoryHeadlessSmoke a=new ObservatoryHeadlessSmoke();AppSettings s=new AppSettings(true);s.setAudioRenderer(null);s.setFrameRate(60);a.setSettings(s);a.setShowSettings(false);a.start(JmeContext.Type.Headless);}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int frames;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        @SuppressWarnings("unchecked") public void update(float dt){try{if(++frames<20)return;MonkeyGame g=getStateManager().getState(MonkeyGame.class);com.jme3.scene.Node decorRoot=(com.jme3.scene.Node)field(field(g,"villageDecor"),"root");if(decorRoot.getChild("observatory-table")==null)return;Map<Object,Integer> blocks=(Map<Object,Integer>)field(g,"blocks");Class<?> cell=Class.forName("com.mygame.terrain.Cell");Constructor<?> ctor=cell.getDeclaredConstructor(int.class,int.class,int.class);ctor.setAccessible(true);Method reset=MonkeyGame.class.getDeclaredMethod("reset",int.class);reset.setAccessible(true);if(stage==1){if((Boolean)field(g,"saveBusy"))return;check("Game saved".equals(field(g,"message")),"save failed");reset.invoke(g,10);check(!blocks.containsKey(ctor.newInstance(-120,27,10)),"legacy world changed");g.onAction("load",true,0);g.onAction("load",false,0);g.onAction("load",true,0);g.onAction("load",false,0);stage=2;return;}if(stage==2){if((Boolean)field(g,"saveBusy"))return;check((Integer)field(g,"worldVersion")==11&&!blocks.containsKey(ctor.newInstance(-120,27,10)),"save edit not restored");System.out.println("OBSERVATORY_PASS floors, reward, stairs, v10 isolation and edited save");stage=3;getApplication().stop();return;}if(stage>0)return;check((Integer)field(g,"worldVersion")==11,"fresh generator not 11");Object fixture=ctor.newInstance(-120,27,10);check(blocks.containsKey(fixture),"observatory floor missing");
            boolean reward=false;for(Object pickup:(List<?>)field(g,"pickups")){NodeAccess p=new NodeAccess(pickup);if(Math.abs(p.x+67.25f)<.01f&&Math.abs(p.y-25)<.01f)reward=(Boolean)field(pickup,"supported");}check(reward,"upper reward missing or unsupported");Map<Object,Integer> generated=new HashMap<>(blocks);reset.invoke(g,11);check(generated.equals(blocks),"generator 11 changed on regeneration");
            Vector3f p=(Vector3f)field(g,"pos");p.set(-69.35f,14.01f,-2f);((Vector3f)field(g,"velocity")).set(0,0,0);set(g,"grounded",true);getCamera().setLocation(p.add(0,1.65f,0));getCamera().lookAtDirection(Vector3f.UNIT_X,Vector3f.UNIT_Y);g.onAction("forward",true,0);
            for(int i=0;i<800&&p.x< -57.75f;i++)g.update(1f/60f);g.onAction("forward",false,0);check(p.x>=-57.75f&&p.y>18.8f,"first flight blocked "+p);
            ((Vector3f)field(g,"velocity")).set(0,0,0);getCamera().lookAtDirection(Vector3f.UNIT_Z,Vector3f.UNIT_Y);g.onAction("forward",true,0);for(int i=0;i<260&&p.z<2f;i++)g.update(1f/60f);g.onAction("forward",false,0);check(p.z>=2f&&p.y>18.8f,"middle landing blocked "+p);
            ((Vector3f)field(g,"velocity")).set(0,0,0);getCamera().lookAtDirection(Vector3f.UNIT_X.negate(),Vector3f.UNIT_Y);g.onAction("forward",true,0);for(int i=0;i<800&&p.x> -68f;i++)g.update(1f/60f);g.onAction("forward",false,0);check(p.x<=-68f&&p.y>23.8f,"upper flight blocked "+p);
            ((Vector3f)field(g,"velocity")).set(0,0,0);getCamera().lookAtDirection(Vector3f.UNIT_Z,Vector3f.UNIT_Y);int bananasBefore=(Integer)field(g,"bananas");g.onAction("forward",true,0);for(int i=0;i<240&&(Integer)field(g,"bananas")==bananasBefore;i++)g.update(1f/60f);g.onAction("forward",false,0);check((Integer)field(g,"bananas")>=bananasBefore+3,"upper reward cannot be collected "+p);
            Object edited=ctor.newInstance(-120,27,10);blocks.remove(edited);((Map<Object,Integer>)field(g,"edits")).put(edited,0);g.onAction("save",true,0);stage=1;
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
        int stage;
    });}
    static class NodeAccess{float x,y;NodeAccess(Object pickup)throws Exception{com.jme3.scene.Node node=(com.jme3.scene.Node)field(pickup,"node");x=node.getLocalTranslation().x;y=node.getLocalTranslation().y;}}
}
