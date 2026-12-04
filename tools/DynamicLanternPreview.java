import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.util.List;

/** Captures the actual banana hit and subsequent motion with an isolated world. */
public class DynamicLanternPreview extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){DynamicLanternPreview a=new DynamicLanternPreview();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
    @Override public void loseFocus() {}
    @Override public void simpleInitApp(){super.simpleInitApp();DisplayScreenshotAppState capture=new DisplayScreenshotAppState("docs/diagnostics/","lantern-dynamic");getStateManager().attach(capture);getStateManager().attach(new BaseAppState(){long started,last;int stage;Vector3f original;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{if(started==0)started=System.nanoTime();double elapsed=(System.nanoTime()-started)*1e-9;MonkeyGame g=getStateManager().getState(MonkeyGame.class);Object lighting=field(g,"lanternLighting");List<?> lights=(List<?>)field(lighting,"lights");
            if(stage==1 || stage==2) {
                Node lamp=(Node)((Node)field(lighting,"lanterns")).getChild(8);
                Vector3f p=(Vector3f)field(g,"pos");p.set(-68.25f,24.01f,2.7f);((Vector3f)field(g,"velocity")).set(0,0,0);
                getCamera().setLocation(p.add(0,1.65f,0));getCamera().lookAt(lamp.getLocalTranslation().add(0,.35f,0),Vector3f.UNIT_Y);
            }
            if(stage==0 && elapsed>15 && lights.size()>=9 && ((EnvironmentProbeControl)field(field(g,"skyState"),"skyProbe")).isReady() && field(g,"bananaPlantPrototype")!=null){Node lamp=(Node)((Node)field(lighting,"lanterns")).getChild(8);Vector3f p=(Vector3f)field(g,"pos");p.set(-68.25f,24.01f,2.7f);((Vector3f)field(g,"velocity")).set(0,0,0);getCamera().setLocation(p.add(0,1.65f,0));getCamera().lookAt(lamp.getLocalTranslation().add(0,.35f,0),Vector3f.UNIT_Y);original=lamp.getLocalTranslation().clone();last=System.nanoTime();stage=1;}
            else if(stage==1 && System.nanoTime()-last>1_000_000_000L){capture.takeScreenshot();last=System.nanoTime();stage=2;}
            else if(stage==2 && System.nanoTime()-last>1_000_000_000L){System.out.println("DYNAMIC_AIM camera="+getCamera().getLocation()+" direction="+getCamera().getDirection()+" lamp="+((Node)field(lighting,"lanterns")).getChild(8).getLocalTranslation());g.onAction("use",true,0);g.onAction("use",false,0);last=System.nanoTime();stage=3;}
            else if(stage==3 && ((boolean[])field(lighting,"detached"))[8]){last=System.nanoTime();stage=4;}
            else if(stage==4 && System.nanoTime()-last>200_000_000L){capture.takeScreenshot();last=System.nanoTime();stage=5;}
            else if(stage==5 && System.nanoTime()-last>600_000_000L){Node lamp=(Node)((Node)field(lighting,"lanterns")).getChild(8);System.out.println("DYNAMIC_PREVIEW displacement="+lamp.getLocalTranslation().distance(original)+" position="+lamp.getLocalTranslation());capture.takeScreenshot();last=System.nanoTime();stage=6;}
            else if(stage==6 && System.nanoTime()-last>2_000_000_000L){System.out.println("DYNAMIC_LANTERN_PREVIEW_PASS");getApplication().stop();stage=7;}
            if(elapsed>80 && stage<7)throw new AssertionError("preview timed out at stage "+stage);
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
