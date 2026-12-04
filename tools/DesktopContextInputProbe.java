import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import java.lang.reflect.*;
import java.util.Map;

/** Observes the normal game while an isolated Xwayland client injects keyboard and mouse events. */
public class DesktopContextInputProbe extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void set(Object o,String n,Object v)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.set(o,v);}
    static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    public static void main(String[] args){System.setProperty("jaimecanopy.skipMenu","true");DesktopContextInputProbe a=new DesktopContextInputProbe();AppSettings s=new AppSettings(true);s.setTitle("Jaime's Canopy Context Input 8624");s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);s.setFrameRate(60);a.setSettings(s);a.setShowSettings(false);a.start();}
    @Override public void loseFocus(){System.out.println("CONTEXT_FOCUS_LOST");}
    @Override public void simpleInitApp(){super.simpleInitApp();DisplayScreenshotAppState capture=new DisplayScreenshotAppState("docs/diagnostics/","context-input");getStateManager().attach(capture);getStateManager().attach(new BaseAppState(){int stage,frames,lastSelected=-1;long start,stageTime;Object target;float maxY,startX;boolean shot;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        @SuppressWarnings("unchecked") public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);Vector3f p=(Vector3f)field(g,"pos"),v=(Vector3f)field(g,"velocity");Map<Object,Integer> blocks=(Map<Object,Integer>)field(g,"blocks");long now=System.nanoTime();if(start==0)start=now;
            if(stage==0 && now-start>15_000_000_000L && ((EnvironmentProbeControl)field(field(g,"skyState"),"skyProbe")).isReady() && field(g,"bananaPlantPrototype")!=null){p.set(22.5f,14.01f,6.5f);v.set(0,0,0);getCamera().setLocation(p.add(0,1.65f,0));getCamera().lookAtDirection(new Vector3f(0,0,-1),Vector3f.UNIT_Y);Method hit=MonkeyGame.class.getDeclaredMethod("hit",float.class);hit.setAccessible(true);target=hit.invoke(g,6f);check(target!=null&&Integer.valueOf(2).equals(blocks.get(target)),"fixture missing");check((Integer)field(g,"bananas")==5,"inventory unexpected");stage=1;System.out.println("CONTEXT_READY");}
            else if(stage==1 && (Integer)field(g,"bananas")==4){stage=2;System.out.println("CONTEXT_SHOT_PASS");}
            else if(stage==2 && field(g,"anchor")!=null){stage=3;System.out.println("CONTEXT_VINE_ATTACHED");}
            else if(stage==3 && field(g,"anchor")==null){p.set(22.5f,14.01f,6.5f);v.set(0,0,0);getCamera().setLocation(p.add(0,1.65f,0));getCamera().lookAtDirection(new Vector3f(0,0,-1),Vector3f.UNIT_Y);stage=4;System.out.println("CONTEXT_VINE_RELEASED");}
            else if(stage==4){int slot=(Integer)field(g,"selected");if(slot!=lastSelected){System.out.println("CONTEXT_SELECTED "+slot);lastSelected=slot;}if(slot==5){stage=5;System.out.println("CONTEXT_SLOT_PASS");}}
            else if(stage==5 && (Boolean)field(g,"miningHeld")){stage=6;stageTime=now;System.out.println("CONTEXT_SHORT_HELD");}
            else if(stage==6 && !(Boolean)field(g,"miningHeld")){check(blocks.containsKey(target),"short hold broke block");check((Integer)field(g,"paleLogs")==0,"short hold collected");stage=7;System.out.println("CONTEXT_SHORT_PASS");}
            else if(stage==7 && (Boolean)field(g,"miningHeld")){stage=8;stageTime=now;shot=false;System.out.println("CONTEXT_LONG_HELD");}
            else if(stage==8){if(!shot && now-stageTime>350_000_000L && blocks.containsKey(target)){Node select=(Node)field(field(g,"voxelSelection"),"root");check(select.getChild("cracks-voxel").getLocalCullHint()!=Spatial.CullHint.Always,"cracks missing");capture.takeScreenshot();shot=true;System.out.println("CONTEXT_CRACKS_VISIBLE");}if(!blocks.containsKey(target)){check((Integer)field(g,"paleLogs")==1,"wrong collected inventory");stage=9;System.out.println("CONTEXT_MINE_PASS");}}
            else if(stage==9 && Integer.valueOf(2).equals(blocks.get(target))){check((Integer)field(g,"paleLogs")==0,"placement did not consume block");check(field(g,"anchor")==null,"block click attached vine");stage=10;stageTime=now;System.out.println("CONTEXT_PLACE_PASS");}
            else if(stage==10 && now-stageTime>800_000_000L){p.set(7.5f,14.01f,.5f);v.set(0,0,0);getCamera().setLocation(p.add(0,1.65f,0));getCamera().lookAtDirection(Vector3f.UNIT_X,Vector3f.UNIT_Y);startX=p.x;maxY=p.y;stage=11;stageTime=now;System.out.println("CONTEXT_WALK_READY");}
            else if(stage==11){maxY=Math.max(maxY,p.y);if(p.x>startX+1f && maxY>14.7f){System.out.printf("CONTEXT_MOVEMENT_PASS x=%.2f maxY=%.2f%n",p.x,maxY);System.out.println("CONTEXT_INPUT_PASS");stage=12;getApplication().stop();}}
            if(now-start>90_000_000_000L && stage<12)throw new AssertionError("timeout at stage "+stage+" pos="+p+" selected="+field(g,"selected"));
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
