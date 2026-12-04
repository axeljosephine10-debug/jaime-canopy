package com.mygame;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.material.Material;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import com.jme3.scene.VertexBuffer;
import java.lang.management.ManagementFactory;
import java.nio.Buffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.Arrays;
import java.util.zip.CRC32;

/** Fixed-input decorative-vine rebuild cost and mesh checksum, without rendering. */
public final class CanopyVinesBenchmark {
    private static void integer(CRC32 crc,int n){for(int i=0;i<4;i++)crc.update(n >>> (i*8));}
    private static long checksum(Mesh mesh){CRC32 crc=new CRC32();for(VertexBuffer.Type type:new VertexBuffer.Type[]{VertexBuffer.Type.Position,VertexBuffer.Type.Normal,VertexBuffer.Type.TexCoord,VertexBuffer.Type.Tangent,VertexBuffer.Type.Index}){
        Buffer b=mesh.getBuffer(type).getData();integer(crc,b.limit());if(b instanceof FloatBuffer){FloatBuffer f=(FloatBuffer)b;for(int i=0;i<f.limit();i++)integer(crc,Float.floatToIntBits(f.get(i)));}else{IntBuffer n=(IntBuffer)b;for(int i=0;i<n.limit();i++)integer(crc,n.get(i));}}
        return crc.getValue();}
    public static void main(String[] args){
        Material material=new Material(new DesktopAssetManager(true),"Common/MatDefs/Misc/Unshaded.j3md");CanopyVines vines=new CanopyVines(material);
        FoliageDetails.Surface surface=new FoliageDetails.Surface(){public boolean leaf(int x,int y,int z){return y%4==0;}public boolean empty(int x,int y,int z){return true;}};
        Geometry geometry=vines.build(0,0,0,16,surface);if(geometry==null)throw new AssertionError("fixture has no vines");long hash=checksum(geometry.getMesh());
        for(int i=0;i<500;i++)vines.build(0,0,0,16,surface);
        com.sun.management.ThreadMXBean bean=(com.sun.management.ThreadMXBean)ManagementFactory.getThreadMXBean();long thread=Thread.currentThread().getId();long before=bean.getThreadAllocatedBytes(thread);int count=1200;long[] times=new long[count];
        for(int i=0;i<count;i++){long start=System.nanoTime();vines.build(0,0,0,16,surface);times[i]=System.nanoTime()-start;}
        long bytes=bean.getThreadAllocatedBytes(thread)-before;Arrays.sort(times);
        System.out.printf("VINES_BENCH crc=%08x vertices=%d triangles=%d median_us=%.2f p95_us=%.2f bytes_per_build=%.1f%n",hash,geometry.getMesh().getVertexCount(),geometry.getMesh().getTriangleCount(),times[count/2]/1000.0,times[(int)(count*.95)]/1000.0,bytes/(double)count);
    }
}
