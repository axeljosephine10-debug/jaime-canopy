package com.mygame;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.material.Material;
import com.jme3.scene.Geometry;
import com.jme3.math.Vector3f;
import com.jme3.scene.Mesh;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.VertexBuffer;
import com.jme3.scene.mesh.IndexBuffer;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Counts geometric segment incidence after resolving collinear T-junctions. */
public final class BevelChunkShapesSegments {
    private static final class Point implements Comparable<Point> {
        final long x,y,z;
        Point(FloatBuffer b,int i,Vector3f o,int base){x=Math.round((b.get(i*3)+o.x-base*.5f)*10000);y=Math.round((b.get(i*3+1)+o.y-base*.5f)*10000);z=Math.round((b.get(i*3+2)+o.z-base*.5f)*10000);}
        public int compareTo(Point p){int c=Long.compare(x,p.x);if(c!=0)return c;c=Long.compare(y,p.y);return c!=0?c:Long.compare(z,p.z);}
        @Override public boolean equals(Object o){return o instanceof Point && compareTo((Point)o)==0;}
        @Override public int hashCode(){return java.util.Objects.hash(x,y,z);}
        long distance(Point p){long a=x-p.x,b=y-p.y,c=z-p.z;return a*a+b*b+c*c;}
        boolean between(Point a,Point b){long dx=b.x-a.x,dy=b.y-a.y,dz=b.z-a.z,px=x-a.x,py=y-a.y,pz=z-a.z;if(py*dz-pz*dy!=0||pz*dx-px*dz!=0||px*dy-py*dx!=0)return false;long dot=px*dx+py*dy+pz*dz;return dot>=0 && dot<=dx*dx+dy*dy+dz*dz;}
        public String toString(){return x+","+y+","+z;}
    }
    private static boolean at(int mask,int x,int y,int z){return x>=0&&x<2&&y>=0&&y<2&&z>=0&&z<2&&(mask&(1<<(x+2*y+4*z)))!=0;}
    private static boolean connected(int mask){int done=0,front=Integer.lowestOneBit(mask);while(front!=0){int i=Integer.numberOfTrailingZeros(front);front&=front-1;if((done&(1<<i))!=0)continue;done|=1<<i;int x=i&1,y=(i>>1)&1,z=(i>>2)&1;for(int a=0;a<3;a++)for(int s=-1;s<=1;s+=2){int xx=x+(a==0?s:0),yy=y+(a==1?s:0),zz=z+(a==2?s:0);if(at(mask,xx,yy,zz))front|=1<<(xx+2*yy+4*zz);}}return done==mask;}
    public static void main(String[] args){System.setProperty("jaimecanopy.bevel","false");
        DesktopAssetManager assets=new DesktopAssetManager(true);Material material=new Material(assets,"Common/MatDefs/Misc/Unshaded.j3md");int tested=0,bad=0,open=0,overlap=0;
        int base=Integer.getInteger("bevel.base",0);
        for(int mask=1;mask<256;mask++){
            if(!connected(mask))continue;final int shape=mask;Node root=new Node();VoxelChunks chunks=new VoxelChunks(assets,root,new Material[]{material,material,material,material});
            for(int z=0;z<2;z++)for(int y=0;y<2;y++)for(int x=0;x<2;x++)if(at(mask,x,y,z))chunks.set(base+x,base+y,base+z,Math.floorMod(x+3*y+7*z,10)+1);
            chunks.rebuildAll();
            for(Spatial spatial:root.getChildren()){
                Node chunk=(Node)spatial;Vector3f offset=chunk.getLocalTranslation();int ox=Math.round((offset.x-.25f)*2),oy=Math.round((offset.y-.25f)*2),oz=Math.round((offset.z-.25f)*2);
                if(!Boolean.getBoolean("bevel.baseline"))WoodBevel.apply(chunk,ox,oy,oz,16,(x,y,z)->at(shape,x-base,y-base,z-base)?Math.floorMod((x-base)+3*(y-base)+7*(z-base),10)+1:0);
            }
            List<Point[]> raw=new ArrayList<>();Set<Point> vertices=new HashSet<>();
            for(Spatial spatial:root.getChildren()){Node chunk=(Node)spatial;Vector3f offset=chunk.getLocalTranslation();for(Spatial child:chunk.getChildren())if(child instanceof Geometry && !child.getName().equals("foliage-details")){Mesh mesh=((Geometry)child).getMesh();FloatBuffer p=mesh.getFloatBuffer(VertexBuffer.Type.Position);IndexBuffer idx=mesh.getIndicesAsList();for(int i=0;i<idx.size();i+=3){Point p0=new Point(p,idx.get(i),offset,base),p1=new Point(p,idx.get(i+1),offset,base),p2=new Point(p,idx.get(i+2),offset,base);long ux=p1.x-p0.x,uy=p1.y-p0.y,uz=p1.z-p0.z,vx=p2.x-p0.x,vy=p2.y-p0.y,vz=p2.z-p0.z;if(uy*vz-uz*vy==0 && uz*vx-ux*vz==0 && ux*vy-uy*vx==0)continue;Point[] tri={p0,p1,p2};for(int e=0;e<3;e++){Point a=tri[e],b=tri[(e+1)%3];if(a.equals(b))continue;vertices.add(a);vertices.add(b);raw.add(new Point[]{a,b});}}}}
            Map<String,Integer> segments=new HashMap<>();
            for(Point[] edge:raw){Point a=edge[0],b=edge[1];List<Point> on=new ArrayList<>();for(Point p:vertices)if(p.between(a,b))on.add(p);on.sort(Comparator.comparingLong(a::distance));for(int i=1;i<on.size();i++){Point u=on.get(i-1),v=on.get(i);String key=u.compareTo(v)<0?u+"/"+v:v+"/"+u;segments.merge(key,1,Integer::sum);}}
            int irregular=0;for(int n:segments.values())if(n!=2){irregular++;if(n==1)open++;else overlap++;}if(irregular>0){if(bad<12)System.out.println("mask="+mask+" irregular="+irregular);bad++;}tested++;
        }
        System.out.println("BEVEL_CHUNK_SHAPES tested="+tested+" failing="+bad+" open="+open+" overlap="+overlap);
    }
}
