import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import java.lang.reflect.*;
import java.util.Map;

/** Exercises falling after the starting floor has been mined and defeated-round saving. */
public class RespawnRecoverySmoke extends Main {
    static Object field(Object o, String name) throws Exception { Field f=o.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(o); }
    static void setInt(Object o, String name, int n) throws Exception { Field f=o.getClass().getDeclaredField(name); f.setAccessible(true); f.setInt(o,n); }
    static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
    public static void main(String[] args) {
        System.setProperty("jaimecanopy.saveDir", "/tmp/jaimecanopy-respawn-recovery");
        RespawnRecoverySmoke app=new RespawnRecoverySmoke(); AppSettings settings=new AppSettings(true);
        settings.setResolution(960,540); settings.setRenderer(AppSettings.LWJGL_OPENGL3); settings.setAudioRenderer(null);
        app.setSettings(settings); app.setShowSettings(false); app.start();
    }
    public void simpleInitApp() {
        super.simpleInitApp(); getStateManager().attach(new BaseAppState() {
            int stage, frames;
            protected void initialize(Application app) {} protected void cleanup(Application app) {}
            protected void onEnable() {} protected void onDisable() {}
            @SuppressWarnings("unchecked") public void update(float dt) { try {
                MonkeyGame game=getStateManager().getState(MonkeyGame.class);
                if (stage==0 && ++frames>20) {
                    Map<Object,Integer> blocks=(Map<Object,Integer>)field(game,"blocks");
                    Map<Object,Integer> edits=(Map<Object,Integer>)field(game,"edits");
                    Class<?> cell=Class.forName("com.mygame.terrain.Cell"); Constructor<?> make=cell.getDeclaredConstructor(int.class,int.class,int.class); make.setAccessible(true);
                    for(int x=14;x<=15;x++) for(int z=0;z<=1;z++) {Object c=make.newInstance(x,27,z); blocks.remove(c); edits.put(c,0);}
                    Vector3f pos=(Vector3f)field(game,"pos"); pos.set(100,-12.1f,100); setInt(game,"health",10); stage=1;
                } else if(stage==1) {
                    Vector3f pos=(Vector3f)field(game,"pos"); Method safe=MonkeyGame.class.getDeclaredMethod("safeLanding",Vector3f.class); safe.setAccessible(true);
                    check((Boolean)safe.invoke(game,pos),"respawn point has no support");
                    check((Integer)field(game,"health")==0 && (Boolean)field(game,"ended"),"lethal fall did not clamp health");
                    game.onAction("save",true,0); stage=2;
                } else if(stage==2 && !(Boolean)field(game,"saveBusy")) {
                    check("Game saved".equals(field(game,"message")),"defeated save failed: "+field(game,"message"));
                    game.onAction("restart",true,0); check(!(Boolean)field(game,"ended"),"ended round did not restart on one press"); game.onAction("restart",false,0); game.onAction("load",true,0); stage=3;
                } else if(stage==3 && !(Boolean)field(game,"saveBusy")) {
                    check((Boolean)field(game,"ended") && (Integer)field(game,"health")==0,"defeated round not restored");
                    com.jme3.scene.Node hud=(com.jme3.scene.Node)field(field(game,"hud"),"root");
                    check(hud.getChild("round-result")!=null && getInputManager().isCursorVisible() && com.simsilica.lemur.GuiGlobals.getInstance().isCursorEventsEnabled(),"loaded result menu or cursor not restored");
                    Map<Object,Integer> blocks=(Map<Object,Integer>)field(game,"blocks"); blocks.clear();
                    Method recover=MonkeyGame.class.getDeclaredMethod("safeRespawn"); recover.setAccessible(true); Vector3f point=(Vector3f)recover.invoke(game);
                    Method safe=MonkeyGame.class.getDeclaredMethod("safeLanding",Vector3f.class); safe.setAccessible(true);
                    check((Boolean)safe.invoke(game,point),"empty-world emergency pad unsupported");
                    check(blocks.size()==4,"emergency pad is not four blocks");
                    System.out.println("RESPAWN_RECOVERY_PASS: mined floor, lethal fall, save/load, empty-world pad"); stage=4; getApplication().stop();
                }
            } catch(Throwable failure) { failure.printStackTrace(); System.exit(2); }}
        });
    }
}
