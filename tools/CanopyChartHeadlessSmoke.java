import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.input.JoystickButton;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import java.lang.reflect.*;

/** Exercises real game pause, chart layout and synthetic controller actions. */
public class CanopyChartHeadlessSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    static Spatial find(Node parent,String name){if(name.equals(parent.getName()))return parent;for(Spatial child:parent.getChildren()){if(name.equals(child.getName()))return child;if(child instanceof Node){Spatial hit=find((Node)child,name);if(hit!=null)return hit;}}return null;}
    static void action(MonkeyGame g,String name){g.onAction(name,true,0);g.onAction(name,false,0);}
    public static void main(String[] args){CanopyChartHeadlessSmoke app=new CanopyChartHeadlessSmoke();AppSettings s=new AppSettings(true);s.setAudioRenderer(null);app.setSettings(s);app.setShowSettings(false);app.start(JmeContext.Type.Headless);}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int frames;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{if(++frames<20)return;MonkeyGame g=getStateManager().getState(MonkeyGame.class);Object hud=field(g,"hud"), chart=field(hud,"chart");Method reset=MonkeyGame.class.getDeclaredMethod("reset",int.class);reset.setAccessible(true);
            Node root=(Node)find(getGuiNode(),"canopy-chart"), expanded=(Node)root.getChild("expanded-landmarks"), market=(Node)root.getChild("market-landmark"), observatory=(Node)root.getChild("observatory-landmark");Spatial player=root.getChild("chart-player");
            check(root.getLocalCullHint()==Spatial.CullHint.Always,"chart initially visible");
            Vector3f before=((Vector3f)field(g,"pos")).clone();action(g,"chart");g.update(.05f);check(root.getLocalCullHint()==Spatial.CullHint.Inherit,"F2 did not open");check(((com.jme3.font.BitmapText)field(chart,"closeHint")).getText().contains("F2"),"keyboard close hint missing");check(expanded.getLocalCullHint()==Spatial.CullHint.Inherit,"expanded markers absent");check(observatory.getLocalCullHint()==Spatial.CullHint.Inherit,"observatory marker absent");check(market.getLocalCullHint()==Spatial.CullHint.Inherit,"market missing");
            action(g,"forward");g.update(.05f);check(before.equals(field(g,"pos")),"player moved while map open");
            float expected=290+before.x*1.75f;check(Math.abs(player.getLocalTranslation().x-expected)<.01f,"player marker incorrect");
            ((Vector3f)field(g,"pos")).set(120,14,0);getCamera().lookAtDirection(Vector3f.UNIT_X,Vector3f.UNIT_Y);g.update(.01f);
            check(Math.abs(player.getLocalTranslation().x-(290+98*1.75f))<.01f,"outside marker not clamped");
            check(((com.jme3.font.BitmapText)field(chart,"outside")).getText().contains("BEYOND"),"outside warning missing");
            Vector3f facing=player.getLocalRotation().mult(Vector3f.UNIT_Y);check(facing.x>.99f && Math.abs(facing.y)<.01f,"facing direction incorrect");
            getCamera().resize(400,300,true);g.update(.01f);Node hudRoot=(Node)field(hud,"root");float pixelWidth=root.getLocalScale().x*hudRoot.getLocalScale().x*580;check(pixelWidth>340 && pixelWidth<400,"small chart layout "+pixelWidth);
            ((Vector3f)field(g,"pos")).set(before);action(g,"chart");check(root.getLocalCullHint()==Spatial.CullHint.Always,"F2 did not close");
            Object pad=field(g,"gamepad");Method button=pad.getClass().getDeclaredMethod("button",String.class,boolean.class);button.setAccessible(true);button.invoke(pad,JoystickButton.BUTTON_XBOX_DPAD_UP,true);button.invoke(pad,JoystickButton.BUTTON_XBOX_DPAD_UP,false);g.update(.01f);check(root.getLocalCullHint()==Spatial.CullHint.Inherit,"controller did not open");Field mode=pad.getClass().getDeclaredField("usingGamepad");mode.setAccessible(true);mode.setBoolean(pad,true);g.update(.01f);check(((com.jme3.font.BitmapText)field(chart,"closeHint")).getText().contains("DPAD"),"controller close hint missing");button.invoke(pad,JoystickButton.BUTTON_XBOX_DPAD_UP,true);button.invoke(pad,JoystickButton.BUTTON_XBOX_DPAD_UP,false);check(root.getLocalCullHint()==Spatial.CullHint.Always,"controller did not close");
            reset.invoke(g,9);action(g,"chart");g.update(.01f);check(expanded.getLocalCullHint()==Spatial.CullHint.Always,"old world got new landmarks");check(observatory.getLocalCullHint()==Spatial.CullHint.Always,"old world got observatory");check(market.getLocalCullHint()==Spatial.CullHint.Inherit,"old market absent");action(g,"chart");
            reset.invoke(g,5);action(g,"chart");g.update(.01f);check(market.getLocalCullHint()==Spatial.CullHint.Always,"old world got market");action(g,"pause");check(root.getLocalCullHint()==Spatial.CullHint.Always && (Boolean)field(g,"manualPause"),"pause transition failed");action(g,"pause");
            action(g,"chart");Method focus=MonkeyGame.class.getDeclaredMethod("pauseForFocusLoss");focus.setAccessible(true);focus.invoke(g);check(root.getLocalCullHint()==Spatial.CullHint.Always && (Boolean)field(g,"manualPause"),"focus transition failed");
            System.out.println("CANOPY_CHART_PASS gating, pause, keyboard, controller, focus");getApplication().stop();
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
