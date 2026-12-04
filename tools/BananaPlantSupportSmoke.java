import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import java.lang.reflect.*;
import java.util.*;

/** Checks every generated plant has support and reacts to a removed/restored voxel. */
public class BananaPlantSupportSmoke extends Main {
    static Object field(Object o, String name) throws Exception { Field f=o.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(o); }
    static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
    public static void main(String[] args) {
        System.setProperty("jaimecanopy.saveDir", "/tmp/jaimecanopy-plant-support-smoke");
        BananaPlantSupportSmoke app=new BananaPlantSupportSmoke(); AppSettings settings=new AppSettings(true); settings.setResolution(960,540); settings.setRenderer(AppSettings.LWJGL_OPENGL3); settings.setAudioRenderer(null); app.setSettings(settings); app.setShowSettings(false); app.start();
    }
    public void simpleInitApp() { super.simpleInitApp(); getStateManager().attach(new BaseAppState() {
        int frames; protected void initialize(Application a) {} protected void cleanup(Application a) {} protected void onEnable() {} protected void onDisable() {}
        @SuppressWarnings("unchecked") public void update(float dt) { if (++frames < 30) return; try {
            MonkeyGame game=getStateManager().getState(MonkeyGame.class); List<?> pickups=(List<?>)field(game,"pickups"); check(pickups.size()==50,"patch count");
            for(Object pickup:pickups) check((Boolean)field(pickup,"supported"),"unsupported generated patch");
            Object pickup=pickups.get(0); Node root=(Node)field(pickup,"node"), patch=(Node)field(pickup,"patch"); Vector3f original=patch.getLocalTranslation().clone(); Vector3f support=root.getLocalTranslation().add(original).addLocal(0,-1.03f,0);
            Class<?> cell=Class.forName("com.mygame.terrain.Cell"); Method at=cell.getDeclaredMethod("at",Vector3f.class); at.setAccessible(true); Object key=at.invoke(null,support);
            Map<Object,Integer> blocks=(Map<Object,Integer>)field(game,"blocks"); Integer old=blocks.remove(key); check(old!=null,"support voxel missing"); Method refresh=MonkeyGame.class.getDeclaredMethod("refreshPickupSupports"); refresh.setAccessible(true); refresh.invoke(game);
            check(!(Boolean)field(pickup,"supported") && patch.getLocalCullHint()==Spatial.CullHint.Always,"plant persists without support"); check(patch.getLocalTranslation().equals(original),"plant moved after removal");
            ((Map<Object,Integer>)field(game,"edits")).put(key,0);
            Method snapshot=MonkeyGame.class.getDeclaredMethod("snapshot"); snapshot.setAccessible(true); Object saved=snapshot.invoke(game);
            Method restore=MonkeyGame.class.getDeclaredMethod("restore",Class.forName("com.mygame.SaveData")); restore.setAccessible(true); restore.invoke(game,saved);
            Object loaded=null; for(Object candidate:(List<?>)field(game,"pickups")) if(((Node)field(candidate,"node")).getLocalTranslation().equals(root.getLocalTranslation())) loaded=candidate;
            check(loaded!=null,"patch missing on restore"); Node loadedPatch=(Node)field(loaded,"patch"); check(loadedPatch.getLocalTranslation().equals(original),"anchor changed on restore");
            check(!(Boolean)field(loaded,"supported") && loadedPatch.getLocalCullHint()==Spatial.CullHint.Always,"unsupported plant appeared on restore");
            blocks=(Map<Object,Integer>)field(game,"blocks"); blocks.put(key,old); refresh.invoke(game); check((Boolean)field(loaded,"supported") && loadedPatch.getLocalCullHint()!=Spatial.CullHint.Always,"plant did not return after restoration");
            System.out.println("BANANA_SUPPORT_PASS 50 supported patches, removal, save/load, and restoration"); getApplication().stop();
        } catch(Throwable error) { error.printStackTrace(); System.exit(2); } }
    }); }
}
