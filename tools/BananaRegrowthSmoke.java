import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

/** Exercises harvesting, save/load, and regrowth through actual game state. */
public class BananaRegrowthSmoke extends Main {
    static Object field(Object o, String name) throws Exception { Field f=o.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(o); }
    static void setFloat(Object o, String name, float value) throws Exception { Field f=o.getClass().getDeclaredField(name); f.setAccessible(true); f.setFloat(o,value); }
    static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
    public static void main(String[] args) {
        System.setProperty("jaimecanopy.saveDir", "/tmp/jaimecanopy-regrowth-smoke");
        BananaRegrowthSmoke app=new BananaRegrowthSmoke(); AppSettings s=new AppSettings(true); s.setResolution(960,540); s.setRenderer(AppSettings.LWJGL_OPENGL3); s.setAudioRenderer(null); app.setSettings(s); app.setShowSettings(false); app.start();
    }
    public void simpleInitApp() {
        super.simpleInitApp();
        getStateManager().attach(new BaseAppState() {
            int stage, frames, afterHarvest; Vector3f location;
            protected void initialize(Application a) {} protected void cleanup(Application a) {} protected void onEnable() {} protected void onDisable() {}
            public void update(float dt) {
                try {
                    MonkeyGame g=getStateManager().getState(MonkeyGame.class);
                    if (stage==0 && ++frames>=20) {
                        Object patch=((List<?>)field(g,"pickups")).get(0); Node node=(Node)field(patch,"node"); location=node.getLocalTranslation().clone(); Node fruit=(Node)field(patch,"fruit"); Vector3f visual=location.add(((Node)field(patch,"patch")).getLocalTranslation());
                        Vector3f pos=(Vector3f)field(g,"pos"); Vector3f old=pos.clone(); pos.set(visual.add(0,-1,0));
                        int before=(Integer)field(g,"bananas"); Method update=MonkeyGame.class.getDeclaredMethod("updateActors",float.class); update.setAccessible(true); update.invoke(g,.01f);
                        afterHarvest=(Integer)field(g,"bananas"); check(afterHarvest==before+3,"harvest yield"); check((Float)field(patch,"remaining")>44,"regrowth timer not set"); check(fruit.getLocalCullHint()==Spatial.CullHint.Always,"harvest remains visible");
                        update.invoke(g,.01f); check((Integer)field(g,"bananas")==afterHarvest,"duplicate harvest"); pos.set(old); setFloat(patch,"remaining",30f); g.onAction("save",true,0); stage=1;
                    } else if (stage==1 && !(Boolean)field(g,"saveBusy")) { check("Game saved".equals(field(g,"message")),"save failed"); g.onAction("load",true,0); stage=2; }
                    else if (stage==2 && !(Boolean)field(g,"saveBusy")) {
                        Object found=null; for(Object patch:(List<?>)field(g,"pickups")) { Node n=(Node)field(patch,"node"); if(n.getLocalTranslation().equals(location)) found=patch; }
                        check(found!=null,"patch missing after load"); check((Float)field(found,"remaining")>29f && (Float)field(found,"remaining")<=30f,"timer not preserved");
                        Method update=MonkeyGame.class.getDeclaredMethod("updateActors",float.class); update.setAccessible(true); update.invoke(g,31f); Node n=(Node)field(found,"fruit"); check(n.getLocalCullHint()!=Spatial.CullHint.Always,"patch did not regrow"); Vector3f visual=location.add(((Node)field(found,"patch")).getLocalTranslation());
                        Vector3f pos=(Vector3f)field(g,"pos"); pos.set(visual.add(0,-1,0)); int before=(Integer)field(g,"bananas"); update.invoke(g,.01f); check((Integer)field(g,"bananas")==before+3,"regrown harvest failed");
                        System.out.println("BANANA_REGROWTH_PASS harvest, cooldown, save/load, regrowth and second harvest"); stage=3; getApplication().stop();
                    }
                } catch(Throwable e) { e.printStackTrace(); System.exit(2); }
            }
        });
    }
}
