import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.post.FilterPostProcessor;
import com.jme3.post.ssao.SSAOFilter;
import com.jme3.scene.Geometry;
import com.jme3.scene.VertexBuffer;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import com.simsilica.lemur.Slider;
import java.lang.reflect.Field;
import java.nio.FloatBuffer;

public class AtmosphereSettingsHeadlessSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    public static void main(String[] args){AtmosphereSettingsHeadlessSmoke a=new AtmosphereSettingsHeadlessSmoke();AppSettings s=new AppSettings(true);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start(JmeContext.Type.Headless);}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int frames;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{if(++frames<20)return;MonkeyGame g=getStateManager().getState(MonkeyGame.class);Object audio=field(field(g,"audio"),"sounds"),hud=field(g,"hud"),menu=field(hud,"pauseMenu");Slider slider=(Slider)field(menu,"volumeSlider");Geometry birds=(Geometry)getRootNode().getChild("flying-birds");check(birds!=null&&birds.getMesh().getTriangleCount()==30,"bird mesh absent");FloatBuffer positions=(FloatBuffer)birds.getMesh().getBuffer(VertexBuffer.Type.Position).getData();float before=positions.get(0);getStateManager().getState((Class)Class.forName("com.mygame.SkyState")).update(.05f);check(Math.abs(before-positions.get(0))>.00001f,"birds do not move");
            g.onAction("pause",true,0);float paused=positions.get(0);getStateManager().getState((Class)Class.forName("com.mygame.SkyState")).update(.05f);check(positions.get(0)==paused,"birds move during pause");slider.getModel().setValue(.35);g.update(.016f);check(Math.abs((Float)field(audio,"volume")-.35f)<.001f,"slider did not change volume");g.onAction("volumeUp",true,0);g.update(.016f);check(Math.abs(slider.getModel().getValue()-.45)<.001,"keyboard volume did not update slider");
            for(int i=0;i<4;i++)g.onAction("startNext",true,0);g.onAction("shape",true,0);g.update(.016f);check(Math.abs((Float)field(audio,"volume")-.40f)<.001,"controller left did not adjust volume");
            g.onAction("graphicsOpen",true,0);SSAOFilter ao=((FilterPostProcessor)field(field(g,"graphicsState"),"postProcessor")).getFilter(SSAOFilter.class);check(ao!=null&&!ao.isEnabled(),"AO default wrong");g.onAction("graphicsAo",true,0);check(ao.isEnabled()&&Math.abs(ao.getIntensity()-1.2f)<.001,"soft AO failed");g.onAction("graphicsAo",true,0);check(ao.isEnabled()&&Math.abs(ao.getIntensity()-2f)<.001,"strong AO failed");g.onAction("graphicsAo",true,0);check(!ao.isEnabled(),"AO did not switch off");
            System.out.println("ATMOSPHERE_SETTINGS_PASS slider, keyboard, controller, birds, pause and AO levels");getApplication().stop();
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
