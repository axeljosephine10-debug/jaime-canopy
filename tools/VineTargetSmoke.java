import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.app.state.ScreenshotAppState;
import com.jme3.font.BitmapText;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import java.lang.reflect.*;

/** Exercises live target feedback, attach/release, hit precedence and pause. */
public class VineTargetSmoke extends Main {
 static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
 static void call(Object o,String n,Class<?>[] types,Object...args)throws Exception{Method m=o.getClass().getDeclaredMethod(n,types);m.setAccessible(true);m.invoke(o,args);}
 static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
 public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-vine-target");VineTargetSmoke a=new VineTargetSmoke();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
 public void simpleInitApp(){super.simpleInitApp();ScreenshotAppState screen=new ScreenshotAppState("/tmp/","vine-target");screen.setIsNumbered(false);getStateManager().attach(screen);getStateManager().attach(new BaseAppState(){long started,changed;int stage;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
 public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);Object hud=field(g,"hud");BitmapText cross=(BitmapText)field(hud,"cross");if(started==0){started=System.nanoTime();changed=started;((Node)field(g,"actors")).setCullHint(Spatial.CullHint.Always);}((Vector3f)field(g,"pos")).set(7.5f,14.01f,.5f);((Vector3f)field(g,"velocity")).set(0,0,0);double elapsed=(System.nanoTime()-started)*1e-9;double since=(System.nanoTime()-changed)*1e-9;
 if(stage==0){getCamera().lookAtDirection(new Vector3f(1,-1.2f,0).normalizeLocal(),Vector3f.UNIT_Y);if(elapsed>15){check((Boolean)field(hud,"vineTarget"),"target not detected");check(cross.getColor().g>cross.getColor().r,"target crosshair not green");screen.takeScreenshot();stage=10;changed=System.nanoTime();}}
 else if(stage==10&&since>.3){g.onAction("swing",true,0);check(field(g,"anchor")!=null,"valid target did not attach");check(!(Boolean)field(hud,"vineTarget"),"target remained while attached");stage=1;changed=System.nanoTime();}
 else if(stage==1&&since>.3){g.onAction("swing",false,0);stage=2;changed=System.nanoTime();}
 else if(stage==2&&since>.3){check((Boolean)field(hud,"vineTarget"),"target not restored after release");call(hud,"showHit",new Class<?>[0]);check("X".equals(cross.getText()),"hit marker lost priority");stage=3;changed=System.nanoTime();}
 else if(stage==3&&since>.4){check("+".equals(cross.getText()) && cross.getColor().g>cross.getColor().r,"target not restored after hit");g.onAction("pause",true,0);check(!(Boolean)field(hud,"vineTarget"),"hint visible when paused");g.onAction("pause",true,0);getCamera().lookAtDirection(Vector3f.UNIT_Y,Vector3f.UNIT_Z);stage=4;changed=System.nanoTime();}
 else if(stage==4&&since>.4){Method hit=MonkeyGame.class.getDeclaredMethod("hit",float.class);hit.setAccessible(true);if(hit.invoke(g,38f)!=null){getCamera().lookAtDirection(new Vector3f(0,1,-1).normalizeLocal(),Vector3f.UNIT_Y);changed=System.nanoTime();stage=5;}else stage=6;}
 else if(stage==5&&since>.4)stage=6;
 else if(stage==6){Method hit=MonkeyGame.class.getDeclaredMethod("hit",float.class);hit.setAccessible(true);check(hit.invoke(g,38f)==null,"sky fixture is not clear");check(!(Boolean)field(hud,"vineTarget"),"invalid target shown");System.out.println("VINE_TARGET_PASS target, attach/release, hit marker, pause and clear sky");getApplication().stop();stage=7;}
 }catch(Throwable e){e.printStackTrace();System.exit(2);}}
 });}
}
