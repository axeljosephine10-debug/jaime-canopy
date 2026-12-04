import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.math.Vector3f;
import com.jme3.post.filters.LightScatteringFilter;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import com.jme3.texture.FrameBuffer;
import com.jme3.texture.Image;
import com.jme3.texture.Texture2D;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;

/** Offscreen GPU comparison of the moonlit scene with scattering enabled and disabled. */
public class MoonlightVisualProbe extends Main {
    static Object field(Object owner, String name) throws Exception {
        Field f=owner.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(owner);
    }
    public static void main(String[] args) throws Exception {
        Path save=Path.of("/tmp/jaimecanopy-moonlight-probe");Files.createDirectories(save);
        Files.writeString(save.resolve("graphics-settings.properties"),"optimizedPipeline=true\nfullscreen=false\nvsync=false\nsun=true\nlantern=false\nbloom=true\nfxaa=false\nambientOcclusion=1\n");
        System.setProperty("jaimecanopy.saveDir",save.toString());System.setProperty("jaimecanopy.skipMenu","true");
        MoonlightVisualProbe app=new MoonlightVisualProbe();AppSettings settings=new AppSettings(true);
        settings.setResolution(1280,720);settings.setRenderer(AppSettings.LWJGL_OPENGL3);settings.setAudioRenderer(null);
        settings.setVSync(false);settings.setFrameRate(-1);settings.setUseJoysticks(false);
        app.setSettings(settings);app.setShowSettings(false);app.start(JmeContext.Type.OffscreenSurface);
    }
    @Override public void simpleInitApp(){
        super.simpleInitApp();
        Texture2D outputColor=new Texture2D(1280,720,Image.Format.RGBA8);
        FrameBuffer offscreenOutput=new FrameBuffer(1280,720,1);
        offscreenOutput.addColorTarget(FrameBuffer.FrameBufferTarget.newTarget(outputColor));
        offscreenOutput.setDepthTarget(FrameBuffer.FrameBufferTarget.newTarget(Image.Format.Depth24));
        getRenderer().setMainFrameBufferOverride(offscreenOutput);
        DisplayScreenshotAppState screen=new DisplayScreenshotAppState("docs/diagnostics/","moonlight-scattering-on");
        screen.setOffscreenLinearSource(outputColor);
        screen.setIsNumbered(false);getStateManager().attach(screen);
        getStateManager().attach(new BaseAppState(){
            long started=System.nanoTime(),since;int stage; LightScatteringFilter scattering; java.util.List<Float> times=new java.util.ArrayList<>();
            protected void initialize(Application app){} protected void cleanup(Application app){}
            protected void onEnable(){} protected void onDisable(){}
            public void update(float dt){try{
                MonkeyGame game=getStateManager().getState(MonkeyGame.class);
                Object graphics=field(game,"graphicsState");Object pipeline=field(graphics,"customPipeline");
                if((Boolean)field(pipeline,"disabled"))throw new IllegalStateException("Deferred pipeline entered fallback");
                double elapsed=(System.nanoTime()-started)*1e-9;
                if(stage==0 && elapsed>15 && ((EnvironmentProbeControl)field(field(game,"skyState"),"skyProbe")).isReady()
                        && field(game,"bananaPlantPrototype")!=null && field(pipeline,"geometryPass")!=null){
                    scattering=(LightScatteringFilter)field(graphics,"moonScattering");
                    if(scattering==null||!scattering.isEnabled())throw new IllegalStateException("Moon scattering unavailable");
                    Field pause=MonkeyGame.class.getDeclaredField("manualPause");pause.setAccessible(true);pause.setBoolean(game,true);
                    getGuiNode().setCullHint(Spatial.CullHint.Always);stage=1;since=System.nanoTime();
                }
                if(stage>0){
                    if ("ground".equals(System.getProperty("moonProbe.scene"))) {
                        getCamera().setLocation(new Vector3f(7.5f,15.7f,.5f));
                        getCamera().lookAtDirection(new Vector3f(1f,-.38f,0f).normalizeLocal(),Vector3f.UNIT_Y);
                    } else if ("foliage".equals(System.getProperty("moonProbe.scene"))) {
                        getCamera().setLocation(new Vector3f(7.5f,17.0f,.5f));
                        getCamera().lookAtDirection(new Vector3f(-.777f,.293f,-.556f).normalizeLocal(),Vector3f.UNIT_Y);
                    } else {
                        getCamera().setLocation(new Vector3f(0f,100f,0f));
                        getCamera().lookAtDirection(new Vector3f(-.777f,.293f,-.556f).normalizeLocal(),Vector3f.UNIT_Y);
                    }
                    double t=(System.nanoTime()-since)*1e-9;
                    if((stage==1||stage==3)&&t>1&&dt>0)times.add(dt*1000f);
                    if(stage==1&&t>5){java.util.Collections.sort(times);System.out.println("SCATTER_ON_MEDIAN_MS="+times.get(times.size()/2));times.clear();screen.setFileName("moonlight-"+System.getProperty("moonProbe.scene","sky")+"-on");screen.takeScreenshot();stage=2;since=System.nanoTime();}
                    else if(stage==2&&t>3){scattering.setEnabled(false);stage=3;since=System.nanoTime();}
                    else if(stage==3&&t>5){java.util.Collections.sort(times);System.out.println("SCATTER_OFF_MEDIAN_MS="+times.get(times.size()/2));times.clear();screen.setFileName("moonlight-"+System.getProperty("moonProbe.scene","sky")+"-off");screen.takeScreenshot();stage=4;since=System.nanoTime();}
                    else if(stage==4&&t>3){System.out.println("MOONLIGHT_GPU_PASS");getApplication().stop();}
                }
                if(elapsed>100)throw new IllegalStateException("Moonlight probe timed out");
            }catch(Throwable error){error.printStackTrace();System.exit(2);}}
        });
    }
}
