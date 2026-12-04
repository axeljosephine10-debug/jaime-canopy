import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.app.state.ScreenshotAppState;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.VertexBuffer;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.util.List;

/** Checks the textured pickup mesh and captures a staged close view. */
public class BananaVisualSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){BananaVisualSmoke a=new BananaVisualSmoke();AppSettings s=new AppSettings(true);s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
    public void simpleInitApp(){super.simpleInitApp();ScreenshotAppState screen=new ScreenshotAppState("/tmp/","banana-texture");screen.setIsNumbered(false);getStateManager().attach(screen);getStateManager().attach(new BaseAppState(){long started;boolean taken;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);if(started==0){started=System.nanoTime();Field pause=MonkeyGame.class.getDeclaredField("manualPause");pause.setAccessible(true);pause.setBoolean(g,true);Object pickup=((List<?>)field(g,"pickups")).get(0);Node node=(Node)field(pickup,"node");}Object pickup=((List<?>)field(g,"pickups")).get(0); Node root=(Node)field(pickup,"node"); Vector3f fruitPos=root.getLocalTranslation().add(((Node)field(pickup,"patch")).getLocalTranslation()); getCamera().setLocation(fruitPos.add(0, .9f, 2.4f));getCamera().lookAt(fruitPos.add(0,-.35f,0),Vector3f.UNIT_Y);double elapsed=(System.nanoTime()-started)*1e-9;if(elapsed>15&&!taken){if(((Node)field(pickup,"patch")).getChild("banana plant")==null || ((Node)field(pickup,"fruit")).getChild("fruit_bunch_lod2")==null)throw new AssertionError("plant or separate bunch missing");Node first=(Node)((Node)field(pickup,"fruit")).getChild("ripe bananas");Object other=((List<?>)field(g,"pickups")).get(1);Node second=(Node)((Node)field(other,"fruit")).getChild("ripe bananas");java.util.List<Geometry> one=new java.util.ArrayList<>(),two=new java.util.ArrayList<>();jme3tools.optimize.GeometryBatchFactory.gatherGeoms(first,one);jme3tools.optimize.GeometryBatchFactory.gatherGeoms(second,two);if(one.size()!=2 || two.size()!=2 || one.get(0).getMesh()!=two.get(0).getMesh())throw new AssertionError("fruit meshes not batched and shared: "+one.size());screen.takeScreenshot();taken=true;}if(elapsed>17){System.out.println("BANANA_VISUAL_PASS plant, separate bunch and shared fruit batches");getApplication().stop();}}catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
