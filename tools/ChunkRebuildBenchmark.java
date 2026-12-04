package com.mygame;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.material.Material;
import com.jme3.scene.Node;
import java.lang.management.ManagementFactory;
import java.util.Arrays;

/** Synthetic edit timing for wood, foliage and mixed chunks; excludes rendering. */
public final class ChunkRebuildBenchmark {
    public static void main(String[] args) {
        DesktopAssetManager assets = new DesktopAssetManager(true);
        Material material = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        com.sun.management.ThreadMXBean bean = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        for (String fixture : new String[] { "wood", "leaves", "mixed" }) {
            VoxelChunks chunks = new VoxelChunks(assets, new Node(), new Material[] { material, material, material, material });
            for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) {
                int dx=x-8,dy=y-8,dz=z-8;
                if (dx*dx+dy*dy+dz*dz < 60) chunks.set(x,y,z,fixture.equals("wood") ? 1 : fixture.equals("leaves") ? 3 : (x<8 ? 1 : 3));
            }
            chunks.rebuildAll();
            int warmup = Integer.getInteger("bench.warmup", 60), count = Integer.getInteger("bench.count", 120);
            for (int i=0;i<warmup;i++) {chunks.set(8,14,8,(i%2==0)?0:fixture.equals("wood")?1:3);chunks.rebuildAround(8,14,8);}
            long thread=Thread.currentThread().getId(), allocated=bean.getThreadAllocatedBytes(thread);
            long[] times=new long[count];
            for(int i=0;i<times.length;i++){long start=System.nanoTime();chunks.set(8,14,8,(i%2==0)?0:fixture.equals("wood")?1:3);chunks.rebuildAround(8,14,8);times[i]=System.nanoTime()-start;}
            long bytes=bean.getThreadAllocatedBytes(thread)-allocated;Arrays.sort(times);
            System.out.printf("CHUNK_REBUILD %s median_ms=%.3f p95_ms=%.3f allocated_bytes=%d%n",fixture,times[count/2]/1e6,times[(int)(count*.95)]/1e6,bytes);
        }
    }
}
