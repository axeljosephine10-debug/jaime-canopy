package com.mygame;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import com.jme3.scene.VertexBuffer;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.zip.CRC32;

/** Checks every mesh buffer across foliage variants, modes and chunk origins. */
public final class FoliageMeshMatrix {
    private static void integer(CRC32 c,int n){for(int i=0;i<4;i++)c.update(n >>> (8*i));}
    private static void add(CRC32 c,Geometry g){
        if(g==null){integer(c,-1);return;}Mesh mesh=g.getMesh();integer(c,mesh.getVertexCount());integer(c,mesh.getTriangleCount());
        for(VertexBuffer.Type t:new VertexBuffer.Type[]{VertexBuffer.Type.Position,VertexBuffer.Type.Normal,VertexBuffer.Type.TexCoord,VertexBuffer.Type.Tangent,VertexBuffer.Type.Color,VertexBuffer.Type.Index}){
            VertexBuffer vb=mesh.getBuffer(t);if(vb==null){integer(c,-1);continue;}integer(c,vb.isNormalized()?1:0);Buffer b=vb.getData();integer(c,b.limit());
            if(b instanceof FloatBuffer){FloatBuffer f=(FloatBuffer)b;for(int i=0;i<f.limit();i++)integer(c,Float.floatToIntBits(f.get(i)));}
            else if(b instanceof IntBuffer){IntBuffer n=(IntBuffer)b;for(int i=0;i<n.limit();i++)integer(c,n.get(i));}
            else if(b instanceof ByteBuffer){ByteBuffer n=(ByteBuffer)b;for(int i=0;i<n.limit();i++)c.update(n.get(i));}
            else throw new AssertionError("unexpected buffer "+b.getClass());
        }
    }
    public static void main(String[] args){
        DesktopAssetManager assets=new DesktopAssetManager(true);CRC32 crc=new CRC32();int cases=0;
        for(boolean rich:new boolean[]{false,true})for(boolean enhanced:new boolean[]{false,true})for(boolean photo:new boolean[]{false,true}){
            System.setProperty("jaimecanopy.richFoliage",Boolean.toString(rich));System.setProperty("jaimecanopy.enhancedFoliage",Boolean.toString(enhanced));System.setProperty("jaimecanopy.photoLeaves",Boolean.toString(photo));
            for(int variety=0;variety<3;variety++){FoliageDetails details=new FoliageDetails(assets,variety==1,variety==2);
                for(int[] offset:new int[][]{{0,0,0},{-32,16,-48},{48,-16,32}}){int ox=offset[0],oy=offset[1],oz=offset[2];
                    FoliageDetails.Surface surface=new FoliageDetails.Surface(){public boolean leaf(int x,int y,int z){return y==oy+8&&x>=ox+2&&x<ox+14&&z>=oz+2&&z<oz+14;}public boolean empty(int x,int y,int z){return !leaf(x,y,z);}};
                    add(crc,details.build(ox,oy,oz,16,surface));cases++;
                }
            }
        }
        System.out.printf("FOLIAGE_MATRIX cases=%d crc=%08x%n",cases,crc.getValue());
    }
}
