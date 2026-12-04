import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import java.lang.reflect.*;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** Tests model load, floor support and unobstructed space around each house table. */
public class HouseTableSmoke extends Main {
    static Object field(Object o,String n) throws Exception { Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o); }
    public static void main(String[] args) {
        System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-table-smoke");
        HouseTableSmoke a=new HouseTableSmoke();AppSettings s=new AppSettings(true);s.setResolution(960,540);
        s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();
    }
    public void simpleInitApp() { super.simpleInitApp();getStateManager().attach(new BaseAppState() {
        long start;
        protected void initialize(Application a){} protected void cleanup(Application a){} protected void onEnable(){} protected void onDisable(){}
        @SuppressWarnings("unchecked") public void update(float dt) { try {
            if(start==0)start=System.nanoTime();MonkeyGame g=getStateManager().getState(MonkeyGame.class);
            Object decor=field(g,"villageDecor");List<Spatial> tables=(List<Spatial>)field(decor,"tables");
            if(tables.size()!=4){if(System.nanoTime()-start>20_000_000_000L)throw new AssertionError("tables failed to load");return;}
            Class<?> cell=Class.forName("com.mygame.terrain.Cell");Method at=cell.getDeclaredMethod("at",Vector3f.class);at.setAccessible(true);
            Map<Object,Integer> blocks=(Map<Object,Integer>)field(g,"blocks");
            for(Spatial table:tables) {
                if(table.getCullHint()==Spatial.CullHint.Always)throw new AssertionError("table not supported");
                Vector3f p=table.getLocalTranslation();
                for(float dx:new float[]{-.48f,.48f})for(float dz:new float[]{-.28f,.28f}) {
                    if(!blocks.containsKey(at.invoke(null,p.add(dx,-.02f,dz))))throw new AssertionError("missing support");
                    for(float h:new float[]{.15f,.65f})if(blocks.containsKey(at.invoke(null,p.add(dx,h,dz))))throw new AssertionError("table intersects wall");
                }
            }
            Spatial first=tables.get(0);Vector3f p=first.getLocalTranslation();Object foot=at.invoke(null,p.add(-.48f,-.02f,-.28f));
            Integer prior=blocks.remove(foot);Method supported=MonkeyGame.class.getDeclaredMethod("decorSupported",Vector3f.class);supported.setAccessible(true);
            Predicate<Vector3f> check=v->{try{return (Boolean)supported.invoke(g,v);}catch(Exception e){throw new RuntimeException(e);}};
            Method refresh=decor.getClass().getDeclaredMethod("refresh",Predicate.class);refresh.setAccessible(true);refresh.invoke(decor,check);
            if(first.getCullHint()!=Spatial.CullHint.Always)throw new AssertionError("unsupported table visible");
            blocks.put(foot,prior);refresh.invoke(decor,check);
            if(first.getCullHint()==Spatial.CullHint.Always)throw new AssertionError("table did not reappear");
            System.out.println("HOUSE_TABLE_PASS: four models, clearance and floor support removal/repair");getApplication().stop();
        } catch(Throwable e){e.printStackTrace();System.exit(2);} }
    });}
}
