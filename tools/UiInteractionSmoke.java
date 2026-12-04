import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.bounding.BoundingBox;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import com.simsilica.lemur.Button;
import java.lang.reflect.Field;

/** Checks menu layout and programmatic button actions at a requested resolution. */
public class UiInteractionSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void set(Object o,String n,Object v)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.set(o,v);}
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static Button find(Node root,String name){final Button[] found={null};root.depthFirstTraversal(s->{if(s instanceof Button && name.equals(s.getName()))found[0]=(Button)s;});return found[0];}
    public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-ui-interaction");UiInteractionSmoke app=new UiInteractionSmoke();AppSettings s=new AppSettings(true);s.setResolution(Integer.getInteger("ui.width",960),Integer.getInteger("ui.height",540));s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);app.setSettings(s);app.setShowSettings(false);app.start();}
    @Override public void simpleInitApp(){super.simpleInitApp();
        DisplayScreenshotAppState capture=new DisplayScreenshotAppState("docs/previews/","pause-spacing-"+getCamera().getWidth()+"-2026-12-03");capture.setIsNumbered(false);getStateManager().attach(capture);
        getStateManager().attach(new BaseAppState(){long started,captured;int stage;protected void initialize(Application a){} protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
            public void update(float dt){try{
                MonkeyGame game=getStateManager().getState(MonkeyGame.class);Object hud=field(game,"hud");Node root=(Node)field(hud,"root");
                if(started==0){game.onAction("pause",true,0);started=System.nanoTime();}
                double seconds=(System.nanoTime()-started)*1e-9;
                if(stage==0 && seconds>15 && ((EnvironmentProbeControl)field(field(game,"skyState"),"skyProbe")).isReady() && field(game,"bananaPlantPrototype")!=null){
                    root.updateGeometricState();Node panel=(Node)root.getChild("pause-menu");check(panel!=null,"pause panel missing");
                    BoundingBox box=(BoundingBox)panel.getWorldBound();
                    check(box.getCenter().x-box.getXExtent()>=0 && box.getCenter().x+box.getXExtent()<=getCamera().getWidth(),"pause panel offscreen horizontally");
                    check(box.getCenter().y-box.getYExtent()>=0 && box.getCenter().y+box.getYExtent()<=getCamera().getHeight(),"pause panel offscreen vertically");
                    Button help=find(panel,"pause-help"),resume=find(panel,"pause-pause");check(help!=null&&resume!=null,"pause buttons missing");
                    capture.takeScreenshot();captured=System.nanoTime();stage=1;
                } else if(stage==1 && System.nanoTime()-captured>2_000_000_000L){
                    Node panel=(Node)root.getChild("pause-menu");int bananas=(Integer)field(game,"bananas");find(panel,"pause-help").click();
                    check((Boolean)field(hud,"helpVisible"),"help button did not open guide");game.onAction("help",true,0);
                    panel=(Node)root.getChild("pause-menu");check(panel!=null,"pause not restored after guide");find(panel,"pause-pause").click();
                    check(!(Boolean)field(game,"manualPause"),"resume button did not resume");check((Integer)field(game,"bananas")==bananas,"menu action consumed bananas");
                    set(game,"health",0);stage=2;
                } else if(stage==2 && (Boolean)field(game,"ended")){
                    Node result=(Node)root.getChild("round-result");check(result!=null,"result missing");Button restart=find(result,"result-resultRestart");check(restart!=null,"restart missing");restart.click();
                    check(!(Boolean)field(game,"ended"),"restart button did not restart");check((Integer)field(game,"bananas")==5,"incorrect restart inventory");
                    System.out.println("UI_INTERACTION_PASS "+getCamera().getWidth()+"x"+getCamera().getHeight()+" pause bounds, help, resume, result restart");stage=3;getApplication().stop();
                }
                if(seconds>60 && stage==0)throw new AssertionError("scene did not load");
            }catch(Throwable e){e.printStackTrace();System.exit(2);}}
        });
    }
}
