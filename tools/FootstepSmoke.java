import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.audio.AudioNode;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.util.Map;

/** Exercises real movement cadence and OpenAL cue loading in an isolated session. */
public class FootstepSmoke extends Main {
    static Object field(Object o, String name) throws Exception { Field f=o.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(o); }
    static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
    public static void main(String[] args) {
        if (System.getProperty("jaimecanopy.saveDir") == null) System.setProperty("jaimecanopy.saveDir", "/tmp/jaimecanopy-footsteps-smoke");
        FootstepSmoke app=new FootstepSmoke(); AppSettings settings=new AppSettings(true); settings.setResolution(960,540); settings.setRenderer(AppSettings.LWJGL_OPENGL3); settings.setAudioRenderer(AppSettings.LWJGL_OPENAL); app.setSettings(settings); app.setShowSettings(false); app.start();
    }
    @SuppressWarnings("unchecked")
    static void testSurfaces(MonkeyGame game) throws Exception {
        Map<Object, AudioNode> sounds=(Map<Object,AudioNode>)field(field(field(game,"audio"),"sounds"),"sounds");
        Class<?> cell=Class.forName("com.mygame.terrain.Cell"); Constructor<?> constructor=cell.getDeclaredConstructor(int.class,int.class,int.class); constructor.setAccessible(true);
        Map<Object,Integer> blocks=(Map<Object,Integer>)field(game,"blocks"); Object top=constructor.newInstance(200,27,200), below=constructor.newInstance(200,26,200);
        ((Vector3f)field(game,"pos")).set(100.25f,14.01f,100.25f); Object audio=field(game,"audio"); Method play=audio.getClass().getDeclaredMethod("playFootstep",Vector3f.class); play.setAccessible(true);
        for(Map.Entry<Object,AudioNode> entry:sounds.entrySet()) if(entry.getKey().toString().startsWith("STEP_")) entry.getValue().setVolume(1f);
        blocks.put(top,3); play.invoke(audio,field(game,"pos"));
        boolean leavesPlayed=false, woodPlayed=false; for(Map.Entry<Object,AudioNode> entry:sounds.entrySet()) { String key=entry.getKey().toString(); if(key.startsWith("STEP_LEAVES") && entry.getValue().getVolume()<1) leavesPlayed=true; if(key.startsWith("STEP_WOOD") && entry.getValue().getVolume()<1) woodPlayed=true; }
        check(leavesPlayed && !woodPlayed,"leaf surface chose wrong cue");
        for(Map.Entry<Object,AudioNode> entry:sounds.entrySet()) if(entry.getKey().toString().startsWith("STEP_")) entry.getValue().setVolume(1f);
        blocks.put(top,1); blocks.put(below,3); play.invoke(audio,field(game,"pos"));
        leavesPlayed=false; woodPlayed=false; for(Map.Entry<Object,AudioNode> entry:sounds.entrySet()) { String key=entry.getKey().toString(); if(key.startsWith("STEP_LEAVES") && entry.getValue().getVolume()<1) leavesPlayed=true; if(key.startsWith("STEP_WOOD") && entry.getValue().getVolume()<1) woodPlayed=true; }
        check(woodPlayed && !leavesPlayed,"covered leaf overrode wood surface"); blocks.remove(top); blocks.remove(below);
    }
    @Override public void loseFocus() {}
    public void simpleInitApp() { super.simpleInitApp(); getStateManager().attach(new BaseAppState() {
        long start, pausedAt; int stage, before; protected void initialize(Application a) {} protected void cleanup(Application a) {} protected void onEnable() {} protected void onDisable() {}
        public void update(float dt) { try {
            MonkeyGame game=getStateManager().getState(MonkeyGame.class); if(start==0)start=System.nanoTime(); double elapsed=(System.nanoTime()-start)*1e-9;
            if(stage==0 && elapsed>2) { Map<?,?> sounds=(Map<?,?>)field(field(field(game,"audio"),"sounds"),"sounds"); check(getAudioRenderer()!=null && sounds.size()==14,"audio cues unavailable: "+sounds.size()); getCamera().lookAtDirection(Vector3f.UNIT_X,Vector3f.UNIT_Y); game.onAction("forward",true,0); stage=1; }
            else if(stage==1 && elapsed>3.5) { before=(Integer)field(field(game,"audio"),"stepNumber"); check(before>0,"no steps while moving on the branch"); game.onAction("pause",true,0); pausedAt=System.nanoTime(); stage=2; }
            else if(stage==2 && (System.nanoTime()-pausedAt)*1e-9>.6) { check((Integer)field(field(game,"audio"),"stepNumber")==before,"steps while paused"); game.onAction("forward",false,0); testSurfaces(game); game.onAction("pause",true,0); System.out.println("FOOTSTEP_SMOKE_PASS OpenAL cues, walking, pause and material selection"); getApplication().stop(); stage=3; }
        } catch(Throwable error) { error.printStackTrace(); System.exit(2); } }
    }); }
}
