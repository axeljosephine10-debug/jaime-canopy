import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.scene.Node;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import java.lang.reflect.*;

/** Checks which worlds may expose or trigger expansion. */
public class WorldExpansionEligibilityHeadlessSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void set(Object o,String n,Object v)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.set(o,v);}
    static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    static boolean button(Node root){final boolean[] found={false};root.depthFirstTraversal(s->{if("pause-expandWorld".equals(s.getName()))found[0]=true;});return found[0];}
    public static void main(String[] args){WorldExpansionEligibilityHeadlessSmoke a=new WorldExpansionEligibilityHeadlessSmoke();AppSettings s=new AppSettings(true);s.setAudioRenderer(null);s.setFrameRate(60);a.setSettings(s);a.setShowSettings(false);a.start(JmeContext.Type.Headless);}
    public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int frames;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{if(++frames<20)return;MonkeyGame g=getStateManager().getState(MonkeyGame.class);g.onAction("pause",true,0);Node root=(Node)field(field(g,"hud"),"root");check(!button(root),"current world showed upgrade");g.onAction("expandWorld",true,0);check(!(Boolean)field(g,"expandingWorld"),"current world accepted upgrade");Method reset=MonkeyGame.class.getDeclaredMethod("reset",int.class);reset.setAccessible(true);reset.invoke(g,8);check(!button(root),"old version 8 showed upgrade");g.onAction("expandWorld",true,0);check(!(Boolean)field(g,"expandingWorld"),"version 8 accepted upgrade");reset.invoke(g,10);check(button(root),"version 10 missing upgrade");reset.invoke(g,9);check(button(root),"version 9 missing upgrade");com.jme3.math.Vector3f pos=(com.jme3.math.Vector3f)field(g,"pos");com.jme3.math.Vector3f original=pos.clone();pos.set(45,14,0);g.onAction("expandWorld",true,0);check((Long)field(g,"expandDeadline")==0L,"far player was allowed to confirm");pos.set(original);g.onAction("expandWorld",true,0);check((Long)field(g,"expandDeadline")!=0L,"central player was not offered confirmation");set(g,"expandDeadline",System.nanoTime()-1);g.update(.016f);check((Long)field(g,"expandDeadline")==0L,"expired confirmation did not clear");set(g,"expansionRestoreFailed",true);g.onAction("pause",true,0);check((Boolean)field(g,"manualPause"),"failed restoration allowed resume");set(g,"expansionRestoreFailed",false);set(g,"ended",true);g.update(.016f);check(!button(root),"defeated round showed upgrade");System.out.println("WORLD_EXPANSION_ELIGIBILITY_PASS v8, v9, v10, v11 and ended states");getApplication().stop();
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
