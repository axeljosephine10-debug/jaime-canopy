import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.input.*;
import com.jme3.input.event.*;
import com.jme3.scene.Node;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import com.simsilica.lemur.Button;
import com.simsilica.lemur.Label;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;

/** Loads the most recent expansion backup through the title menu without writing any slot. */
public class ExpansionBackupMenuHeadlessSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    static Button find(Node root,String name){final Button[] result={null};root.depthFirstTraversal(s->{if(s instanceof Button && name.equals(s.getName()))result[0]=(Button)s;});return result[0];}
    static Map<String,byte[]> files(Path dir)throws Exception{Map<String,byte[]> result=new HashMap<>();try(Stream<Path> paths=Files.list(dir)){for(Path p:(Iterable<Path>)paths.filter(Files::isRegularFile)::iterator)result.put(p.getFileName().toString(),Files.readAllBytes(p));}return result;}
    public static void main(String[] args)throws Exception{Path dir=Path.of(System.getProperty("jaimecanopy.saveDir"));if(Boolean.getBoolean("backup.corrupt")){Path p=dir.resolve("pre-expansion-corrupt.save");Files.write(p,new byte[]{1,2,3});Files.setLastModifiedTime(p,java.nio.file.attribute.FileTime.fromMillis(System.currentTimeMillis()+10000));}ExpansionBackupMenuHeadlessSmoke a=new ExpansionBackupMenuHeadlessSmoke();AppSettings s=new AppSettings(true);s.setAudioRenderer(null);s.setFrameRate(60);a.setSettings(s);a.setShowSettings(false);a.start(JmeContext.Type.Headless);}
    public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int stage,frames;Map<String,byte[]> before;String mode=System.getProperty("backup.input","keyboard");protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        void key(int code)throws Exception{Method m=InputManager.class.getDeclaredMethod("onKeyEventQueued",KeyInputEvent.class);m.setAccessible(true);m.invoke(getInputManager(),new KeyInputEvent(code,' ',true,false));m.invoke(getInputManager(),new KeyInputEvent(code,' ',false,false));}
        public void update(float dt){try{if(++frames<20)return;MonkeyGame g=getStateManager().getState(MonkeyGame.class);Object hud=field(g,"hud");Node root=(Node)field(hud,"root");Path dir=Path.of(System.getProperty("jaimecanopy.saveDir"));
            if(stage==0){check((Boolean)field(g,"opening"),"title menu absent");before=files(dir);Button backup=find(root,"start-startExpansionBackup");check(backup!=null&&backup.isEnabled(),"expansion backup unavailable");if(mode.equals("button"))backup.click();else if(mode.equals("gamepad")){Joystick joy=(Joystick)Proxy.newProxyInstance(Joystick.class.getClassLoader(),new Class<?>[]{Joystick.class},(p,m,a)->{if(m.getName().equals("getJoyId"))return 7;if(m.getReturnType()==boolean.class)return false;if(m.getReturnType()==int.class)return 0;if(m.getReturnType()==float.class)return 0f;return null;});RawInputListener pad=(RawInputListener)field(g,"gamepad");for(String id:new String[]{JoystickButton.BUTTON_XBOX_DPAD_DOWN,JoystickButton.BUTTON_XBOX_DPAD_DOWN,JoystickButton.BUTTON_XBOX_A}){JoystickButton b=new DefaultJoystickButton(getInputManager(),joy,0,id,id);pad.onJoyButtonEvent(new JoyButtonEvent(b,true));pad.onJoyButtonEvent(new JoyButtonEvent(b,false));}}else{key(KeyInput.KEY_DOWN);key(KeyInput.KEY_DOWN);check((Integer)field(field(hud,"startMenu"),"selected")==4,"keyboard did not select backup");key(KeyInput.KEY_RETURN);}check((Boolean)field(g,"saveBusy"),"load did not begin");stage=1;
            }else if(stage==1&&!(Boolean)field(g,"saveBusy")){Map<String,byte[]> after=files(dir);check(before.keySet().equals(after.keySet()),"load changed file list");for(String name:before.keySet())check(Arrays.equals(before.get(name),after.get(name)),"load changed "+name);if(Boolean.getBoolean("backup.corrupt")){check((Boolean)field(g,"opening"),"corrupt backup left title");Label feedback=(Label)field(field(hud,"startMenu"),"feedback");check(feedback.getText().contains("Could not load"),"failure not shown");System.out.println("EXPANSION_BACKUP_CORRUPT_PASS menu retained, no fallback, files unchanged");}else{check(!(Boolean)field(g,"opening"),"valid backup stayed on title");check((Integer)field(g,"worldVersion")==9&&(Integer)field(g,"bananas")==17&&(Integer)field(g,"health")==73,"wrong backup loaded");Class<?> cell=Class.forName("com.mygame.terrain.Cell");Constructor<?> ctor=cell.getDeclaredConstructor(int.class,int.class,int.class);ctor.setAccessible(true);check(Integer.valueOf(6).equals(((Map<?,?>)field(g,"blocks")).get(ctor.newInstance(148,4,0))),"backup edit missing");System.out.println("EXPANSION_BACKUP_MENU_PASS input="+mode+" old world and files unchanged");}stage=2;getApplication().stop();}
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
