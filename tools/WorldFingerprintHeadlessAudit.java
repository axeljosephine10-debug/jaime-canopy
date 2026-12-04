import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import java.lang.reflect.*;
import java.security.MessageDigest;
import java.util.*;

/** Stable digest of every voxel for comparing generator versions across builds. */
public class WorldFingerprintHeadlessAudit extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    public static void main(String[] args){WorldFingerprintHeadlessAudit a=new WorldFingerprintHeadlessAudit();AppSettings s=new AppSettings(true);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start(JmeContext.Type.Headless);}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int frames,index;final int[] versions={1,9,10,11};protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
        @SuppressWarnings("unchecked") public void update(float dt){try{if(++frames<10)return;MonkeyGame g=getStateManager().getState(MonkeyGame.class);Method reset=MonkeyGame.class.getDeclaredMethod("reset",int.class);reset.setAccessible(true);int version=versions[index++];reset.invoke(g,version);Map<Object,Integer> blocks=(Map<Object,Integer>)field(g,"blocks");long[] values=new long[blocks.size()];int i=0;Field fx=null,fy=null,fz=null;for(Map.Entry<Object,Integer> e:blocks.entrySet()){Object cell=e.getKey();if(fx==null){fx=cell.getClass().getDeclaredField("x");fy=cell.getClass().getDeclaredField("y");fz=cell.getClass().getDeclaredField("z");fx.setAccessible(true);fy.setAccessible(true);fz.setAccessible(true);}long x=fx.getInt(cell)+32768L,y=fy.getInt(cell)+32768L,z=fz.getInt(cell)+32768L;values[i++]=((x<<40)|(y<<24)|(z<<8)|e.getValue());}Arrays.sort(values);MessageDigest digest=MessageDigest.getInstance("SHA-256");for(long value:values)for(int shift=56;shift>=0;shift-=8)digest.update((byte)(value>>>shift));StringBuilder hex=new StringBuilder();for(byte b:digest.digest())hex.append(String.format(Locale.ROOT,"%02x",b&255));System.out.println("WORLD_FINGERPRINT version="+version+" blocks="+values.length+" sha256="+hex);if(index==versions.length){System.out.println("WORLD_FINGERPRINT_DONE");getApplication().stop();}
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
