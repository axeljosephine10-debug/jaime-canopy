import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.material.Material;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import com.jme3.texture.Texture;
import java.lang.reflect.Field;
/** Isolate normal and roughness influence on the experimental PBR leaves. */
public class LeafMaterialTuning extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-leaf-tuning");System.setProperty("jaimecanopy.voxelLeafPbr","true");LeafMaterialTuning a=new LeafMaterialTuning();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
    public void simpleInitApp(){super.simpleInitApp();DisplayScreenshotAppState capture=new DisplayScreenshotAppState("docs/diagnostics/","leaf-tune-original");capture.setIsNumbered(false);getStateManager().attach(capture);getStateManager().attach(new BaseAppState(){long started,stepTime;int stage;Texture rough;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
    public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);if(started==0){Field f=MonkeyGame.class.getDeclaredField("manualPause");f.setAccessible(true);f.setBoolean(g,true);((Node)field(g,"actors")).setCullHint(Spatial.CullHint.Always);started=System.nanoTime();}getCamera().setLocation(new Vector3f(14,19,20));getCamera().lookAt(new Vector3f(0,25,0),Vector3f.UNIT_Y);double t=(System.nanoTime()-started)*1e-9;Material[] m={(Material)field(g,"leaf"),(Material)field(g,"redLeaf")};
    if(stage==0&&t>15&&((EnvironmentProbeControl)field(field(g,"skyState"),"skyProbe")).isReady()){rough=m[0].getTextureParam("RoughnessMap").getTextureValue();capture.takeScreenshot();stepTime=System.nanoTime();stage=1;}
    else if(stage>0&&System.nanoTime()-stepTime>3_000_000_000L){stepTime=System.nanoTime();if(stage==1){for(Material x:m)x.setFloat("NormalScale",0);capture.setFileName("leaf-tune-normal0");capture.takeScreenshot();}
    else if(stage==2){for(Material x:m){x.clearParam("RoughnessMap");x.setFloat("Roughness",.9f);}capture.setFileName("leaf-tune-normal0-roughconstant");capture.takeScreenshot();}
    else if(stage==3){for(Material x:m)x.setFloat("NormalScale",.2f);capture.setFileName("leaf-tune-normal02-roughconstant");capture.takeScreenshot();}
    else if(stage==4){for(Material x:m){x.setTexture("RoughnessMap",rough);x.setFloat("Roughness",1.5f);}capture.setFileName("leaf-tune-normal02-rough15");capture.takeScreenshot();}
    else if(stage==5){System.out.println("LEAF_TUNING_PASS");getApplication().stop();}stage++;}
    if(t>50&&stage==0)throw new AssertionError("probe not ready");}catch(Throwable e){e.printStackTrace();System.exit(2);}}});}
}
