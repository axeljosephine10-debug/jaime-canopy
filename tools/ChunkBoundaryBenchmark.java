package com.mygame;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.material.Material;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.VertexBuffer;
import java.lang.management.ManagementFactory;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.zip.CRC32;

/** Synthetic three-axis chunk-corner edits, including a deterministic mesh checksum. */
public final class ChunkBoundaryBenchmark {
    private static void integer(CRC32 c,int n){for(int i=0;i<4;i++)c.update(n >>> (8*i));}
    private static long meshHash(Mesh mesh){CRC32 c=new CRC32();for(VertexBuffer.Type type:new VertexBuffer.Type[]{VertexBuffer.Type.Position,VertexBuffer.Type.Normal,VertexBuffer.Type.TexCoord,VertexBuffer.Type.Tangent,VertexBuffer.Type.Color,VertexBuffer.Type.Index}){
        VertexBuffer vb=mesh.getBuffer(type);if(vb==null){integer(c,-1);continue;}integer(c,vb.isNormalized()?1:0);Buffer b=vb.getData();integer(c,b.limit());
        if(b instanceof FloatBuffer){FloatBuffer f=(FloatBuffer)b;for(int i=0;i<f.limit();i++)integer(c,Float.floatToIntBits(f.get(i)));}
        else if(b instanceof IntBuffer){IntBuffer n=(IntBuffer)b;for(int i=0;i<n.limit();i++)integer(c,n.get(i));}
        else if(b instanceof ShortBuffer){ShortBuffer n=(ShortBuffer)b;for(int i=0;i<n.limit();i++)integer(c,n.get(i));}
        else if(b instanceof ByteBuffer){ByteBuffer n=(ByteBuffer)b;for(int i=0;i<n.limit();i++)c.update(n.get(i));}else throw new AssertionError("unexpected buffer "+b.getClass());
    }return c.getValue();}
    private static long sceneHash(Node root){List<String> items=new ArrayList<>();for(Spatial child:root.getChildren()){
        Node chunk=(Node)child;Vector3f p=chunk.getLocalTranslation();for(Spatial s:chunk.getChildren())if(s instanceof Geometry){Geometry g=(Geometry)s;items.add(p.x+","+p.y+","+p.z+":"+g.getName()+":"+meshHash(g.getMesh()));}}
        Collections.sort(items);CRC32 crc=new CRC32();for(String item:items){byte[] b=item.getBytes(java.nio.charset.StandardCharsets.UTF_8);crc.update(b,0,b.length);}return crc.getValue();}
    public static void main(String[] args){
        DesktopAssetManager assets=new DesktopAssetManager(true);Material material=new Material(assets,"Common/MatDefs/Misc/Unshaded.j3md");
        com.sun.management.ThreadMXBean bean=(com.sun.management.ThreadMXBean)ManagementFactory.getThreadMXBean();
        for(int origin:new int[]{0,-16})for(String kind:new String[]{"wood","leaves","mixed","partial"}){
            if(!System.getProperty("bench.fixture",kind).equals(kind))continue;
            Node root=new Node();VoxelChunks chunks=new VoxelChunks(assets,root,new Material[]{material,material,material,material});
            for(int x=-10;x<=10;x++)for(int y=-10;y<=10;y++)for(int z=-10;z<=10;z++)if(x*x+y*y+z*z<95){int type=kind.equals("wood")?1:kind.equals("leaves")?3:(x<0?1:3);
                if(kind.equals("partial")){int[] choices={1,3,5,7,8,9,10,13,14};type=choices[Math.floorMod(x*37+y*13+z*7,choices.length)];if(x==0&&y==0&&z==0)type=1;}
                chunks.set(origin+x,origin+y,origin+z,type);}
            chunks.rebuildAll();long initial=sceneHash(root);int type=kind.equals("wood")||kind.equals("partial")?1:3;chunks.set(origin,origin,origin,0);chunks.rebuildAround(origin,origin,origin);long removed=sceneHash(root);chunks.set(origin,origin,origin,type);chunks.rebuildAround(origin,origin,origin);
            if(initial!=sceneHash(root))throw new AssertionError("restored scene differs: "+kind+" origin="+origin);
            for(int i=0;i<Integer.getInteger("bench.boundaryWarmup",kind.equals("partial")?4:8);i++){chunks.set(origin,origin,origin,(i%2==0)?0:type);chunks.rebuildAround(origin,origin,origin);}
            long before=bean.getThreadAllocatedBytes(Thread.currentThread().getId());int count=Integer.getInteger("bench.boundaryCount",kind.equals("partial")?6:20);long[] times=new long[count];
            for(int i=0;i<count;i++){long start=System.nanoTime();chunks.set(origin,origin,origin,(i%2==0)?0:type);chunks.rebuildAround(origin,origin,origin);times[i]=System.nanoTime()-start;}
            long bytes=bean.getThreadAllocatedBytes(Thread.currentThread().getId())-before;Arrays.sort(times);
            System.out.printf("BOUNDARY_BENCH origin=%d %s initial=%08x removed=%08x median_ms=%.3f p95_ms=%.3f bytes_per_edit=%.0f%n",origin,kind,initial,removed,times[count/2]/1e6,times[(int)(count*.95)]/1e6,bytes/(double)count);
            chunks.clear();
        }
        for(int origin:new int[]{0,-16}){
            Node liveRoot=new Node(),freshRoot=new Node();
            VoxelChunks live=new VoxelChunks(assets,liveRoot,new Material[]{material,material,material,material});
            VoxelChunks fresh=new VoxelChunks(assets,freshRoot,new Material[]{material,material,material,material});
            live.set(origin-1,origin-1,origin-1,3);live.rebuildAll();
            live.set(origin,origin,origin,5);live.rebuildAround(origin,origin,origin);
            fresh.set(origin-1,origin-1,origin-1,3);fresh.set(origin,origin,origin,5);fresh.rebuildAll();
            if(sceneHash(liveRoot)!=sceneHash(freshRoot))throw new AssertionError("new neighbor differs at "+origin);
            live.set(origin,origin,origin,0);live.rebuildAround(origin,origin,origin);
            fresh.clear();fresh.set(origin-1,origin-1,origin-1,3);fresh.rebuildAll();
            if(sceneHash(liveRoot)!=sceneHash(freshRoot))throw new AssertionError("removed neighbor differs at "+origin);
            System.out.printf("BOUNDARY_DYNAMIC_PASS origin=%d new and removed neighbor%n",origin);
            live.clear();fresh.clear();
        }
    }
}
