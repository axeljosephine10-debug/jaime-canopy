import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.system.AppSettings;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

/** Graphical integration smoke: synthetic action events, no hardware input. */
public class DeferredCombatSmoke extends Main {
    @Override public void loseFocus() {}
    private static Object field(Object o, String name) throws Exception {
        Field f=o.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(o);
    }
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        DeferredCombatSmoke app=new DeferredCombatSmoke(); AppSettings settings=new AppSettings(true);
        settings.setResolution(960,540); settings.setRenderer(AppSettings.LWJGL_OPENGL3);
        settings.setAudioRenderer(null); app.setSettings(settings); app.setShowSettings(false); app.start();
    }
    @Override public void simpleInitApp() {
        super.simpleInitApp();
        getStateManager().attach(new BaseAppState() {
            private int stage, frames;
            private float elapsed;
            private Object enemy, wall;
            private final java.util.Map<Object,Integer> replaced = new java.util.HashMap<>();
            private Node enemyNode;
            private Vector3f enemyLocation;
            private Map<Object,Integer> blocks;
            protected void initialize(Application app) {}
            protected void cleanup(Application app) {}
            protected void onEnable() {}
            protected void onDisable() {}
            @SuppressWarnings("unchecked")
            public void update(float dt) {
                try {
                    MonkeyGame game=getStateManager().getState(MonkeyGame.class);
                    if (stage==0) {
                        if (++frames < 30 || field(game,"bananaShotPrototype")==null) return;
                        Object pipeline=field(field(game,"graphicsState"),"customPipeline");
                        check(!(Boolean)field(pipeline,"disabled"),"deferred renderer fell back");
                        Object geometryPass=field(pipeline,"geometryPass");
                        if(geometryPass==null || ((java.util.Set<?>)field(geometryPass,"rendered")).isEmpty()) return;
                        Vector3f player=(Vector3f)field(game,"pos");
                        player.z = (float)Math.floor(player.z * 2f) * .5f + .25f;
                        Vector3f p=player.clone();
                        getCamera().setLocation(p.add(0,1.67f,0));
                        enemyLocation=p.add(3.5f,1.65f,0);
                        List<?> enemies=(List<?>)field(game,"enemies"); enemy=enemies.get(0);
                        enemyNode=(Node)field(enemy,"node");
                        enemyNode.setLocalTranslation(enemyLocation);
                        ((Vector3f)field(enemy,"home")).set(enemyLocation);
                        getCamera().lookAtDirection(Vector3f.UNIT_X,Vector3f.UNIT_Y);
                        Class<?> cell=Class.forName("com.mygame.terrain.Cell");
                        Constructor<?> ctor=cell.getDeclaredConstructor(int.class,int.class,int.class);
                        ctor.setAccessible(true);
                        wall=ctor.newInstance((int)Math.floor((p.x+2)*2), (int)Math.floor((p.y+1.65f)*2), (int)Math.floor(p.z*2));
                        blocks=(Map<Object,Integer>)field(game,"blocks");
                        int cx=(int)Math.floor((p.x+2)*2), cy=(int)Math.floor((p.y+1.65f)*2), cz=(int)Math.floor(p.z*2);
                        for(int dy=-1;dy<=1;dy++) for(int dz=-1;dz<=1;dz++) {
                            Object cellPos=ctor.newInstance(cx,cy+dy,cz+dz);replaced.put(cellPos,blocks.get(cellPos));blocks.put(cellPos,1);
                        }
                        System.out.println("COMBAT_SETUP hp="+field(enemy,"hp")+" player="+p+" camera="+getCamera().getLocation()+" target="+enemyLocation);
                        game.onAction("use",true,0);
                        stage=1; frames=0; elapsed=0;
                    } else if (stage==1) {
                        enemyNode.setLocalTranslation(enemyLocation);
                        elapsed += dt; if (elapsed < 1f) return;
                        check(((Integer)field(enemy,"hp"))==3,"enemy was hit through wall, hp="+field(enemy,"hp"));
                        for(java.util.Map.Entry<Object,Integer> entry:replaced.entrySet()) {
                            if(entry.getValue()==null)blocks.remove(entry.getKey()); else blocks.put(entry.getKey(),entry.getValue());
                        }
                        getCamera().setLocation(((Vector3f)field(game,"pos")).add(0,1.67f,0));
                        getCamera().lookAtDirection(Vector3f.UNIT_X,Vector3f.UNIT_Y);
                        for(int i=0;i<3;i++) game.onAction("use",true,0);
                        stage=2; frames=0; elapsed=0;
                    } else if (stage==2) {
                        enemyNode.setLocalTranslation(enemyLocation);
                        elapsed += dt; if (elapsed < 1f) return;
                        check(!((List<?>)field(game,"enemies")).contains(enemy),"three direct hits did not defeat enemy: hp="+field(enemy,"hp")+" shots="+((List<?>)field(game,"shots")).size()+" paused="+field(game,"manualPause"));
                        check(((Integer)field(game,"bananas"))==1,"shots did not consume bananas");
                        System.out.println("DEFERRED_COMBAT_SMOKE_PASS: wall blocks shot; three clear hits defeat enemy");
                        stage=3; getApplication().stop();
                    }
                } catch(Throwable t) {t.printStackTrace(); System.exit(2);}
            }
        });
    }
}
