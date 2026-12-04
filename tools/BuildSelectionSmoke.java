import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.app.state.ScreenshotAppState;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;

/** Exercises real selection, inventory validity, shape changes and HUD visibility. */
public class BuildSelectionSmoke extends Main {
    static Object field(Object o,String n)throws Exception { Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o); }
    static void setInt(Object o,String n,int v)throws Exception { Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.setInt(o,v); }
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    public static void main(String[] args){BuildSelectionSmoke a=new BuildSelectionSmoke();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
    public void simpleInitApp(){super.simpleInitApp();ScreenshotAppState screen=new ScreenshotAppState("/tmp/","build-selection");screen.setIsNumbered(false);getStateManager().attach(screen);getStateManager().attach(new BaseAppState(){int stage,frames;long started;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);setInt(g,"health",100);((Vector3f)field(g,"pos")).set(7.5f,14.01f,.5f);((Vector3f)field(g,"velocity")).set(0,0,0);getCamera().lookAtDirection(new Vector3f(1,-2,0).normalizeLocal(),Vector3f.UNIT_Y);if(started==0)started=System.nanoTime();double elapsed=(System.nanoTime()-started)*1e-9;Object selection=field(g,"voxelSelection");Geometry target=(Geometry)field(selection,"target"),place=(Geometry)field(selection,"placement");
            if(stage==0 && ++frames>20){g.onAction("two",true,0);stage=1;}
            else if(stage==1){check(target.getLocalCullHint()!=Spatial.CullHint.Always,"target hidden");check(place.getLocalCullHint()!=Spatial.CullHint.Always,"placement hidden");ColorRGBA c=(ColorRGBA)place.getMaterial().getParam("Color").getValue();check(c.r>.9f && c.g<.4f,"empty inventory not red");setInt(g,"logs",1);stage=2;}
            else if(stage==2){ColorRGBA c=(ColorRGBA)place.getMaterial().getParam("Color").getValue();check(c.g>.9f && c.r<.5f,"available placement not green");g.onAction("shape",true,0);stage=3;}
            else if(stage==3){check(place.getMesh()==((Object[])field(selection,"outlines"))[1],"slab outline wrong");g.onAction("shape",true,0);stage=4;}
            else if(stage==4){check(place.getMesh()==((Object[])field(selection,"outlines"))[2],"ramp outline wrong");g.onAction("rotateShape",true,0);stage=5;}
            else if(stage==5){Object[] outlines=(Object[])field(selection,"outlines");check(place.getMesh()==outlines[3],"rotated ramp outline wrong");if(elapsed>15){screen.takeScreenshot();stage=6;}}
            else if(stage==6 && elapsed>17){g.onAction("one",true,0);stage=7;}
            else if(stage==7){check(target.getLocalCullHint()==Spatial.CullHint.Always && place.getLocalCullHint()==Spatial.CullHint.Always,"selection remains on banana slot");System.out.println("BUILD_SELECTION_PASS target, red/green validity, ramp rotation and hide");stage=8;getApplication().stop();}
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
