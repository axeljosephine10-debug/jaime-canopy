import com.mygame.Main;
import com.mygame.MonkeyGame;
import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.collision.CollisionResults;
import com.jme3.math.Ray;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.VertexBuffer;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import java.lang.reflect.*;
import java.nio.FloatBuffer;
import java.util.Locale;

/** Samples voxel occlusion of bird positions from several reachable landmark viewpoints. */
public class BirdVisibilityHeadlessAudit extends Main {
 static Object field(Object o,String n)throws Exception{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
 public static void main(String[] args){BirdVisibilityHeadlessAudit a=new BirdVisibilityHeadlessAudit();AppSettings s=new AppSettings(true);s.setAudioRenderer(null);a.setSettings(s);a.setShowSettings(false);a.start(JmeContext.Type.Headless);}
 @Override public void simpleInitApp(){super.simpleInitApp();getStateManager().attach(new BaseAppState(){int frames;protected void initialize(Application a){}protected void cleanup(Application a){}protected void onEnable(){}protected void onDisable(){}
 public void update(float dt){try{if(++frames<30)return;MonkeyGame g=getStateManager().getState(MonkeyGame.class);Node world=(Node)field(g,"world");world.updateGeometricState();Object birds=field(field(g,"skyState"),"birds");Method update=birds.getClass().getDeclaredMethod("update",float.class);update.setAccessible(true);Geometry geom=(Geometry)getRootNode().getChild("flying-birds");FloatBuffer data=(FloatBuffer)geom.getMesh().getBuffer(VertexBuffer.Type.Position).getData();Vector3f[] eyes={new Vector3f(7.5f,15.68f,.5f),new Vector3f(22.5f,15.66f,6.5f),new Vector3f(-69.3f,25.66f,2.7f),new Vector3f(82.5f,15.66f,6.5f),new Vector3f(7.2f,15.66f,74.2f)};
 for(Vector3f eye:eyes){int clear=0;float closest=Float.POSITIVE_INFINITY;for(int sample=0;sample<12;sample++){update.invoke(birds,.5f);for(int bird=0;bird<15;bird++){int j=bird*18;Vector3f target=new Vector3f((data.get(j)+data.get(j+6))*.5f,(data.get(j+1)+data.get(j+7))*.5f,(data.get(j+2)+data.get(j+8))*.5f);Vector3f d=target.subtract(eye);float distance=d.length();if(distance>50)continue;CollisionResults hits=new CollisionResults();world.collideWith(new Ray(eye,d.normalize()),hits);if(hits.size()==0||hits.getClosestCollision().getDistance()>distance-.1f){clear++;closest=Math.min(closest,distance);}}}System.out.printf(Locale.ROOT,"BIRD_VISIBILITY eye=%s visible_samples=%d closest_m=%.1f%n",eye,clear,closest);}
 Method solid=MonkeyGame.class.getDeclaredMethod("isSolidAt",Vector3f.class);solid.setAccessible(true);
 for(int flock=0;flock<5;flock++){int inside=0,total=0;for(int sample=0;sample<60;sample++){update.invoke(birds,.5f);for(int bird=0;bird<3;bird++){int j=(flock*3+bird)*18;Vector3f p=new Vector3f((data.get(j)+data.get(j+6))*.5f,(data.get(j+1)+data.get(j+7))*.5f,(data.get(j+2)+data.get(j+8))*.5f);if((Boolean)solid.invoke(g,p))inside++;total++;}}System.out.println("BIRD_OCCLUSION flock="+flock+" inside="+inside+"/"+total);}
 Field centersField=birds.getClass().getDeclaredField("CENTERS");centersField.setAccessible(true);float[][] centers=(float[][])centersField.get(null);Field clock=birds.getClass().getDeclaredField("time");clock.setAccessible(true);
 for(int flock:new int[]{0,1,2,3,4}){float original=centers[flock][1];for(float y:new float[]{original,original+2,original+4,original+6}){centers[flock][1]=y;clock.setFloat(birds,0);int inside=0;for(int sample=0;sample<120;sample++){update.invoke(birds,.5f);for(int bird=0;bird<3;bird++){int j=(flock*3+bird)*18;boolean blocked=false;for(int vertex=0;vertex<6;vertex++){int k=j+vertex*3;Vector3f p=new Vector3f(data.get(k),data.get(k+1),data.get(k+2));if((Boolean)solid.invoke(g,p))blocked=true;}if(blocked)inside++;}}System.out.println("BIRD_HEIGHT flock="+flock+" y="+y+" inside="+inside+"/360");}centers[flock][1]=original;}
 for(int flock:new int[]{0,1,3,4}){float ox=centers[flock][0],oz=centers[flock][2];int best=999;float bx=0,bz=0;for(int dx:new int[]{0,-2,2,-4,4})for(int dz:new int[]{0,-2,2,-4,4}){centers[flock][0]=ox+dx;centers[flock][2]=oz+dz;clock.setFloat(birds,0);int inside=0;for(int sample=0;sample<120;sample++){update.invoke(birds,.5f);for(int bird=0;bird<3;bird++){int j=(flock*3+bird)*18;boolean blocked=false;for(int vertex=0;vertex<6;vertex++){int k=j+vertex*3;Vector3f p=new Vector3f(data.get(k),data.get(k+1),data.get(k+2));if((Boolean)solid.invoke(g,p))blocked=true;}if(blocked)inside++;}}if(inside<best){best=inside;bx=dx;bz=dz;}}System.out.println("BIRD_SHIFT flock="+flock+" dx="+bx+" dz="+bz+" blocked="+best+"/360");centers[flock][0]=ox;centers[flock][2]=oz;}
 System.out.println("BIRD_VISIBILITY_AUDIT_DONE");getApplication().stop();
 }catch(Throwable e){e.printStackTrace();System.exit(2);}}
 });}
}
