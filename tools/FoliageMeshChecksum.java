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

/** Checks every mesh buffer of a deterministic representative foliage fixture. */
public final class FoliageMeshChecksum {
    private static void integer(CRC32 c,int n){for(int i=0;i<4;i++)c.update(n >>> (8*i));}
    public static void main(String[] args){
        FoliageDetails details=new FoliageDetails(new DesktopAssetManager(true));
        FoliageDetails.Surface surface=new FoliageDetails.Surface(){public boolean leaf(int x,int y,int z){return y==8&&x>=2&&x<14&&z>=2&&z<14;}public boolean empty(int x,int y,int z){return !leaf(x,y,z);}};
        Geometry geometry=details.build(0,0,0,16,surface);if(geometry==null)throw new AssertionError("missing foliage");Mesh mesh=geometry.getMesh();CRC32 crc=new CRC32();
        for(VertexBuffer.Type type:new VertexBuffer.Type[]{VertexBuffer.Type.Position,VertexBuffer.Type.Normal,VertexBuffer.Type.TexCoord,VertexBuffer.Type.Tangent,VertexBuffer.Type.Color,VertexBuffer.Type.Index}){
            Buffer b=mesh.getBuffer(type).getData();integer(crc,b.limit());if(b instanceof FloatBuffer){FloatBuffer f=(FloatBuffer)b;for(int i=0;i<f.limit();i++)integer(crc,Float.floatToIntBits(f.get(i)));}else if(b instanceof IntBuffer){IntBuffer n=(IntBuffer)b;for(int i=0;i<n.limit();i++)integer(crc,n.get(i));}else if(b instanceof ByteBuffer){ByteBuffer n=(ByteBuffer)b;for(int i=0;i<n.limit();i++)crc.update(n.get(i));}else throw new AssertionError("unexpected buffer "+b.getClass());
        }
        System.out.printf("FOLIAGE_CHECKSUM crc=%08x vertices=%d triangles=%d%n",crc.getValue(),mesh.getVertexCount(),mesh.getTriangleCount());
    }
}
