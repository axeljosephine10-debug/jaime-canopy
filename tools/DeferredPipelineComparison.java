import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.environment.EnvironmentProbeControl;
import com.jme3.math.Vector3f;
import com.jme3.scene.Spatial;
import com.jme3.scene.Geometry;
import com.jme3.material.Material;
import com.jme3.material.MatParam;
import com.jme3.texture.Texture;
import java.util.IdentityHashMap;
import java.util.Map;
import com.jme3.system.AppSettings;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Fixed-camera comparison, after the sky probe and both rendering paths have warmed up. */
public class DeferredPipelineComparison extends Main {
    static Object field(Object owner, String name) throws Exception {
        Field f = owner.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(owner);
    }
    public static void main(String[] args) throws Exception {
        Path save = Path.of("/tmp/jaimecanopy-deferred-comparison"); Files.createDirectories(save);
        Files.writeString(save.resolve("graphics-settings.properties"), "optimizedPipeline=" + Boolean.getBoolean("comparison.customOnly") + "\nfullscreen=false\nvsync=false\nsun=true\nlantern=true\nbloom=true\nfxaa=true\n");
        System.setProperty("jaimecanopy.saveDir", save.toString());
        DeferredPipelineComparison app = new DeferredPipelineComparison(); AppSettings settings = new AppSettings(true);
        settings.setResolution(1280,720); settings.setRenderer(AppSettings.LWJGL_OPENGL3); settings.setAudioRenderer(null);
        settings.setVSync(false); settings.setFrameRate(-1); settings.setUseJoysticks(false);
        app.setSettings(settings); app.setShowSettings(false); app.start();
    }
    @Override public void loseFocus() {}
    @Override public void simpleInitApp() {
        super.simpleInitApp();
        DisplayScreenshotAppState screen = new DisplayScreenshotAppState("docs/diagnostics/", "deferred-classic");
        screen.setIsNumbered(false); getStateManager().attach(screen);
        getStateManager().attach(new BaseAppState() {
            long started, phaseStart; int phase; List<Float> frames=new ArrayList<>();
            protected void initialize(Application a) {} protected void cleanup(Application a) {}
            protected void onEnable() {} protected void onDisable() {}
            public void update(float dt) { try {
                if(started==0) started=System.nanoTime();
                double elapsed=(System.nanoTime()-started)*1e-9;
                MonkeyGame game=getStateManager().getState(MonkeyGame.class);
                Object graphics=field(game,"graphicsState");
                Object pipeline=field(graphics,"customPipeline");
                if((Boolean)field(pipeline,"disabled")) throw new IllegalStateException("Deferred pipeline entered fallback");
                if(phase==0 && elapsed>15 && ((EnvironmentProbeControl)field(field(game,"skyState"),"skyProbe")).isReady() && field(game,"bananaPlantPrototype")!=null) {
                    getGuiNode().setCullHint(Spatial.CullHint.Always);
                    Field pause=MonkeyGame.class.getDeclaredField("manualPause");pause.setAccessible(true);pause.setBoolean(game,true);
                    phase=Boolean.getBoolean("comparison.customOnly")?4:1;phaseStart=System.nanoTime();
                }
                if(phase>0){
                    if ("observatory".equals(System.getProperty("comparison.scene"))) {
                        getCamera().setLocation(new Vector3f(-69.3f,25.66f,2.7f));
                        getCamera().lookAt(new Vector3f(-67.4f,24.8f,4.6f),Vector3f.UNIT_Y);
                    } else {
                        getCamera().setLocation(new Vector3f(7.5f,15.7f,.5f));
                        getCamera().lookAtDirection(new Vector3f(1,-.38f,0).normalizeLocal(),Vector3f.UNIT_Y);
                    }
                    double t=(System.nanoTime()-phaseStart)*1e-9;
                    if(phase==1 || phase==3){
                        if(t>5 && dt>0)frames.add(dt*1000f);
                        if(t>14){Collections.sort(frames);System.out.printf(Locale.ROOT,"COMPARE %s frames=%d median_ms=%.3f p95_ms=%.3f%n",phase==1?"CLASSIC":"CUSTOM",frames.size(),frames.get(frames.size()/2),frames.get((int)(frames.size()*.95)));
                            screen.setFileName("deferred-"+System.getProperty("comparison.scene","spawn")+(phase==1?"-classic":"-custom"));screen.takeScreenshot();phase=phase==1?2:5;phaseStart=System.nanoTime();frames.clear();}
                    } else if(phase==2 && t>2){
                        Method toggle=graphics.getClass().getDeclaredMethod("changeGraphicsSetting",String.class);toggle.setAccessible(true);toggle.invoke(graphics,"graphicsPipeline");phase=4;phaseStart=System.nanoTime();
                    } else if(phase==4){
                        Object geometry=field(pipeline,"geometryPass");
                        if(geometry!=null){int count=((Set<?>)field(geometry,"rendered")).size(); if(count>0){System.out.println("DEFERRED_ACTIVE geometries="+count);
                            Object adapter=field(geometry,"adapter"); Method convert=adapter.getClass().getDeclaredMethod("convert",Material.class); convert.setAccessible(true);
                            Map<Material,Boolean> seen=new IdentityHashMap<>();
                            getRootNode().depthFirstTraversal(spatial->{if(!(spatial instanceof Geometry))return;Material m=((Geometry)spatial).getMaterial();if(seen.containsKey(m))return;
                                try{boolean supported=convert.invoke(adapter,m)!=null;seen.put(m,supported);if(!supported){StringBuilder b=new StringBuilder("FORWARD_MATERIAL "+m.getMaterialDef().getAssetName()+" name="+m.getName());
                                for(String key:new String[]{"BaseColorMap","NormalMap","RoughnessMap","MetallicRoughnessMap","LightMap"}){MatParam p=m.getParam(key);if(p!=null && p.getValue() instanceof Texture){Texture tx=(Texture)p.getValue();b.append(" ").append(key).append(":").append(tx.getKey()).append(":").append(tx.getWrap(Texture.WrapAxis.S)).append("/").append(tx.getWrap(Texture.WrapAxis.T));}}System.out.println(b);}}
                                catch(Exception e){throw new RuntimeException(e);}});
                            System.out.println("MATERIAL_COVERAGE total="+seen.size()+" deferred="+seen.values().stream().filter(Boolean::booleanValue).count());
                            phase=3;phaseStart=System.nanoTime();}}
                        if(t>60)throw new IllegalStateException("No deferred geometries within 60 seconds");
                    } else if(phase==5 && t>3){
                        Method toggle=graphics.getClass().getDeclaredMethod("changeGraphicsSetting",String.class);toggle.setAccessible(true);toggle.invoke(graphics,"graphicsSun");phase=7;phaseStart=System.nanoTime();
                    } else if(phase==7 && t>4){
                        screen.setFileName("deferred-shadow-off");screen.takeScreenshot();System.out.println("SUN_SHADOW_OFF_PASS");phase=8;phaseStart=System.nanoTime();
                    } else if(phase==8 && t>2){
                        Method toggle=graphics.getClass().getDeclaredMethod("changeGraphicsSetting",String.class);toggle.setAccessible(true);toggle.invoke(graphics,"graphicsSun");toggle.invoke(graphics,"graphicsAo");phase=9;phaseStart=System.nanoTime();
                    } else if(phase==9 && t>4){
                        screen.setFileName("deferred-ao-on");screen.takeScreenshot();System.out.println("SSAO_ON_PASS");phase=10;phaseStart=System.nanoTime();
                    } else if(phase==10 && t>2){
                        Method toggle=graphics.getClass().getDeclaredMethod("changeGraphicsSetting",String.class);toggle.setAccessible(true);toggle.invoke(graphics,"graphicsAo");toggle.invoke(graphics,"graphicsAo");toggle.invoke(graphics,"graphicsPipeline");
                        if(getViewPort().getPipeline()!=null)throw new IllegalStateException("Switch back to classic failed");
                        System.out.println("SWITCH_BACK_CLASSIC_PASS");phase=6;phaseStart=System.nanoTime();
                    } else if(phase==6 && t>3){System.out.println("DEFERRED_COMPARISON_PASS");getApplication().stop();}
                }
                if(elapsed>150)throw new IllegalStateException("comparison timed out");
            }catch(Throwable error){error.printStackTrace();System.exit(2);}}
        });
    }
}
