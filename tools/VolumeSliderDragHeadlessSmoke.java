import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import com.simsilica.lemur.Button;
import com.simsilica.lemur.Slider;
import com.simsilica.lemur.event.CursorButtonEvent;
import com.simsilica.lemur.event.CursorEventControl;
import com.simsilica.lemur.event.CursorMotionEvent;
import java.lang.reflect.Field;

/** Exercises Lemur's actual drag handler with a laid-out pause menu. */
public class VolumeSliderDragHeadlessSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    public static void main(String[] args){VolumeSliderDragHeadlessSmoke a=new VolumeSliderDragHeadlessSmoke();AppSettings s=new AppSettings(true);s.setResolution(960,540);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start(JmeContext.Type.Headless);}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int frames;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){try{MonkeyGame g=getStateManager().getState(MonkeyGame.class);if(++frames==20){g.onAction("pause",true,0);return;}if(frames<30)return;Object hud=field(g,"hud"),menu=field(hud,"pauseMenu"),audio=field(field(g,"audio"),"sounds");Slider slider=(Slider)field(menu,"volumeSlider");Button thumb=slider.getThumbButton();check(thumb.getSize().x>0&&thumb.getSize().y>0,"thumb has zero size");check(slider.getRangePanel().getSize().x>thumb.getSize().x,"no usable slider track");CursorEventControl control=thumb.getControl(CursorEventControl.class);check(control!=null,"drag handler missing");Vector3f origin=thumb.getWorldTranslation();float x=origin.x+thumb.getSize().x*.5f,y=origin.y-thumb.getSize().y*.5f;double initial=slider.getModel().getValue();
            control.cursorButtonEvent(new CursorButtonEvent(0,true,getGuiViewPort(),thumb,x,y,null),thumb,thumb);
            control.cursorMoved(new CursorMotionEvent(getGuiViewPort(),thumb,x-45,y,0,0,null),thumb,thumb);
            control.cursorButtonEvent(new CursorButtonEvent(0,false,getGuiViewPort(),thumb,x-45,y,null),thumb,thumb);
            check(slider.getModel().getValue()<initial-.05,"drag did not move slider");g.update(.016f);check(Math.abs((Float)field(audio,"volume")-slider.getModel().getValue())<.001,"drag did not change master volume");System.out.println("VOLUME_DRAG_PASS thumb, track, drag handler and game volume");getApplication().stop();
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
