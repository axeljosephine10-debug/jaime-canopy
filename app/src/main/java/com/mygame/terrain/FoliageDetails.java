package com.mygame.terrain;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.math.ColorRGBA;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import com.jme3.scene.VertexBuffer;
import java.util.Arrays;

/**
 * Builds sparse cutout leaf clusters from exposed editable blocks, batched per chunk.
 */
final class FoliageDetails {
    interface Surface {
        boolean leaf(int x, int y, int z);

        boolean empty(int x, int y, int z);
    }

    private final Material material;
    private final boolean tropical;
    private final boolean mipmaps = Boolean
            .parseBoolean(System.getProperty("jaimecanopy.leafMipmaps", "true"));
    private final boolean rich = Boolean.parseBoolean(System.getProperty("jaimecanopy.richFoliage", "true"));
    private final boolean enhanced = Boolean
            .parseBoolean(System.getProperty("jaimecanopy.enhancedFoliage", "true"));
    private final boolean photo = enhanced
            && Boolean.parseBoolean(System.getProperty("jaimecanopy.photoLeaves", "true"));

    FoliageDetails(AssetManager assets) {
        this(assets, false);
    }

    FoliageDetails(AssetManager assets, boolean warm) {
        this(assets, warm, false);
    }

    FoliageDetails(AssetManager assets, boolean warm, boolean tropical) {
        this.tropical = tropical && photo;
        material = new Material(assets, "Common/MatDefs/Light/PBRLighting.j3md");
        material.setTexture("BaseColorMap", texture(assets,
                this.tropical ? "Textures/Pachira/color-alpha.png"
                              : photo ? "Textures/LeafSet005/color-alpha.png" : "Textures/leaf-cluster.png"));
        if (photo) {
            com.jme3.texture.Texture normal = texture(assets,
                    this.tropical ? "Textures/Pachira/normal.jpg"
                                  : "Textures/LeafSet005/LeafSet005_2K-JPG_NormalGL.jpg");
            normal.getImage().setColorSpace(com.jme3.texture.image.ColorSpace.Linear);
            material.setTexture("NormalMap", normal);
            material.setFloat("NormalType", 1f);
            material.setFloat("NormalScale", .6f);
            com.jme3.texture.Texture rough = texture(assets,
                    this.tropical ? "Textures/Pachira/roughness.jpg"
                                  : "Textures/LeafSet005/LeafSet005_2K-JPG_Roughness.jpg");
            rough.getImage().setColorSpace(com.jme3.texture.image.ColorSpace.Linear);
            material.setTexture("RoughnessMap", rough);
        }
        material.setColor("BaseColor", ColorRGBA.White);
        material.setBoolean("UseVertexColor", rich);
        material.setFloat("Metallic", 0f);
        material.setFloat("Roughness", .9f);
        material.setFloat("AlphaDiscardThreshold", .45f);
        if (this.tropical) material.setVector3("HSVOffset", new com.jme3.math.Vector3f(0, 0, .18f));
        else if (warm) material.setVector3("HSVOffset", new com.jme3.math.Vector3f(-.12f, .02f, 0));
        material.getAdditionalRenderState().setFaceCullMode(RenderState.FaceCullMode.Off);
    }

    private com.jme3.texture.Texture texture(AssetManager assets, String path) {
        if (!mipmaps && !tropical) return assets.loadTexture(path);
        com.jme3.asset.TextureKey key = new com.jme3.asset.TextureKey(path, !tropical);
        key.setGenerateMips(mipmaps);
        com.jme3.texture.Texture texture = assets.loadTexture(key);
        if (mipmaps) texture.setMinFilter(com.jme3.texture.Texture.MinFilter.Trilinear);
        texture.setMagFilter(com.jme3.texture.Texture.MagFilter.Bilinear);
        return texture;
    }

    Geometry build(int originX, int originY, int originZ, int size, Surface surface) {
        FloatList positions = new FloatList(), normals = new FloatList(), uvs = new FloatList(),
                tangents = new FloatList();
        IntList indices = new IntList();
        ByteList colors = new ByteList();
        for (int x = 0; x < size; x++) for (int y = 0; y < size; y++) for (int z = 0; z < size; z++) {
            int wx = originX + x, wy = originY + y, wz = originZ + z;
            int hash = wx * 73856093 ^ wy * 19349663 ^ wz * 83492791;
            if (!surface.leaf(wx, wy, wz)) continue;
            float rotation = (Math.floorMod(hash >>> 3, 32) / 32f) * (float) Math.PI;
            // Sparse hanging sprays soften the underside as well as the top of a crown.
            // They are generated from the supporting voxel and disappear when it is removed.
            if (Math.floorMod(hash, enhanced ? 9 : 13) == 0 && surface.empty(wx, wy - 1, wz)) {
                float drop = .45f + Math.floorMod(hash >>> 8, 4) * .08f;
                // Chunk nodes are already offset by half a voxel.
                float cx = x * VoxelScale.SIZE;
                float cz = z * VoxelScale.SIZE;
                float base = (y - .5f) * VoxelScale.SIZE - drop;
                detail(cx, base, cz, rotation, true, hash, positions, normals, uvs, tangents, colors,
                        indices);
                detail(cx, base, cz, rotation + (float) Math.PI / 2f, true, hash, positions, normals, uvs,
                        tangents, colors, indices);
            }
            if (Math.floorMod(hash, enhanced ? (rich ? 2 : 3) : 4) != 0) continue;
            int dx = 0, dz = 0;
            if (surface.empty(wx + 1, wy, wz)) dx = 1;
            else if (surface.empty(wx - 1, wy, wz)) dx = -1;
            else if (surface.empty(wx, wy, wz + 1)) dz = 1;
            else if (surface.empty(wx, wy, wz - 1)) dz = -1;
            else if (!surface.empty(wx, wy + 1, wz)) continue;
            float cx = x * VoxelScale.SIZE + dx * .25f;
            float cz = z * VoxelScale.SIZE + dz * .25f;
            float base = (y - .35f) * VoxelScale.SIZE;
            detail(cx, base, cz, rotation, false, hash, positions, normals, uvs, tangents, colors, indices);
            detail(cx, base, cz, rotation + (float) Math.PI / 2f, false, hash, positions, normals, uvs,
                    tangents, colors, indices);
        }
        if (indices.size == 0) return null;
        Mesh mesh = new Mesh();
        mesh.setBuffer(VertexBuffer.Type.Position, 3, positions.toArray());
        mesh.setBuffer(VertexBuffer.Type.Normal, 3, normals.toArray());
        mesh.setBuffer(VertexBuffer.Type.TexCoord, 2, uvs.toArray());
        if (photo && enhanced) mesh.setBuffer(VertexBuffer.Type.Tangent, 4, tangents.toArray());
        if (rich) {
            java.nio.ByteBuffer packed = com.jme3.util.BufferUtils.createByteBuffer(colors.size);
            packed.put(colors.data, 0, colors.size);
            packed.flip();
            mesh.setBuffer(VertexBuffer.Type.Color, 4, packed);
            mesh.getBuffer(VertexBuffer.Type.Color).setNormalized(true);
        }
        mesh.setBuffer(VertexBuffer.Type.Index, 3, indices.toArray());
        mesh.updateBound();
        Geometry geometry = new Geometry("foliage-details", mesh);
        geometry.setMaterial(material);
        geometry.setShadowMode(com.jme3.renderer.queue.RenderQueue.ShadowMode.Off);
        return geometry;
    }

    private void detail(float x, float y, float z, float angle, boolean hanging, int hash,
            FloatList positions, FloatList normals, FloatList uvs, FloatList tangents, ByteList colors,
            IntList indices) {
        if (!enhanced) {
            quad(x, y, z, angle, hanging, positions, normals, uvs, indices);
            if (rich) color(colors, hash, 4);
            return;
        }
        float ax = (float) Math.cos(angle), az = (float) Math.sin(angle);
        float nx = -az, nz = ax;
        float width = .33f + Math.floorMod(hash >>> 12, 4) * .025f;
        float height = .76f + Math.floorMod(hash >>> 16, 4) * .06f;
        int first = positions.size / 3;
        for (int row = 0; row <= 2; row++) {
            float v = row / 2f;
            for (int column = 0; column <= 2; column++) {
                float u = column - 1f;
                float bend = .2f * v + .12f * (1f - u * u) * v;
                positions.add(x + ax * width * u + nx * bend);
                positions.add(y + height * v);
                positions.add(z + az * width * u + nz * bend);
                float slope = -.24f * u * v / width;
                float normalX = nx - ax * slope, normalY = -(.2f + .12f * (1f - u * u)) / height;
                float normalZ = nz - az * slope;
                float inv = 1f / (float) Math.sqrt(normalX * normalX + normalY * normalY + normalZ * normalZ);
                normals.add(normalX * inv);
                normals.add(normalY * inv);
                normals.add(normalZ * inv);
                if (photo) {
                    float tangentInv = 1f / (float) Math.sqrt(1f + slope * slope);
                    tangents.add((ax + nx * slope) * tangentInv);
                    tangents.add(0);
                    tangents.add((az + nz * slope) * tangentInv);
                    tangents.add(hanging ? -1f : 1f);
                }
                if (tropical) {
                    uvs.add(.49f + column / 2f * .41f);
                    uvs.add(.04f + (hanging ? 1f - v : v) * .42f);
                } else {
                    uvs.add(column / 2f * (photo ? .42f : 1f));
                    uvs.add(hanging ? 1f - v : v);
                }
            }
        }
        if (rich) color(colors, hash, 9);
        for (int row = 0; row < 2; row++) for (int column = 0; column < 2; column++) {
            int corner = first + row * 3 + column;
            indices.add(corner);
            indices.add(corner + 1);
            indices.add(corner + 4);
            indices.add(corner);
            indices.add(corner + 4);
            indices.add(corner + 3);
        }
    }

    private static void color(ByteList colors, int hash, int count) {
        float value = .82f + Math.floorMod(hash >>> 20, 10) * .02f;
        float warmth = Math.floorMod(hash >>> 25, 5) * .012f;
        byte red = colorByte(value + warmth), green = colorByte(value),
                blue = colorByte(value - warmth * .5f);
        for (int i = 0; i < count; i++) {
            colors.add(red);
            colors.add(green);
            colors.add(blue);
            colors.add((byte) 255);
        }
    }

    private static byte colorByte(float value) {
        return (byte) Math.round(Math.max(0, Math.min(1, value)) * 255);
    }

    private static void quad(float x, float y, float z, float angle, boolean hanging, FloatList positions,
            FloatList normals, FloatList uvs, IntList indices) {
        float vx = (float) Math.cos(angle) * .30f, vz = (float) Math.sin(angle) * .30f;
        float nx = -(float) Math.sin(angle), nz = (float) Math.cos(angle);
        int first = positions.size / 3;
        float[] p = { x - vx, y, z - vz, x + vx, y, z + vz, x + vx + nx * .2f, y + .72f, z + vz + nz * .2f,
                x - vx + nx * .2f, y + .72f, z - vz + nz * .2f };
        float[] tex = hanging ? new float[] { 0, 1, 1, 1, 1, 0, 0, 0 }
                              : new float[] { 0, 0, 1, 0, 1, 1, 0, 1 };
        for (float value : p) positions.add(value);
        for (int i = 0; i < 4; i++) {
            normals.add(nx * .9635f);
            normals.add(-.2676f);
            normals.add(nz * .9635f);
        }
        for (float value : tex) uvs.add(value);
        for (int i : new int[] { 0, 1, 2, 0, 2, 3 }) indices.add(first + i);
    }

    private static final class ByteList {
        private byte[] data = new byte[96];
        private int size;

        void add(byte value) {
            if (size == data.length) data = Arrays.copyOf(data, data.length * 2);
            data[size++] = value;
        }
    }

    private static final class FloatList {
        private float[] data = new float[96];
        private int size;

        void add(float value) {
            if (size == data.length) data = Arrays.copyOf(data, data.length * 2);
            data[size++] = value;
        }

        float[] toArray() {
            return Arrays.copyOf(data, size);
        }
    }

    private static final class IntList {
        private int[] data = new int[48];
        private int size;

        void add(int value) {
            if (size == data.length) data = Arrays.copyOf(data, data.length * 2);
            data[size++] = value;
        }

        int[] toArray() {
            return Arrays.copyOf(data, size);
        }
    }
}
