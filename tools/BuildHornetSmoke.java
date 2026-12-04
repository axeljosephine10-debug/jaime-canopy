import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.system.AppSettings;
import java.lang.reflect.*;
import java.util.*;

/** Verifies that placing on a hornet is rejected by both preview and game action. */
public class BuildHornetSmoke extends Main {
    static Object field(Object o,String n)throws Exception { Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o); }
    static void setInt(Object o,String n,int v)throws Exception { Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.setInt(o,v); }
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-build-hornet");BuildHornetSmoke a=new BuildHornetSmoke();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
    public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int frames;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        @SuppressWarnings("unchecked") public void update(float dt){if(++frames<30)return;try{
            MonkeyGame game=getStateManager().getState(MonkeyGame.class);((Vector3f)field(game,"pos")).set(7.5f,14.01f,.5f);((Vector3f)field(game,"velocity")).set(0,0,0);getCamera().setLocation(new Vector3f(7.5f,15.66f,.5f));getCamera().lookAtDirection(new Vector3f(1,-2,0).normalizeLocal(),Vector3f.UNIT_Y);game.onAction("two",true,0);setInt(game,"logs",1);
            Method placement=MonkeyGame.class.getDeclaredMethod("placement",float.class);placement.setAccessible(true);Object cell=placement.invoke(game,6f);check(cell!=null,"placement missing");Class<?> cellClass=cell.getClass();int x=(Integer)field(cell,"x"),y=(Integer)field(cell,"y"),z=(Integer)field(cell,"z");Map<Object,Integer> blocks=(Map<Object,Integer>)field(game,"blocks");check(!blocks.containsKey(cell),"placement occupied");
            Method canPlace=MonkeyGame.class.getDeclaredMethod("canPlace",cellClass,int.class);canPlace.setAccessible(true);check((Boolean)canPlace.invoke(game,cell,1),"fixture initially invalid");Object enemy=((List<?>)field(game,"enemies")).get(0);Node node=(Node)field(enemy,"node");Vector3f saved=node.getLocalTranslation().clone();node.setLocalTranslation((x+.5f)*.5f,(y+.5f)*.5f,(z+.5f)*.5f);
            Method preview=MonkeyGame.class.getDeclaredMethod("updateVoxelSelection");preview.setAccessible(true);preview.invoke(game);Geometry marker=(Geometry)field(field(game,"voxelSelection"),"placement");ColorRGBA red=(ColorRGBA)marker.getMaterial().getParam("Color").getValue();check(red.r>.9f && red.g<.4f,"preview not red");game.onAction("place",true,0);check(!blocks.containsKey(cell) && (Integer)field(game,"logs")==1,"placement in hornet consumed block");
            node.setLocalTranslation(saved);preview.invoke(game);ColorRGBA green=(ColorRGBA)marker.getMaterial().getParam("Color").getValue();check(green.g>.9f && green.r<.5f,"preview did not become valid");game.onAction("place",true,0);check(blocks.containsKey(cell) && (Integer)field(game,"logs")==0,"valid placement failed");System.out.println("BUILD_HORNET_PASS preview, inventory and placement with occupied and free volume");getApplication().stop();
        }catch(Throwable error){error.printStackTrace();System.exit(2);}}
    });}
}
