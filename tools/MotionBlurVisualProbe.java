import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.material.Material;
import com.jme3.math.Vector3f;
import com.jme3.post.Filter;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import com.jme3.texture.FrameBuffer;
import com.jme3.texture.Image;
import com.jme3.texture.Texture2D;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;

/** Fixed camera rotation replayed with motion blur on and off, rendered offscreen. */
public class MotionBlurVisualProbe extends Main {
    static Object field(Object o,String n)throws Exception { Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o); }
    public static void main(String[] args)throws Exception {
        Path save=Path.of("/tmp/jaimecanopy-motion-probe");Files.createDirectories(save);
        Files.writeString(save.resolve("graphics-settings.properties"),"sun=true\nlantern=false\nbloom=true\nfxaa=false\nambientOcclusion=1\nvsync=false\nmotionBlur=true\n");
        System.setProperty("jaimecanopy.saveDir",save.toString());System.setProperty("jaimecanopy.skipMenu","true");
        MotionBlurVisualProbe app=new MotionBlurVisualProbe();AppSettings settings=new AppSettings(true);
        settings.setResolution(1280,720);settings.setRenderer(AppSettings.LWJGL_OPENGL3);settings.setAudioRenderer(null);
        settings.setVSync(false);settings.setFrameRate(-1);settings.setUseJoysticks(false);
        app.setSettings(settings);app.setShowSettings(false);app.start(JmeContext.Type.OffscreenSurface);
    }
    @Override public void simpleInitApp(){
        super.simpleInitApp();
        Texture2D outputColor=new Texture2D(1280,720,Image.Format.RGBA8);
        FrameBuffer output=new FrameBuffer(1280,720,1);
        output.addColorTarget(FrameBuffer.FrameBufferTarget.newTarget(outputColor));
        output.setDepthTarget(FrameBuffer.FrameBufferTarget.newTarget(Image.Format.Depth24));
        getRenderer().setMainFrameBufferOverride(output);
        DisplayScreenshotAppState screen=new DisplayScreenshotAppState("docs/diagnostics/","motion-blur-on");
        screen.setOffscreenLinearSource(outputColor);screen.setIsNumbered(false);getStateManager().attach(screen);
        getStateManager().attach(new BaseAppState(){
            long started=System.nanoTime(),since;int stage,frame;Filter blur;
            protected void initialize(Application a){} protected void cleanup(Application a){}
            protected void onEnable(){} protected void onDisable(){}
            public void update(float dt){try{
                MonkeyGame game=getStateManager().getState(MonkeyGame.class);Object graphics=field(game,"graphicsState");Object pipeline=field(graphics,"customPipeline");
                if((Boolean)field(pipeline,"disabled"))throw new IllegalStateException("Deferred fallback");
                double elapsed=(System.nanoTime()-started)*1e-9;
                if(stage==0 && elapsed>15 && ((EnvironmentProbeControl)field(field(game,"skyState"),"skyProbe")).isReady() && field(pipeline,"geometryPass")!=null){
                    blur=(Filter)field(graphics,"motionBlur");if(!blur.isEnabled())throw new IllegalStateException("Blur disabled");
                    Field pause=MonkeyGame.class.getDeclaredField("manualPause");pause.setAccessible(true);pause.setBoolean(game,true);
                    getGuiNode().setCullHint(Spatial.CullHint.Always);stage=1;frame=0;
                }
                if(stage==1||stage==3){
                    getCamera().setLocation(new Vector3f(7.5f,15.7f,.5f));float a=-.2f+.01f*frame;
                    getCamera().lookAtDirection(new Vector3f((float)Math.cos(a),-.25f,(float)Math.sin(a)).normalizeLocal(),Vector3f.UNIT_Y);
                    if(++frame==40){
                        if(stage==1){Method get=blur.getClass().getDeclaredMethod("getMaterial");get.setAccessible(true);Material mat=(Material)get.invoke(blur);
                            if((Float)mat.getParamValue("ShutterScale")<=0)throw new IllegalStateException("No motion-blur history");}
                        screen.setFileName(stage==1?"motion-blur-on":"motion-blur-off");screen.takeScreenshot();stage++;since=System.nanoTime();frame=0;
                    }
                } else if(stage==2 && (System.nanoTime()-since)>2_000_000_000L){blur.setEnabled(false);stage=3;frame=0;}
                else if(stage==4 && (System.nanoTime()-since)>2_000_000_000L){System.out.println("MOTION_BLUR_GPU_PASS");getApplication().stop();}
                if(elapsed>100)throw new IllegalStateException("Motion blur probe timed out");
            }catch(Throwable e){e.printStackTrace();System.exit(2);}}
        });
    }
}
