import com.mygame.Main;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.input.Joystick;
import com.jme3.input.JoystickAxis;
import com.jme3.input.JoystickButton;
import com.jme3.system.AppSettings;

/** Reports controller metadata from the actual desktop backend, without recording user inputs. */
public class GamepadDeviceProbe extends Main {
    public static void main(String[] args)throws Exception{System.setProperty("jaimecanopy.saveDir",java.nio.file.Files.createTempDirectory("jaimecanopy-pad-probe-").toString());GamepadDeviceProbe a=new GamepadDeviceProbe();AppSettings s=new AppSettings(true);s.setTitle("Jaime's Canopy Controller Probe");s.setResolution(960,540);s.setRenderer(AppSettings.LWJGL_OPENGL3);s.setAudioRenderer(null);s.setUseJoysticks(true);a.setSettings(s);a.setShowSettings(false);a.start();}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){long started;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        public void update(float dt){if(started==0)started=System.nanoTime();if(System.nanoTime()-started<5_000_000_000L)return;Joystick[] pads=getInputManager().getJoysticks();System.out.println("GAMEPAD_DEVICE_COUNT "+(pads==null?0:pads.length));if(pads!=null)for(Joystick pad:pads){System.out.println("GAMEPAD_DEVICE "+pad.getName());for(JoystickAxis axis:pad.getAxes())System.out.println("GAMEPAD_AXIS "+axis.getLogicalId()+" "+axis.getName());for(JoystickButton button:pad.getButtons())System.out.println("GAMEPAD_BUTTON "+button.getLogicalId()+" "+button.getName());}System.out.println("GAMEPAD_DEVICE_PROBE_DONE");getApplication().stop();}
    });}
}
