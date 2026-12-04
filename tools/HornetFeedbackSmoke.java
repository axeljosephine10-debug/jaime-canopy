import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.app.state.ScreenshotAppState;
import com.jme3.font.BitmapText;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.util.List;

/** Tests damage feedback through real projectiles and a paused simulation. */
public class HornetFeedbackSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void setInt(Object o,String n,int v)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.setInt(o,v);}
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    public static void main(String[] args){HornetFeedbackSmoke a=new HornetFeedbackSmoke();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
    public void simpleInitApp(){super.simpleInitApp();ScreenshotAppState screen=new ScreenshotAppState("/tmp/","hornet-hit-feedback");screen.setIsNumbered(false);getStateManager().attach(screen);getStateManager().attach(new BaseAppState(){long started,pausedAt,resumedAt;int stage;float timer;Object enemy,indicator;Node node,bar;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);setInt(g,"health",100);((Vector3f)field(g,"pos")).set(7.5f,14.01f,.5f);((Vector3f)field(g,"velocity")).set(0,0,0);getCamera().lookAtDirection(Vector3f.UNIT_X,Vector3f.UNIT_Y);if(started==0)started=System.nanoTime();double elapsed=(System.nanoTime()-started)*1e-9;List<?> enemies=(List<?>)field(g,"enemies");if(enemy==null){enemy=enemies.get(0);node=(Node)field(enemy,"node");indicator=field(enemy,"indicator");bar=(Node)field(indicator,"root");}node.setLocalTranslation(11f,15.66f,.5f);for(int i=1;i<enemies.size();i++)((Node)field(enemies.get(i),"node")).setCullHint(Spatial.CullHint.Always);
            if(stage==0 && elapsed>15 && node.getChild("hornet-visual")!=null){check(bar.getLocalCullHint()==Spatial.CullHint.Always,"indicator initially visible");g.onAction("use",true,0);stage=1;}
            else if(stage==1 && (Integer)field(enemy,"hp")==2){Geometry[] segments=(Geometry[])field(indicator,"segments");check(bar.getLocalCullHint()!=Spatial.CullHint.Always,"indicator hidden after hit");check(segments[0].getLocalCullHint()!=Spatial.CullHint.Always && segments[1].getLocalCullHint()!=Spatial.CullHint.Always && segments[2].getLocalCullHint()==Spatial.CullHint.Always,"wrong health segments");BitmapText cross=(BitmapText)field(field(g,"hud"),"cross");check("X".equals(cross.getText()),"hit marker missing");screen.takeScreenshot();stage=2;}
            else if(stage==2){g.onAction("pause",true,0);timer=(Float)field(indicator,"remaining");pausedAt=System.nanoTime();stage=3;}
            else if(stage==3 && (System.nanoTime()-pausedAt)*1e-9>1){check((Float)field(indicator,"remaining")==timer,"indicator timer advanced during pause");g.onAction("pause",true,0);resumedAt=System.nanoTime();stage=4;}
            else if(stage==4 && (System.nanoTime()-resumedAt)*1e-9>3){check(bar.getLocalCullHint()==Spatial.CullHint.Always,"indicator did not expire");BitmapText cross=(BitmapText)field(field(g,"hud"),"cross");check("+".equals(cross.getText()),"crosshair did not reset");Node otherBar=(Node)field(field(enemies.get(1),"indicator"),"root");check(otherBar.getLocalCullHint()==Spatial.CullHint.Always,"unhit enemy indicator became visible");g.onAction("use",true,0);stage=5; } else if(stage==5 && (Integer)field(enemy,"hp")==1){Geometry[] segments=(Geometry[])field(indicator,"segments");check(segments[0].getLocalCullHint()!=Spatial.CullHint.Always && segments[1].getLocalCullHint()==Spatial.CullHint.Always && segments[2].getLocalCullHint()==Spatial.CullHint.Always,"second hit did not leave one segment");System.out.println("HORNET_FEEDBACK_PASS hit marker, two then one segment, pause, expiry and isolation");stage=6;getApplication().stop();}
            if(elapsed>25 && stage<4)throw new AssertionError("hit test timed out");
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
