import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;

/** Exercises actual mining and placement of both additional materials. */
public class MaterialHeadlessSmoke extends Main {
    static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static void check(boolean value,String reason){if(!value)throw new AssertionError(reason);}
    public static void main(String[] args){if(System.getProperty("jaimecanopy.saveDir")==null)System.setProperty("jaimecanopy.saveDir","/tmp/jaimecanopy-material-headless");MaterialHeadlessSmoke app=new MaterialHeadlessSmoke();AppSettings s=new AppSettings(true);s.setAudioRenderer(null);s.setFrameRate(60);app.setSettings(s);app.setShowSettings(false);app.start(JmeContext.Type.Headless);}
    @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int frames;protected void initialize(Application app){}protected void cleanup(Application app){}protected void onEnable(){}protected void onDisable(){}
        @SuppressWarnings("unchecked") public void update(float dt){try{if(++frames<10)return;
            MonkeyGame game=getStateManager().getState(MonkeyGame.class);
            for(String materialName:new String[]{"palePlanksMaterial","thatchMaterial"}){com.jme3.material.Material m=(com.jme3.material.Material)field(game,materialName);for(String map:new String[]{"BaseColorMap","NormalMap","RoughnessMap"}){com.jme3.texture.Texture t=m.getTextureParam(map).getTextureValue();check(((com.jme3.asset.TextureKey)t.getKey()).isGenerateMips(),"missing mipmaps "+map);if(!map.equals("BaseColorMap"))check(t.getImage().getColorSpace()==com.jme3.texture.image.ColorSpace.Linear,"nonlinear data map "+map);}}
            Vector3f p=(Vector3f)field(game,"pos");p.set(100,20,100.25f);getCamera().setLocation(p.add(0,1.65f,0));getCamera().lookAtDirection(Vector3f.UNIT_X,Vector3f.UNIT_Y);
            Class<?> cell=Class.forName("com.mygame.terrain.Cell");Constructor<?> constructor=cell.getDeclaredConstructor(int.class,int.class,int.class);constructor.setAccessible(true);
            Object front=constructor.newInstance(204,43,200),behind=constructor.newInstance(205,43,200);Map<Object,Integer> blocks=(Map<Object,Integer>)field(game,"blocks");blocks.put(behind,1);
            Object chunks=field(game,"voxelChunks");Method set=chunks.getClass().getDeclaredMethod("set",int.class,int.class,int.class,int.class);set.setAccessible(true);set.invoke(chunks,205,43,200,1);
            for(int[] item:new int[][]{{2,5},{4,6},{11,7},{12,8},{13,7},{14,8}}){
                blocks.put(front,item[0]);set.invoke(chunks,204,43,200,item[0]);game.onAction(item[1]==5?"five":item[1]==6?"six":item[1]==7?"seven":"eight",true,0);if(item[0]>=13)game.onAction("shape",true,0);MiningSmokeSupport.mine(game);
                String count=item[0]==2?"paleLogs":item[0]==4?"warmLeaves":item[0]==11||item[0]==13?"palePlanks":"thatch";check((Integer)field(game,count)==1,"wrong collected inventory for "+item[0]);check(!blocks.containsKey(front),"voxel not removed");
                game.onAction("place",true,0);check((Integer)field(game,count)==0,"material not spent");check(Integer.valueOf(item[0]).equals(blocks.get(front)),"wrong replacement material");
                blocks.remove(front);set.invoke(chunks,204,43,200,0);if(item[0]>=13)game.onAction("shape",true,0);
            }
            System.out.println("MATERIAL_HEADLESS_PASS six material types and shapes mined, collected, placed and spent");getApplication().stop();
        }catch(Throwable e){e.printStackTrace();System.exit(2);}}
    });}
}
