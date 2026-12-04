import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import com.simsilica.lemur.Label;
import java.lang.reflect.Field;
public class HudSmoke extends Main {
 static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
 public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-hud-smoke");HudSmoke a=new HudSmoke();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
 public void simpleInitApp(){super.simpleInitApp();DisplayScreenshotAppState screen=new DisplayScreenshotAppState("docs/diagnostics/","hud-guide-960-2026-12-03");screen.setIsNumbered(false);getStateManager().attach(screen);getStateManager().attach(new BaseAppState(){int stage;long start;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
 public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);Object hud=field(g,"hud");Spatial help=(Spatial)field(hud,"help");if(start==0)start=System.nanoTime();double elapsed=(System.nanoTime()-start)*1e-9;
 if(stage==0 && elapsed>2){if(help.getCullHint()!=Spatial.CullHint.Always)throw new AssertionError("guide initially visible");g.onAction("three",true,0);g.onAction("help",true,0);stage=1;}
 if(stage==1 && elapsed>3){if(help.getCullHint()==Spatial.CullHint.Always)throw new AssertionError("guide did not open");Label[] slots=(Label[])field(hud,"slots");if(!slots[2].getText().contains("LEAVES"))throw new AssertionError("inventory labels missing");if(((Integer)field(g,"selected"))!=3)throw new AssertionError("selection did not change");stage=2;}
 if(stage==2 && elapsed>15){screen.takeScreenshot();stage=3;}
 if(stage==3 && elapsed>17){g.onAction("help",true,0);if(help.getCullHint()!=Spatial.CullHint.Always)throw new AssertionError("guide did not close");System.out.println("HUD_SMOKE_PASS: Lemur 960x540, select slot, open and close help");stage=4;getApplication().stop();}
 }catch(Throwable e){e.printStackTrace();System.exit(2);}}
 });}
}
