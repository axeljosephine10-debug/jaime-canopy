import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.app.state.ScreenshotAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.material.Material;
import com.jme3.math.Vector3f;
import com.jme3.post.FilterPostProcessor;
import com.jme3.renderer.Renderer;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.VertexBuffer;
import com.jme3.system.AppSettings;
import com.jme3.texture.Texture;
import java.lang.reflect.Field;

/** Fixed scene A/B of bark normal maps plus effective renderer and pipeline state. */
public class RenderPipelineDiagnostic extends Main {
    static Object field(Object o,String n) throws Exception { Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o); }
    public static void main(String[] args) {
        System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-render-diagnostic");
        RenderPipelineDiagnostic app=new RenderPipelineDiagnostic();AppSettings s=new AppSettings(true);
        s.setResolution(1280,720);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);
        app.setSettings(s);app.setShowSettings(false);app.start();
    }
    public void simpleInitApp() {
        super.simpleInitApp();
        DisplayScreenshotAppState screen=new DisplayScreenshotAppState("docs/diagnostics/","normal-srgb-on");screen.setIsNumbered(false);
        getStateManager().attach(screen);
        getStateManager().attach(new BaseAppState() {
            long started; boolean first, second;
            protected void initialize(Application a){} protected void cleanup(Application a){} protected void onEnable(){} protected void onDisable(){}
            public void update(float dt) { try {
                MonkeyGame game=getStateManager().getState(MonkeyGame.class);
                if(started==0){Field f=MonkeyGame.class.getDeclaredField("manualPause");f.setAccessible(true);f.setBoolean(game,true);
                    ((Node)field(game,"actors")).setCullHint(Spatial.CullHint.Always);started=System.nanoTime();}
                getCamera().setLocation(new Vector3f(7.5f,15.7f,.5f));
                getCamera().lookAtDirection(new Vector3f(1,-1.2f,0).normalizeLocal(),Vector3f.UNIT_Y);
                double seconds=(System.nanoTime()-started)*1e-9;
                if(seconds>15 && !first){
                    Object ctx=getContext(); Field blitField=ctx.getClass().getSuperclass().getDeclaredField("blitColorTexture");blitField.setAccessible(true); Field materialField=ctx.getClass().getSuperclass().getDeclaredField("blitMaterial");materialField.setAccessible(true); Material blit=(Material)materialField.get(ctx); System.out.println("DISPLAY_BLIT active="+(blitField.get(ctx)!=null)+" srgb="+(blit==null ? "unavailable" : blit.getParam("Srgb").getValue()));
                    Renderer r=getRenderer();FilterPostProcessor pp=(FilterPostProcessor)field(field(game,"graphicsState"),"postProcessor");
                    EnvironmentProbeControl probe=(EnvironmentProbeControl)field(field(game,"skyState"),"skyProbe");
                    System.out.println("PIPELINE settingsGamma="+getContext().getSettings().isGammaCorrection()+" framebufferSRGB="+r.isMainFrameBufferSrgb()+" linearizeSRGB="+r.isLinearizeSrgbImages()+" hdrFormat="+pp.getDefaultPassTextureFormat()+" probeReady="+probe.isReady()+" filters="+pp.getFilterList());
                    for(String n:new String[]{"wood","paleWood","planksMaterial"}){Material m=(Material)field(game,n);System.out.println("MATERIAL "+n+" normalScale="+m.getParam("NormalScale").getValue()+" normalType="+m.getParam("NormalType").getValue());
                        for(String key:new String[]{"BaseColorMap","NormalMap","RoughnessMap"}){Texture t=m.getTextureParam(key).getTextureValue();System.out.println("MAP "+n+" "+key+" color="+t.getImage().getColorSpace()+" min="+t.getMinFilter()+" mips="+t.getImage().isMipmapsGenerated());}}
                    int[] counts={0,0};((Node)field(game,"world")).depthFirstTraversal(s->{if(s instanceof Geometry && s.getName().startsWith("jaimecanopy-")){counts[0]++;if(((Geometry)s).getMesh().getBuffer(VertexBuffer.Type.Tangent)!=null)counts[1]++;}});
                    System.out.println("MESH chunkGeometries="+counts[0]+" withTangents="+counts[1]);
                    screen.takeScreenshot();first=true;
                }
                if(seconds>19 && !second){for(String n:new String[]{"wood","paleWood","planksMaterial"})((Material)field(game,n)).setFloat("NormalScale",0f);
                    screen.setFileName("normal-srgb-off");screen.takeScreenshot();second=true;}
                if(seconds>22){System.out.println("RENDER_PIPELINE_DIAGNOSTIC_PASS");getApplication().stop();}
            }catch(Throwable e){e.printStackTrace();System.exit(2);}}
        });
    }
}
