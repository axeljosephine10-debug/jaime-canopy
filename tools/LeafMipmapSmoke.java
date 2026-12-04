import com.mygame.Main;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.material.MatParam;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import com.jme3.texture.Texture;
import com.jme3.texture.image.ColorSpace;
/** Inspects leaf maps after the production renderer has displayed the scene. */
public class LeafMipmapSmoke extends Main {
    public static void main(String[] args) {System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-leaf-mip-test");LeafMipmapSmoke a=new LeafMipmapSmoke();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
    public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){long started;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
    public void update(float dt){try{if(started==0)started=System.nanoTime();if(System.nanoTime()-started<10_000_000_000L)return;final Geometry[] found={null};getRootNode().depthFirstTraversal(s->{if(s instanceof Geometry && s.getName().equals("foliage-details") && found[0]==null)found[0]=(Geometry)s;});if(found[0]==null)throw new AssertionError("leaf detail not found");for(String name:new String[]{"BaseColorMap","NormalMap","RoughnessMap"}){MatParam p=found[0].getMaterial().getParam(name);Texture t=(Texture)p.getValue();if(t.getMinFilter()!=Texture.MinFilter.Trilinear)throw new AssertionError(name+" missing trilinear");if(!t.getImage().isMipmapsGenerated()&&!t.getImage().hasMipmaps())throw new AssertionError(name+" has no generated mipmaps");if(!name.equals("BaseColorMap")&&t.getImage().getColorSpace()!=ColorSpace.Linear)throw new AssertionError(name+" not linear");}System.out.println("LEAF_MIPMAP_PASS: three mipmapped trilinear maps, linear data maps");getApplication().stop();}catch(Throwable e){e.printStackTrace();System.exit(2);}}});}
}
