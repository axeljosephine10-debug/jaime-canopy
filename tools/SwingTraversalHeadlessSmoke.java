import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import java.lang.reflect.*;
public class SwingTraversalHeadlessSmoke extends Main {
 @Override public void loseFocus() { System.out.println("SWING_TEST_FOCUS_LOST: continuing isolated simulation"); }
 static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
 static void setInt(Object o,String n,int v)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.setInt(o,v);}
 static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
 public static void main(String[] args){SwingTraversalHeadlessSmoke a=new SwingTraversalHeadlessSmoke();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);s.setFrameRate(60);a.setSettings(s);a.setShowSettings(false);a.start(com.jme3.system.JmeContext.Type.Headless);}
 public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int stage,frames;long launch,release;float initialLength,releasedSpeed;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
 public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);setInt(g,"health",100);Vector3f p=(Vector3f)field(g,"pos"),v=(Vector3f)field(g,"velocity");
 if(stage==0 && ++frames>=10){p.set(.5f,14.01f,-7f);v.set(0,0,0);getCamera().setLocation(p.add(0,1.65f,0));getCamera().lookAtDirection(new Vector3f(-.5f,8f,-17f).normalizeLocal(),Vector3f.UNIT_Y);stage=1;frames=0;}
 else if(stage==1 && ++frames>=10){check((Boolean)field(g,"grounded"),"not grounded at launch");g.onAction("jump",true,0);g.onAction("swing",true,0);check(field(g,"anchor")!=null,"no anchor paused="+field(g,"manualPause")+" message="+field(g,"message")+" camera="+getCamera().getLocation()+" direction="+getCamera().getDirection());initialLength=(Float)field(g,"ropeLength");g.onAction("forward",true,0);launch=System.nanoTime();stage=2;}
 else if(stage==2){double elapsed=(System.nanoTime()-launch)*1e-9;check(elapsed<5,"did not reach destination branch: "+p+" paused="+field(g,"manualPause")+" velocity="+v);if(p.z<-16f && p.y>14f && v.z < -3f){check((Float)field(g,"ropeLength")<initialLength-1,"rope did not reel in");releasedSpeed=v.z;g.onAction("swing",false,0);g.onAction("forward",false,0);check(field(g,"anchor")==null,"rope did not detach");check(Math.abs(v.z-releasedSpeed)<.001f,"release changed momentum");System.out.println("SWING_RELEASE pos="+p+" velocity="+v+" initialLength="+initialLength);release=System.nanoTime();stage=3;}}
 else if(stage==3){double elapsed=(System.nanoTime()-release)*1e-9;if(elapsed>.4 && (Boolean)field(g,"grounded")){check(p.z<-16 && p.y>13.9,"did not land on destination branch: "+p);System.out.println("SWING_TRAVERSAL_PASS landed="+p+" releasedSpeed="+releasedSpeed);stage=4;getApplication().stop();}if(elapsed>4)throw new AssertionError("did not land on branch: "+p);}
 }catch(Throwable e){e.printStackTrace();System.exit(2);}}
 });}
}
