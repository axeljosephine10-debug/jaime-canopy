import com.mygame.Main;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.asset.TextureKey;
import com.jme3.material.Material;
import com.jme3.scene.Geometry;
import com.jme3.scene.VertexBuffer;
import com.jme3.system.AppSettings;
import com.jme3.texture.Texture;
import com.jme3.texture.image.ColorSpace;

/** Verifies both foliage variants and the tropical 2K PBR maps on a real renderer. */
public class TropicalMaterialSmoke extends Main {
    public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-tropical-material");TropicalMaterialSmoke a=new TropicalMaterialSmoke();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start();}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){long started;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{if(started==0)started=System.nanoTime();if(System.nanoTime()-started<10_000_000_000L)return;int[] tropical={0},original={0};getRootNode().depthFirstTraversal(s->{if(!(s instanceof Geometry)||!s.getName().equals("foliage-details"))return;Geometry g=(Geometry)s;Material m=g.getMaterial();Texture base=m.getTextureParam("BaseColorMap").getTextureValue();String path=base.getKey().getName();if(path.startsWith("Textures/LeafSet005/")){original[0]++;return;}if(!path.startsWith("Textures/Pachira/"))return;tropical[0]++;if(g.getMesh().getBuffer(VertexBuffer.Type.Tangent)==null)throw new AssertionError("missing tangent");for(String name:new String[]{"BaseColorMap","NormalMap","RoughnessMap"}){Texture tex=m.getTextureParam(name).getTextureValue();if(((TextureKey)tex.getKey()).isFlipY()||tex.getMinFilter()!=Texture.MinFilter.Trilinear||(!tex.getImage().isMipmapsGenerated()&&!tex.getImage().hasMipmaps()))throw new AssertionError("incorrect texture "+name);if(!name.equals("BaseColorMap")&&tex.getImage().getColorSpace()!=ColorSpace.Linear)throw new AssertionError("nonlinear data map");}});if(tropical[0]==0||original[0]==0)throw new AssertionError("missing foliage variant");System.out.println("TROPICAL_MATERIAL_PASS tropical="+tropical[0]+" original="+original[0]+" mipmaps, tangents, glTF orientation and linear maps");getApplication().stop();}catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
