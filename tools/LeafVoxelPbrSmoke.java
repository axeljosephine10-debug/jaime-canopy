import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.material.Material;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.VertexBuffer;
import com.jme3.system.AppSettings;
import com.jme3.texture.Texture;
import com.jme3.texture.image.ColorSpace;
import java.lang.reflect.Field;
/** Verify the two voxel-leaf materials and tangents on the actual generated chunks. */
public class LeafVoxelPbrSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-leaf-pbr-smoke");LeafVoxelPbrSmoke a=new LeafVoxelPbrSmoke();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
    public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int frames;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
    public void update(float dt){try{if(++frames<30)return;MonkeyGame g=getStateManager().getState(MonkeyGame.class);for(String fieldName:new String[]{"leaf","redLeaf"}){Material m=(Material)field(g,fieldName);for(String n:new String[]{"BaseColorMap","NormalMap","RoughnessMap"}){Texture t=m.getTextureParam(n).getTextureValue();if(!n.equals("BaseColorMap")&&t.getImage().getColorSpace()!=ColorSpace.Linear)throw new AssertionError(n+" not linear");}if(!m.getParam("NormalType").getValue().equals(1f))throw new AssertionError("wrong normal orientation");}
    int[] count={0,0};((Node)field(g,"world")).depthFirstTraversal(s->{if(s instanceof Geometry&&(s.getName().equals("jaimecanopy-2")||s.getName().equals("jaimecanopy-3"))){count[0]++;if(((Geometry)s).getMesh().getBuffer(VertexBuffer.Type.Tangent)!=null)count[1]++;}});if(count[0]==0||count[0]!=count[1])throw new AssertionError("leaf chunks missing tangents "+count[0]+"/"+count[1]);System.out.println("LEAF_VOXEL_PBR_PASS leaf geometries with tangents="+count[1]);getApplication().stop();}catch(Throwable e){e.printStackTrace();System.exit(2);}}});}
}
