import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.system.AppSettings;
import java.lang.reflect.*;
import java.util.List;

/** Observes natural enemy updates and injected clicks with scripted setup and tracking. */
public class DesktopCombatInputProbe extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    public static void main(String[] args){System.setProperty("jaimecanopy.skipMenu","true");DesktopCombatInputProbe a=new DesktopCombatInputProbe();AppSettings s=new AppSettings(true);s.setTitle("Jaime's Canopy Combat Input 8625");s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);s.setFrameRate(60);a.setSettings(s);a.setShowSettings(false);a.start();}
    @Override public void loseFocus(){System.out.println("COMBAT_INPUT_FOCUS_LOST");}
    @Override public void simpleInitApp(){super.simpleInitApp();DisplayScreenshotAppState capture=new DisplayScreenshotAppState("docs/diagnostics/","combat-input");getStateManager().attach(capture);getStateManager().attach(new BaseAppState(){int stage,lastHp=3,initialHealth;long start,stageTime;Object enemy,territory;Node node;Vector3f home,startedAt;Method mode;boolean captured;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        @SuppressWarnings("unchecked") public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);Vector3f p=(Vector3f)field(g,"pos"),v=(Vector3f)field(g,"velocity");List<Object> enemies=(List<Object>)field(g,"enemies");long now=System.nanoTime();if(start==0)start=now;
            if(stage==0 && now-start>15_000_000_000L && ((EnvironmentProbeControl)field(field(g,"skyState"),"skyProbe")).isReady() && field(g,"hornetPrototype")!=null && field(g,"bananaShotPrototype")!=null){enemy=enemies.get(0);node=(Node)field(enemy,"node");home=(Vector3f)field(enemy,"home");home.set(12,15.66f,.5f);node.setLocalTranslation(home);territory=field(enemy,"territory");mode=territory.getClass().getDeclaredMethod("mode");mode.setAccessible(true);p.set(7.5f,14.01f,.5f);v.set(0,0,0);getCamera().setLocation(p.add(0,1.65f,0));getCamera().lookAtDirection(Vector3f.UNIT_X,Vector3f.UNIT_Y);startedAt=node.getLocalTranslation().clone();initialHealth=(Integer)field(g,"health");stage=1;stageTime=now;System.out.println("COMBAT_INPUT_STAGED");}
            else if(stage==1 && mode.invoke(territory).toString().equals("CHASE")){stage=2;stageTime=now;System.out.println("COMBAT_CHASE_STARTED");}
            else if(stage==2){if(node.getLocalTranslation().distance(startedAt)>1.6f && (Integer)field(g,"health")<initialHealth && node.getLocalTranslation().distance(p.add(0,1,0))<1.8f){stage=3;stageTime=now;System.out.println("COMBAT_CHASE_MOVED");System.out.println("COMBAT_STING_PASS health="+field(g,"health"));}}
            else if(stage==3){p.set(35,14.01f,.5f);v.set(0,0,0);if(mode.invoke(territory).toString().equals("RETURN")){stage=4;stageTime=now;System.out.println("COMBAT_RETURN_STARTED");}}
            else if(stage==4){p.set(35,14.01f,.5f);v.set(0,0,0);if(mode.invoke(territory).toString().equals("PATROL")){check(node.getLocalTranslation().distance(home)<1.1f,"return ended far from nest");p.set(7.5f,14.01f,.5f);v.set(0,0,0);stage=5;stageTime=now;System.out.println("COMBAT_RETURN_PASS");}}
            else if(stage==5){if(mode.invoke(territory).toString().equals("CHASE")){stage=6;stageTime=now;System.out.println("COMBAT_INPUT_READY");}}
            else if(stage==6){if(enemies.contains(enemy)){Vector3f dir=node.getLocalTranslation().subtract(getCamera().getLocation());if(dir.lengthSquared()>.01f)getCamera().lookAtDirection(dir.normalizeLocal(),Vector3f.UNIT_Y);int hp=(Integer)field(enemy,"hp");if(hp!=lastHp){lastHp=hp;System.out.println("COMBAT_HIT hp="+hp);if(hp==2&&!captured){capture.takeScreenshot();captured=true;}}}else{check((Integer)field(g,"bananas")==2,"incorrect ammunition after three hits");System.out.println("COMBAT_DEFEAT_PASS");System.out.println("COMBAT_INPUT_PASS");stage=7;getApplication().stop();}}
            if(now-start>100_000_000_000L && stage<7)throw new AssertionError("timeout stage="+stage+" mode="+(mode==null?"unset":mode.invoke(territory))+" enemy="+(node==null?"unset":node.getLocalTranslation()));
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
