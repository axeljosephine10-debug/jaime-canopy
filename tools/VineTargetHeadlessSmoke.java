import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.font.BitmapText;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import com.simsilica.lemur.Label;
import java.lang.reflect.*;

/** Checks anchor feedback remains visual with no label next to the crosshair. */
public class VineTargetHeadlessSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    public static void main(String[] args){VineTargetHeadlessSmoke a=new VineTargetHeadlessSmoke();AppSettings s=new AppSettings(true);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start(JmeContext.Type.Headless);}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int frames;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{if(++frames<20)return;MonkeyGame g=getStateManager().getState(MonkeyGame.class);Object hud=field(g,"hud");BitmapText cross=(BitmapText)field(hud,"cross");Node overlay=(Node)field(hud,"gameplayOverlay");final boolean[] label={false};overlay.depthFirstTraversal(s->{if(s instanceof Label && "VINE".equals(((Label)s).getText()))label[0]=true;});check(!label[0],"vine text remains");Vector3f p=(Vector3f)field(g,"pos");p.set(7.5f,14.01f,.5f);getCamera().setLocation(p.add(0,1.65f,0));getCamera().lookAtDirection(new Vector3f(1,-1.2f,0).normalizeLocal(),Vector3f.UNIT_Y);for(int i=0;i<5;i++)g.update(.05f);check((Boolean)field(hud,"vineTarget")&&cross.getColor().g>cross.getColor().r,"valid target is not green");g.onAction("swing",true,0);check(field(g,"anchor")!=null&&!(Boolean)field(hud,"vineTarget"),"attach feedback failed");g.onAction("swing",false,0);for(int i=0;i<5;i++)g.update(.05f);check((Boolean)field(hud,"vineTarget"),"target did not return after release");g.onAction("pause",true,0);check(!(Boolean)field(hud,"vineTarget"),"target stayed active while paused");System.out.println("VINE_TARGET_HEADLESS_PASS no label, green target, attach/release, pause");getApplication().stop();}catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
