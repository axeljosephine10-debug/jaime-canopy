import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.VertexBuffer;
import java.nio.FloatBuffer;
import com.jme3.system.AppSettings;
import java.lang.reflect.*;
public class VineSmoke extends Main {
 static Field f(String name)throws Exception{Field x=MonkeyGame.class.getDeclaredField(name);x.setAccessible(true);return x;}
 static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
 public static void main(String[] args){VineSmoke a=new VineSmoke();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
 public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){protected void initialize(Application a){} protected void cleanup(Application a){} protected void onEnable(){} protected void onDisable(){}
 public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);Method draw=MonkeyGame.class.getDeclaredMethod("drawRope");draw.setAccessible(true);Vector3f anchor=new Vector3f(9,20,2);f("anchor").set(g,anchor);draw.invoke(g);Geometry first=(Geometry)f("rope").get(g);FloatBuffer positions=first.getMesh().getFloatBuffer(VertexBuffer.Type.Position);Vector3f p=getCamera().getLocation().add(.2f,.1f,0);getCamera().setLocation(p);draw.invoke(g);check(first==f("rope").get(g),"vine geometry was recreated");check(positions==first.getMesh().getFloatBuffer(VertexBuffer.Type.Position),"vine buffer was recreated");Vector3f begin=new Vector3f();for(int j=0;j<8;j++){int i=j*3;begin.addLocal(positions.get(i),positions.get(i+1),positions.get(i+2));}begin.divideLocal(8);Vector3f expected=p.add(getCamera().getDirection().mult(.35f)).subtractLocal(getCamera().getLeft().mult(.2f)).subtractLocal(getCamera().getUp().mult(.42f));check(begin.distance(expected)<.001f,"vine start incorrect");Vector3f end=new Vector3f();for(int j=0;j<8;j++){int i=(20*9+j)*3;end.addLocal(positions.get(i),positions.get(i+1),positions.get(i+2));}end.divideLocal(8);check(end.distance(anchor)<.001f,"vine anchor incorrect");g.onAction("swing",false,0);check(f("rope").get(g)==null&&first.getParent()==null,"release did not remove vine");Method model=MonkeyGame.class.getDeclaredMethod("bananaModel");model.setAccessible(true);Node a=(Node)model.invoke(g),b=(Node)model.invoke(g);check(((Geometry)a.getChild("peel")).getMesh()==((Geometry)b.getChild("peel")).getMesh(),"banana mesh not shared");System.out.println("VINE_SMOKE_PASS: geometry reused, endpoints updated, release removes vine, bananas share mesh");getApplication().stop();}catch(Throwable t){t.printStackTrace();System.exit(2);}}
 });}
}
