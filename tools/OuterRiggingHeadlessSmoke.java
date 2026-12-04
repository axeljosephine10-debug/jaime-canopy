import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import java.lang.reflect.*;
import java.util.Map;
import java.util.function.Predicate;

/** Exercises expansion decoration against actual generated and edited voxels. */
public class OuterRiggingHeadlessSmoke extends Main {
    static Object field(Object o, String name) throws Exception { Field f=o.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(o); }
    static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
    static long visible(Node root) { return root.getChildren().stream().filter(s -> s.getLocalCullHint()==Spatial.CullHint.Inherit).count(); }
    public static void main(String[] args) { OuterRiggingHeadlessSmoke app=new OuterRiggingHeadlessSmoke(); AppSettings settings=new AppSettings(true); settings.setAudioRenderer(null); app.setSettings(settings); app.setShowSettings(false); app.start(JmeContext.Type.Headless); }
    @Override public void simpleInitApp() { super.simpleInitApp(); getStateManager().attach(new BaseAppState() {
        int frames;
        protected void initialize(Application app) {} protected void cleanup(Application app) {} protected void onEnable() {} protected void onDisable() {}
        @SuppressWarnings("unchecked") public void update(float dt) { try {
            if (++frames < 20) return;
            MonkeyGame game=getStateManager().getState(MonkeyGame.class);
            Object cranes=field(game,"jungleCranes"), ropes=field(game,"villageRopes");
            Node craneRoot=(Node)getRootNode().getChild("jungle-cranes"), ropeRoot=(Node)getRootNode().getChild("village-ropes");
            Spatial crane=craneRoot.getChild(2);
            Method supported=MonkeyGame.class.getDeclaredMethod("decorSupported", Vector3f.class); supported.setAccessible(true);
            Predicate<Vector3f> solid=p -> { try { return (Boolean)supported.invoke(game,p); } catch(Exception e) { throw new RuntimeException(e); } };
            Method cr=cranes.getClass().getDeclaredMethod("refresh",Predicate.class), rr=ropes.getClass().getDeclaredMethod("refresh",Predicate.class);
            cr.setAccessible(true); rr.setAccessible(true);
            check(crane.getLocalCullHint()==Spatial.CullHint.Inherit,"workshop crane hidden in generated world");
            Method count=ropes.getClass().getDeclaredMethod("visibleSpanCount"); count.setAccessible(true);
            long before=(Long)count.invoke(ropes);
            Class<?> cellClass=Class.forName("com.mygame.terrain.Cell"); Constructor<?> cell=cellClass.getDeclaredConstructor(int.class,int.class,int.class);cell.setAccessible(true);
            Map<Object,Integer> blocks=(Map<Object,Integer>)field(game,"blocks");
            Object post=cell.newInstance(163,29,8); Integer postType=blocks.remove(post); check(postType!=null,"missing rope post");
            rr.invoke(ropes,solid); check((Long)count.invoke(ropes)==before-2,"rope post did not remove two spans");
            blocks.put(post,postType); rr.invoke(ropes,solid); check((Long)count.invoke(ropes)==before,"ropes did not return");
            Object obstacle=cell.newInstance(176,31,9); check(!blocks.containsKey(obstacle),"crane clearance fixture occupied");
            blocks.put(obstacle,1); cr.invoke(cranes,solid); check(crane.getLocalCullHint()==Spatial.CullHint.Always,"crane overlaps edited voxel");
            blocks.remove(obstacle); cr.invoke(cranes,solid); check(crane.getLocalCullHint()==Spatial.CullHint.Inherit,"crane did not return");
            Object floor=cell.newInstance(176,27,9); Integer floorType=blocks.remove(floor); check(floorType!=null,"missing crane support");
            cr.invoke(cranes,solid); check(crane.getLocalCullHint()==Spatial.CullHint.Always,"crane survived removed support");
            blocks.put(floor,floorType); cr.invoke(cranes,solid); check(crane.getLocalCullHint()==Spatial.CullHint.Inherit,"crane support restoration failed");
            Method reset=MonkeyGame.class.getDeclaredMethod("reset",int.class);reset.setAccessible(true);reset.invoke(game,9);
            check(crane.getLocalCullHint()==Spatial.CullHint.Always,"legacy world gained expansion crane");
            reset.invoke(game,10); check(crane.getLocalCullHint()==Spatial.CullHint.Inherit,"expanded crane missing after reset");
            System.out.println("OUTER_RIGGING_PASS actual support, edits, clearance and world version"); getApplication().stop();
        } catch(Throwable e) { e.printStackTrace(); System.exit(2); } }
    }); }
}
