import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.bounding.BoundingBox;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import com.simsilica.lemur.Label;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

/** Exercises actual nearest-enemy selection and HUD layout without touching save data. */
public class HornetLocatorHeadlessSmoke extends Main {
    static Object field(Object o, String name) throws Exception { Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o); }
    static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
    public static void main(String[] args) { HornetLocatorHeadlessSmoke app=new HornetLocatorHeadlessSmoke(); AppSettings s=new AppSettings(true);s.setAudioRenderer(null);s.setResolution(Integer.getInteger("ui.width",960),Integer.getInteger("ui.height",540));app.setSettings(s);app.setShowSettings(false);app.start(JmeContext.Type.Headless); }
    @Override public void simpleInitApp() { super.simpleInitApp();getStateManager().attach(new BaseAppState() {
        int frames;
        protected void initialize(Application app) { }
        protected void cleanup(Application app) { }
        protected void onEnable() { }
        protected void onDisable() { }
        public void update(float dt) { try {
            if (++frames < 15) return;
            MonkeyGame game=getStateManager().getState(MonkeyGame.class);
            List<?> enemies=(List<?>)field(game,"enemies");
            check(enemies.size()>=2,"missing enemies");
            Vector3f eye=getCamera().getLocation().clone();
            getCamera().lookAtDirection(Vector3f.UNIT_Z,Vector3f.UNIT_Y);
            for (Object e : enemies) ((Node)field(e,"node")).setLocalTranslation(eye.add(200,0,0));
            ((Node)field(enemies.get(0),"node")).setLocalTranslation(eye.add(0,0,10));
            ((Node)field(enemies.get(1),"node")).setLocalTranslation(eye.add(5,0,0));
            Method update=MonkeyGame.class.getDeclaredMethod("updateHud");update.setAccessible(true);update.invoke(game);
            Object hud=field(game,"hud");Label locator=(Label)field(hud,"nearestHornet");
            check("NEAREST  RIGHT  ~5m".equals(locator.getText()),"wrong nearest: "+locator.getText());
            getCamera().lookAtDirection(Vector3f.UNIT_X,Vector3f.UNIT_Y);update.invoke(game);
            check("NEAREST  AHEAD  ~5m".equals(locator.getText()),"bearing did not follow camera: "+locator.getText());
            Node root=(Node)field(hud,"root");root.updateGeometricState();BoundingBox b=(BoundingBox)locator.getWorldBound();
            check(b!=null && b.getCenter().x-b.getXExtent()>=0 && b.getCenter().x+b.getXExtent()<=getCamera().getWidth() && b.getCenter().y-b.getYExtent()>=0 && b.getCenter().y+b.getYExtent()<=getCamera().getHeight(),"locator outside viewport");
            enemies.clear();update.invoke(game);check(locator.getText().isEmpty(),"locator remains after last enemy");
            System.out.println("HORNET_LOCATOR_PASS "+getCamera().getWidth()+"x"+getCamera().getHeight()+" nearest, camera bearing, layout, empty");getApplication().stop();
        } catch(Throwable ex) { ex.printStackTrace();System.exit(2); } }
    }); }
}
