import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.StatsAppState;
import com.jme3.app.state.BaseAppState;
import com.jme3.bounding.BoundingBox;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import java.lang.reflect.Field;

/** Exercises real Lemur bounds across resize, hotbar materials, shapes and input hint modes. */
public class HudResponsiveHeadlessSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void set(Object o,String n,Object value)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);f.set(o,value);}
    static void check(boolean b,String message){if(!b)throw new AssertionError(message);}
    public static void main(String[] args){HudResponsiveHeadlessSmoke app=new HudResponsiveHeadlessSmoke();AppSettings s=new AppSettings(true);s.setAudioRenderer(null);s.setResolution(1280,720);s.setFrameRate(60);app.setSettings(s);app.setShowSettings(false);app.start(JmeContext.Type.Headless);}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){
        final int[][] dimensions={{1280,720},{400,300},{640,480},{1280,720}};
        final String[] slots={"one","two","two","two","three","four","five","six","seven","seven","eight","eight"};
        final int[] shape={0,0,1,2,0,0,0,0,0,1,0,1};
        int size,mode,item,wait=20;boolean staged;
        protected void initialize(Application app){} protected void cleanup(Application app){} protected void onEnable(){} protected void onDisable(){}
        public void update(float dt){try{
            MonkeyGame game=getStateManager().getState(MonkeyGame.class);
            if(wait-->0)return;
            if(!staged){
                int[] d=dimensions[size];getCamera().resize(d[0],d[1],true);
                set(field(game,"gamepad"),"usingGamepad",mode==1);
                set(game,"slabSelected",false);set(game,"rampSelected",false);
                game.onAction(slots[item],true,0);
                for(int i=0;i<shape[item];i++)game.onAction("shape",true,0);
                if(shape[item]==2)game.onAction("rotateShape",true,0);
                staged=true;wait=4;return;
            }
            getGuiNode().updateGeometricState();Object hud=field(game,"hud");Spatial label=(Spatial)field(hud,"selectedDescription");BoundingBox bounds=(BoundingBox)label.getWorldBound();
            check(bounds!=null,"hint bounds missing");
            if(dimensions[size][0]==1280)check(Math.abs(label.getLocalScale().x-1f)<.001f,"normal-size hint was unnecessarily scaled");
            float left=bounds.getCenter().x-bounds.getXExtent(),right=bounds.getCenter().x+bounds.getXExtent();
            check(left>=-.5f&&right<=dimensions[size][0]+.5f,"hint outside viewport "+dimensions[size][0]+" mode="+mode+" slot="+slots[item]+" right="+right);
            StatsAppState stats=getStateManager().getState(StatsAppState.class);BoundingBox statsBounds=(BoundingBox)stats.getStatsView().getWorldBound();BoundingBox fpsBounds=(BoundingBox)stats.getFpsText().getWorldBound();
            check(statsBounds!=null&&fpsBounds!=null,"render stats bounds missing");
            check(fpsBounds.getCenter().y-fpsBounds.getYExtent()>bounds.getCenter().y+bounds.getYExtent(),"stats overlap hotbar hint");
            check(statsBounds.getCenter().y+statsBounds.getYExtent()<=dimensions[size][1]+.5f,"stats outside viewport");
            staged=false;wait=0;if(++item==slots.length){item=0;if(++mode==2){mode=0;if(++size==dimensions.length){System.out.println("HUD_RESPONSIVE_PASS 400/640/1280, resize, 12 item shapes, mouse/controller and stats");getApplication().stop();}}}
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
