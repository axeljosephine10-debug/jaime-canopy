package com.mygame;

import com.jme3.asset.AssetInfo;
import com.jme3.asset.AssetKey;
import com.jme3.asset.AssetManager;
import com.jme3.asset.TextureKey;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.math.ColorRGBA;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import com.jme3.scene.VertexBuffer;
import com.jme3.texture.Texture;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Sparse geometric leaf rosettes attached to editable leaf voxels and batched per chunk.
 */
final class TropicalSprays {
    private static final float SCALE = 6f;
    private final float[] source;
    private final int[] sourceIndices;
    private final Material material;

    TropicalSprays(AssetManager assets) {
        AssetInfo asset = assets.locateAsset(new AssetKey<>("Models/Foliage/pachira-spray.bin"));
        if (asset == null) throw new IllegalStateException("Missing tropical foliage geometry");
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(asset.openStream()))) {
            if (in.readInt() != 0x54535031) throw new IOException("Invalid foliage geometry");
            int vertexCount = in.readInt(), indexCount = in.readInt();
            if (vertexCount != 338 || indexCount != 1557)
                throw new IOException("Unexpected foliage geometry");
            source = new float[vertexCount * 12];
            for (int i = 0; i < source.length; i++) source[i] = in.readFloat();
            sourceIndices = new int[indexCount];
            for (int i = 0; i < indexCount; i++) {
                sourceIndices[i] = in.readInt();
                if (sourceIndices[i] < 0 || sourceIndices[i] >= vertexCount)
                    throw new IOException("Invalid foliage index");
            }
        } catch (IOException error) {
            throw new IllegalStateException("Could not load tropical foliage geometry", error);
        }
        material = new Material(assets, "Common/MatDefs/Light/PBRLighting.j3md");
        material.setTexture("BaseColorMap", texture(assets, "Textures/Pachira/color-alpha.png", false));
        material.setTexture("NormalMap", texture(assets, "Textures/Pachira/normal.jpg", true));
        material.setTexture("MetallicRoughnessMap", texture(assets, "Textures/Pachira/arm.jpg", true));
        material.setColor("BaseColor", ColorRGBA.White);
        material.setFloat("Metallic", 0f);
        material.setFloat("Roughness", .9f);
        material.setFloat("NormalType", 1f);
        material.setFloat("NormalScale", .6f);
        material.setFloat("AlphaDiscardThreshold", .45f);
        material.getAdditionalRenderState().setFaceCullMode(RenderState.FaceCullMode.Off);
    }

    private static Texture texture(AssetManager assets, String path, boolean linear) {
        // The source UVs are glTF coordinates; the glTF importer loads maps without vertical flipping.
        TextureKey key = new TextureKey(path, false);
        key.setGenerateMips(true);
        Texture result = assets.loadTexture(key);
        result.setMinFilter(Texture.MinFilter.Trilinear);
        if (linear) result.getImage().setColorSpace(com.jme3.texture.image.ColorSpace.Linear);
        return result;
    }

    /**
     * Build only from exposed supporting leaves; all positions are chunk-local.
     */
    Geometry build(int originX, int originY, int originZ, int size, FoliageDetails.Surface surface) {
        List<int[]> placements = new ArrayList<>();
        for (int x = 0; x < size; x++) for (int y = 0; y < size; y++) for (int z = 0; z < size; z++) {
            int wx = originX + x, wy = originY + y, wz = originZ + z;
            int hash = wx * 73856093 ^ wy * 19349663 ^ wz * 83492791;
            hash ^= hash >>> 13;
            if (Math.floorMod(hash, 101) != 0 || !surface.leaf(wx, wy, wz)) continue;
            int dx = 0, dy = 0, dz = 0;
            if (surface.empty(wx, wy - 1, wz)) dy = -1;
            else if (surface.empty(wx + 1, wy, wz)) dx = 1;
            else if (surface.empty(wx - 1, wy, wz)) dx = -1;
            else if (surface.empty(wx, wy, wz + 1)) dz = 1;
            else if (surface.empty(wx, wy, wz - 1)) dz = -1;
            else if (surface.empty(wx, wy + 1, wz)) dy = 1;
            else continue;
            placements.add(new int[] { x, y, z, dx, dy, dz, hash });
        }
        if (placements.isEmpty()) return null;
        int vertexCount = source.length / 12;
        float[] positions = new float[placements.size() * vertexCount * 3];
        float[] normals = new float[positions.length];
        float[] tangents = new float[placements.size() * vertexCount * 4];
        float[] uvs = new float[placements.size() * vertexCount * 2];
        int[] indices = new int[placements.size() * sourceIndices.length];
        for (int n = 0; n < placements.size(); n++) {
            int[] p = placements.get(n);
            float angle = Math.floorMod(p[6] >>> 8, 360) * (float) Math.PI / 180f;
            float cos = (float) Math.cos(angle), sin = (float) Math.sin(angle);
            float flip = p[4] < 0 ? -1f : 1f;
            float cx = p[0] * VoxelScale.SIZE + p[3] * .45f;
            float cy = p[1] * VoxelScale.SIZE + p[4] * .45f;
            float cz = p[2] * VoxelScale.SIZE + p[5] * .45f;
            for (int v = 0; v < vertexCount; v++) {
                int s = v * 12, i = n * vertexCount + v;
                positions[i * 3] = cx + SCALE * (source[s] * cos + source[s + 2] * flip * sin);
                positions[i * 3 + 1] = cy + SCALE * source[s + 1] * flip;
                positions[i * 3 + 2] = cz + SCALE * (-source[s] * sin + source[s + 2] * flip * cos);
                normals[i * 3] = source[s + 3] * cos + source[s + 5] * flip * sin;
                normals[i * 3 + 1] = source[s + 4] * flip;
                normals[i * 3 + 2] = -source[s + 3] * sin + source[s + 5] * flip * cos;
                tangents[i * 4] = source[s + 6] * cos + source[s + 8] * flip * sin;
                tangents[i * 4 + 1] = source[s + 7] * flip;
                tangents[i * 4 + 2] = -source[s + 6] * sin + source[s + 8] * flip * cos;
                tangents[i * 4 + 3] = source[s + 9];
                uvs[i * 2] = source[s + 10];
                uvs[i * 2 + 1] = source[s + 11];
            }
            for (int i = 0; i < sourceIndices.length; i++)
                indices[n * sourceIndices.length + i] = n * vertexCount + sourceIndices[i];
        }
        Mesh mesh = new Mesh();
        mesh.setBuffer(VertexBuffer.Type.Position, 3, positions);
        mesh.setBuffer(VertexBuffer.Type.Normal, 3, normals);
        mesh.setBuffer(VertexBuffer.Type.Tangent, 4, tangents);
        mesh.setBuffer(VertexBuffer.Type.TexCoord, 2, uvs);
        mesh.setBuffer(VertexBuffer.Type.Index, 3, indices);
        mesh.updateBound();
        Geometry geometry = new Geometry("tropical-sprays", mesh);
        geometry.setMaterial(material);
        geometry.setShadowMode(RenderQueue.ShadowMode.Off);
        return geometry;
    }
}
