import com.jme3.app.Application;
import com.jme3.app.state.AppStateManager;
import com.jme3.app.state.ScreenshotAppState;
import com.jme3.material.Material;
import com.jme3.renderer.Camera;
import com.jme3.renderer.RenderManager;
import com.jme3.renderer.Renderer;
import com.jme3.renderer.ViewPort;
import com.jme3.texture.FrameBuffer;
import com.jme3.texture.Image;
import com.jme3.texture.Texture2D;
import com.jme3.ui.Picture;
import java.lang.reflect.Field;

/**
 * Diagnostic screenshot matching jME SDL's final sRGB blit, before compositor color management.
 * Falls back to the engine screenshot when SDL's blit path is unavailable. This is a diagnostic
 * helper tied to jME 3.10 internals, not a portable production screenshot API.
 */
public class DisplayScreenshotAppState extends ScreenshotAppState {
    private Application app;
    private RenderManager renderManager;
    private ViewPort viewport;
    private boolean requested;
    private FrameBuffer output;
    private Picture quad;
    private Material material;
    private Texture2D offscreenLinearSource;

    public DisplayScreenshotAppState(String path, String name) { super(path, name); }
    public void setOffscreenLinearSource(Texture2D source) { offscreenLinearSource=source; }
    @Override public void initialize(AppStateManager states, Application application) {
        app=application; super.initialize(states, application);
    }
    @Override public void initialize(RenderManager rm, ViewPort vp) {
        super.initialize(rm,vp);renderManager=rm;viewport=vp;
    }
    @Override public void takeScreenshot() {requested=true;super.takeScreenshot();}
    @Override public void postFrame(FrameBuffer fb) {
        if (!requested) {super.postFrame(fb);return;}
        requested=false;
        try {
            Texture2D source=offscreenLinearSource;
            Material original=null;
            if(source==null){
                Object context=app.getContext();
                Field sourceField=findField(context.getClass(),"blitColorTexture");
                Field materialField=findField(context.getClass(),"blitMaterial");
                source=(Texture2D)sourceField.get(context);
                original=(Material)materialField.get(context);
            }
            if(source==null || (offscreenLinearSource==null && (original==null || original.getParam("Srgb")==null
                    || !Boolean.TRUE.equals(original.getParam("Srgb").getValue())))) {
                System.out.println("DISPLAY_CAPTURE using engine path: SDL shader conversion inactive");
                super.postFrame(fb);return;
            }
            int width=viewport.getCamera().getWidth(), height=viewport.getCamera().getHeight();
            if(output==null || output.getWidth()!=width || output.getHeight()!=height) {
                if(output!=null)output.dispose();
                output=new FrameBuffer(width,height,1);output.setColorBuffer(Image.Format.RGBA8);
                quad=new Picture("display-capture");quad.setWidth(width);quad.setHeight(height);
                material=new Material(app.getAssetManager(),"Common/MatDefs/Blit/Blit.j3md");
                material.setBoolean("Srgb",true);material.getAdditionalRenderState().setDepthTest(false);
                material.getAdditionalRenderState().setDepthWrite(false);quad.setMaterial(material);quad.updateGeometricState();
            }
            material.setTexture("Texture",source);
            Renderer renderer=renderManager.getRenderer();Camera previousCamera=renderManager.getCurrentCamera();
            FrameBuffer previous=renderer.getCurrentFrameBuffer();
            renderer.setFrameBuffer(output);renderManager.setCamera(viewport.getCamera(),true);
            renderManager.renderGeometry(quad);super.postFrame(output);
            renderer.setFrameBuffer(previous);renderManager.setCamera(previousCamera,true);
            System.out.println("DISPLAY_CAPTURE applied jME SDL sRGB shader");
        } catch (ReflectiveOperationException e) {
            System.out.println("DISPLAY_CAPTURE fallback: "+e);super.postFrame(fb);
        }
    }
    @Override public void cleanup() {if(output!=null)output.dispose();super.cleanup();}
    private static Field findField(Class<?> type,String name) throws NoSuchFieldException {
        for(Class<?> c=type;c!=null;c=c.getSuperclass())try {Field f=c.getDeclaredField(name);f.setAccessible(true);return f;}catch(NoSuchFieldException ignored){}
        throw new NoSuchFieldException(name);
    }
}
