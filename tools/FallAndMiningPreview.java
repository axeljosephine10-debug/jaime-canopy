import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.math.Vector3f;
import com.jme3.post.Filter;
import com.jme3.post.FilterPostProcessor;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Compare identical low-altitude cameras and capture the actual mining selection. */
public class FallAndMiningPreview extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void set(Object o,String n,boolean b)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.setBoolean(o,b);}
    static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    public static void main(String[] args){FallAndMiningPreview app=new FallAndMiningPreview();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);app.setSettings(s);app.setShowSettings(false);app.start();}
    @Override public void loseFocus() {System.out.println("PREVIEW_FOCUS_LOST: continuing isolated test");}
    @Override public void simpleInitApp(){super.simpleInitApp();
        String label=System.getProperty("preview.label","new");
        DisplayScreenshotAppState capture=new DisplayScreenshotAppState("docs/diagnostics/","fall-"+label);getStateManager().attach(capture);
        getStateManager().attach(new BaseAppState(){int stage;long start,last;Filter haze;
            protected void initialize(Application a){} protected void cleanup(Application a){} protected void onEnable(){} protected void onDisable(){}
            public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);if(start==0)start=System.nanoTime();double elapsed=(System.nanoTime()-start)*1e-9;
                if(stage==0 && elapsed>15 && ((EnvironmentProbeControl)field(field(g,"skyState"),"skyProbe")).isReady()){
                    FilterPostProcessor f=(FilterPostProcessor)field(field(g,"graphicsState"),"postProcessor");for(Filter candidate:f.getFilterList())if(candidate.getName().equals("AltitudeHaze"))haze=candidate;check(haze!=null,"haze filter absent");
                    set(g,"manualPause",true);getCamera().setLocation(new Vector3f(7.5f,-4f,.5f));getCamera().lookAtDirection(new Vector3f(1,.48f,0).normalizeLocal(),Vector3f.UNIT_Y);stage=1;last=System.nanoTime();
                }else if(stage==1 && System.nanoTime()-last>1_500_000_000L){capture.takeScreenshot();stage=2;last=System.nanoTime();}
                else if(stage==2 && System.nanoTime()-last>1_500_000_000L){haze.setEnabled(false);stage=3;last=System.nanoTime();}
                else if(stage==3 && System.nanoTime()-last>1_500_000_000L){capture.takeScreenshot();stage=4;last=System.nanoTime();}
                else if(stage==4 && System.nanoTime()-last>1_500_000_000L){if(label.equals("old")){System.out.println("FALL_OLD_CAPTURE_PASS");getApplication().stop();stage=9;return;}
                    haze.setEnabled(true);set(g,"manualPause",false);((Vector3f)field(g,"pos")).set(22.5f,14.01f,6.5f);getCamera().setLocation(new Vector3f(22.5f,15.66f,6.5f));getCamera().lookAtDirection(new Vector3f(0,0,-1),Vector3f.UNIT_Y);
                    g.onAction("five",true,0);g.onAction("use",true,0);Method mine=MonkeyGame.class.getDeclaredMethod("updateMining",float.class);mine.setAccessible(true);mine.invoke(g,.58f);Method selection=MonkeyGame.class.getDeclaredMethod("updateVoxelSelection");selection.setAccessible(true);selection.invoke(g);Object hud=field(g,"hud");Method vine=hud.getClass().getDeclaredMethod("setVineTarget",boolean.class);vine.setAccessible(true);vine.invoke(hud,false);set(g,"manualPause",true);stage=5;last=System.nanoTime();
                }else if(stage==5 && System.nanoTime()-last>1_500_000_000L){capture.takeScreenshot();stage=6;last=System.nanoTime();}
                else if(stage==6 && System.nanoTime()-last>1_500_000_000L){System.out.println("FALL_MINING_CAPTURE_PASS on/off and cracks");getApplication().stop();stage=9;}
                if(elapsed>80 && stage<9)throw new AssertionError("preview timed out");
            }catch(Throwable e){e.printStackTrace();System.exit(2);}}
        });
    }
}
