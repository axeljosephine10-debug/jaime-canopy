import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.bounding.BoundingBox;
import com.jme3.scene.Node;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import com.simsilica.lemur.Label;
import java.lang.reflect.Field;

/** Checks the six-slot and control-guide bounds without opening a desktop window. */
public class HotbarLayoutHeadlessSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void check(boolean value,String reason){if(!value)throw new AssertionError(reason);}
    public static void main(String[] args){System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-hotbar-headless");HotbarLayoutHeadlessSmoke app=new HotbarLayoutHeadlessSmoke();AppSettings s=new AppSettings(true);s.setAudioRenderer(null);s.setResolution(Integer.getInteger("ui.width",960),Integer.getInteger("ui.height",540));s.setFrameRate(60);app.setSettings(s);app.setShowSettings(false);app.start(JmeContext.Type.Headless);}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int stage,frames;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{MonkeyGame game=getStateManager().getState(MonkeyGame.class);Object hud=field(game,"hud");Node root=(Node)field(hud,"root");if(++frames<15)return;
            if(stage==0){game.onAction("six",true,0);stage=1;frames=0;return;}
            root.updateGeometricState();Label[] slots=(Label[])field(hud,"slots");check(slots.length==8,"wrong slot count");check(slots[0].getText().equals("1\n5")&&slots[5].getText().equals("6\n0"),"starting counts wrong");check(((Label)field(hud,"selectedDescription")).getText().contains("AMBER LEAF"),"selected item name missing");Node overlay=(Node)field(hud,"gameplayOverlay");Node hearts=(Node)overlay.getChild("health-hearts");check(hearts!=null&&hearts.getQuantity()==20,"ten hearts missing");
            float previousRight=-1;for(Label slot:slots){BoundingBox b=(BoundingBox)slot.getWorldBound();check(b!=null,"slot bound missing");float left=b.getCenter().x-b.getXExtent(),right=b.getCenter().x+b.getXExtent();check(left>=0&&right<=getCamera().getWidth(),"slot offscreen");check(left>=previousRight-.1f,"slots overlap");previousRight=right;
                final com.jme3.font.BitmapText[] text={null};slot.depthFirstTraversal(s->{if(s instanceof com.jme3.font.BitmapText)text[0]=(com.jme3.font.BitmapText)s;});
                check(text[0]!=null,"slot text missing");BoundingBox tb=(BoundingBox)text[0].getWorldBound();
                check(tb.getCenter().x-tb.getXExtent()>=left-.5f && tb.getCenter().x+tb.getXExtent()<=right+.5f,"slot text outside box: "+slot.getText());}
            BoundingBox hb=(BoundingBox)hearts.getWorldBound(),sb=(BoundingBox)slots[0].getWorldBound();check(hb.getCenter().y+hb.getYExtent()<sb.getCenter().y-sb.getYExtent(),"hearts not below slots");System.out.println("HOTBAR_LAYOUT_HEADLESS_PASS "+getCamera().getWidth()+"x"+getCamera().getHeight()+" eight slots, counts and hearts");getApplication().stop();
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
