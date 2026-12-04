package com.mygame;
import com.jme3.asset.DesktopAssetManager;
import com.jme3.material.Material;
import com.jme3.scene.Node;
import java.lang.management.ManagementFactory;
public final class ChunkAllocationProfile {
 public static void main(String[] args) {
  DesktopAssetManager assets=new DesktopAssetManager(true);
  Material material=new Material(assets,"Common/MatDefs/Misc/Unshaded.j3md");
  VoxelChunks chunks=new VoxelChunks(assets,new Node(),new Material[]{material,material,material,material});
  for(int x=0;x<16;x++)for(int y=0;y<16;y++)for(int z=0;z<16;z++) {
   int dx=x-8,dy=y-8,dz=z-8;if(dx*dx+dy*dy+dz*dz<60)chunks.set(x,y,z,3);
  }
  chunks.rebuildAll();
  for(int i=0;i<20;i++){chunks.set(8,14,8,(i%2==0)?0:3);chunks.rebuildAround(8,14,8);}
  com.sun.management.ThreadMXBean bean=(com.sun.management.ThreadMXBean)ManagementFactory.getThreadMXBean();
  long thread=Thread.currentThread().getId(), allocated=bean.getThreadAllocatedBytes(thread), start=System.nanoTime();
  for(int i=0;i<60;i++){chunks.set(8,14,8,(i%2==0)?0:3);chunks.rebuildAround(8,14,8);}
  System.out.printf("CHUNK_PROFILE iterations=60 allocated_bytes=%d time_ms=%.2f%n",bean.getThreadAllocatedBytes(thread)-allocated,(System.nanoTime()-start)/1e6);
 }
}
