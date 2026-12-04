import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import java.lang.reflect.Field;

/** Exercises real game-loop culling and restoring when the player moves. */
public class FarFoliageHeadlessSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    public static void main(String[] args){FarFoliageHeadlessSmoke a=new FarFoliageHeadlessSmoke();AppSettings s=new AppSettings(true);s.setAudioRenderer(null);s.setFrameRate(60);a.setSettings(s);a.setShowSettings(false);a.start(JmeContext.Type.Headless);}
    public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int stage,frames;Geometry leaf;Vector3f near;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);frames++;if(stage==0 && frames<60)return;
            if(stage==0){Node world=(Node)field(g,"world");final Geometry[] found={null};world.depthFirstTraversal(s->{if(found[0]==null&&s instanceof Geometry&&"foliage-details".equals(s.getName())&&s.getLocalCullHint()==Spatial.CullHint.Always&&s.getWorldBound()!=null)found[0]=(Geometry)s;});leaf=found[0];check(leaf!=null,"game update did not hide distant foliage");near=leaf.getWorldBound().getCenter().clone();near.y=Math.max(-5,near.y-1.65f);frames=0;stage=1;}
            else if(stage==1){((Vector3f)field(g,"pos")).set(near);((Vector3f)field(g,"velocity")).set(0,0,0);if(frames>=60){check(leaf.getLocalCullHint()==Spatial.CullHint.Inherit,"near detail did not return");frames=0;stage=2;}}
            else if(stage==2){((Vector3f)field(g,"pos")).set(500,14,500);((Vector3f)field(g,"velocity")).set(0,0,0);if(frames>=60){check(leaf.getLocalCullHint()==Spatial.CullHint.Always,"far detail did not hide again");System.out.println("FAR_FOLIAGE_HEADLESS_PASS game update hides and restores during movement");stage=3;getApplication().stop();}}
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
