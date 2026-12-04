import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.light.PointLight;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import java.lang.reflect.*;
import java.util.*;
import java.util.function.Predicate;

/** Checks real loaded fixtures, editable support and generator switching in an isolated session. */
public class OuterDecorHeadlessSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    public static void main(String[] args){OuterDecorHeadlessSmoke a=new OuterDecorHeadlessSmoke();AppSettings s=new AppSettings(true);s.setAudioRenderer(null);s.setFrameRate(60);a.setSettings(s);a.setShowSettings(false);a.start(JmeContext.Type.Headless);}
    public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){long start;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        @SuppressWarnings("unchecked") public void update(float dt){try{
            if(start==0)start=System.nanoTime();MonkeyGame g=getStateManager().getState(MonkeyGame.class);Object lighting=field(g,"lanternLighting"),decor=field(g,"villageDecor");List<PointLight> lights=(List<PointLight>)field(lighting,"lights");Node fixtures=(Node)field(lighting,"lanterns"),root=(Node)field(decor,"root");Spatial table=root.getChild("workshop-table"),crate=root.getChild("workshop-crate");
            if(lights.size()<8||table==null||crate==null){if(System.nanoTime()-start>30000000000L)throw new AssertionError("assets did not load");return;}
            check(table.getLocalCullHint()!=Spatial.CullHint.Always,"workshop table unsupported");check(crate.getLocalCullHint()!=Spatial.CullHint.Always,"workshop crate unsupported");
            Class<?> cell=Class.forName("com.mygame.terrain.Cell");Method at=cell.getDeclaredMethod("at",Vector3f.class);at.setAccessible(true);Method supported=MonkeyGame.class.getDeclaredMethod("decorSupported",Vector3f.class);supported.setAccessible(true);Method refresh=lighting.getClass().getDeclaredMethod("refresh",Predicate.class);refresh.setAccessible(true);Predicate<Vector3f> query=p->{try{return (Boolean)supported.invoke(g,p);}catch(Exception e){throw new RuntimeException(e);}};Map<Object,Integer> blocks=(Map<Object,Integer>)field(g,"blocks");
            for(int i=6;i<8;i++){PointLight light=lights.get(i);Spatial fixture=fixtures.getChild(i);check(light.isEnabled()&&fixture.getLocalCullHint()!=Spatial.CullHint.Always,"outer lantern unsupported "+i);Object key=at.invoke(null,fixture.getLocalTranslation().add(0,-.02f,0));Integer type=blocks.remove(key);check(type!=null,"support missing");refresh.invoke(lighting,query);check(light.isEnabled()&&((boolean[])field(lighting,"detached"))[i],"unsupported lantern did not detach");blocks.put(key,type);refresh.invoke(lighting,query);check(((boolean[])field(lighting,"detached"))[i],"replaced support reattached lantern");}
            Method reset=MonkeyGame.class.getDeclaredMethod("reset",int.class);reset.setAccessible(true);reset.invoke(g,9);check(!lights.get(6).isEnabled()&&!lights.get(7).isEnabled(),"outer lights active in legacy world");check(table.getLocalCullHint()==Spatial.CullHint.Always&&crate.getLocalCullHint()==Spatial.CullHint.Always,"outer furniture active in legacy world");reset.invoke(g,10);check(lights.get(6).isEnabled()&&lights.get(7).isEnabled(),"outer lights missing after reset");check(table.getLocalCullHint()!=Spatial.CullHint.Always&&crate.getLocalCullHint()!=Spatial.CullHint.Always,"outer furniture missing after reset");System.out.println("OUTER_DECOR_PASS support removal, detachment and legacy/new world isolation");getApplication().stop();
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
