package com.mygame.terrain;

import com.mygame.TestAssets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.asset.TextureKey;
import com.jme3.material.Material;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.VertexBuffer;
import com.jme3.texture.Texture;
import com.jme3.texture.image.ColorSpace;
import java.nio.FloatBuffer;
import org.junit.jupiter.api.Test;

class TropicalFoliageTest {
    @Test
    void sourceMapsAndAtlasFollowGltfOrientation() {
        FoliageDetails details = new FoliageDetails(TestAssets.ASSETS, false, true);
        Geometry geometry = details.build(0, 0, 0, 1, new FoliageDetails.Surface() {
            public boolean leaf(int x, int y, int z) {
                return true;
            }

            public boolean empty(int x, int y, int z) {
                return true;
            }
        });
        assertNotNull(geometry);
        for (String name : new String[] { "BaseColorMap", "NormalMap", "RoughnessMap" }) {
            Texture texture = geometry.getMaterial().getTextureParam(name).getTextureValue();
            TextureKey key = (TextureKey) texture.getKey();
            assertTrue(key.getName().startsWith("Textures/Pachira/"));
            assertFalse(key.isFlipY());
            assertTrue(key.isGenerateMips());
            assertEquals(Texture.MinFilter.Trilinear, texture.getMinFilter());
            if (!name.equals("BaseColorMap"))
                assertEquals(ColorSpace.Linear, texture.getImage().getColorSpace());
        }
        FloatBuffer uv = geometry.getMesh().getFloatBuffer(VertexBuffer.Type.TexCoord);
        for (int i = 0; i < geometry.getMesh().getVertexCount(); i++) {
            assertTrue(uv.get(i * 2) >= .49f && uv.get(i * 2) <= .901f);
            assertTrue(uv.get(i * 2 + 1) >= .04f && uv.get(i * 2 + 1) <= .461f);
        }
        assertNotNull(geometry.getMesh().getBuffer(VertexBuffer.Type.Tangent));
    }

    @Test
    void regionChoiceIsStableAcrossHeightsAndEdits() {
        Material material = new Material(TestAssets.ASSETS, "Common/MatDefs/Misc/Unshaded.j3md");
        Node root = new Node();
        VoxelChunks chunks = new VoxelChunks(TestAssets.ASSETS, root,
                new Material[] { material, material, material, material });
        for (int base : new int[] { 0, 48 })
            for (int x = 0; x < 2; x++)
                for (int y = 0; y < 2; y++) for (int z = 0; z < 2; z++) chunks.set(base + x, y, z, 3);
        chunks.set(0, 16, 0, 3);
        chunks.rebuildAll();
        assertTrue(textureAt(root, .25f, .25f).startsWith("Textures/Pachira/"));
        assertTrue(textureAt(root, .25f, 8.25f).startsWith("Textures/Pachira/"));
        assertTrue(textureAt(root, 24.25f, .25f).startsWith("Textures/LeafSet005/"));
        chunks.set(0, 16, 0, 0);
        chunks.rebuildAround(0, 16, 0);
        assertTrue(root.getChildren().stream()
                .noneMatch(n -> n.getLocalTranslation().x == .25f && n.getLocalTranslation().y == 8.25f));
    }

    private static String textureAt(Node root, float x, float y) {
        Node chunk = root.getChildren().stream().map(s -> (Node) s)
                .filter(n -> n.getLocalTranslation().x == x && n.getLocalTranslation().y == y).findFirst()
                .orElseThrow();
        Geometry detail = (Geometry) chunk.getChild("foliage-details");
        assertNotNull(detail);
        return detail.getMaterial().getTextureParam("BaseColorMap").getTextureValue().getKey().getName();
    }

    @Test
    void decorationRequiresAnExposedLeaf() {
        FoliageDetails details = new FoliageDetails(TestAssets.ASSETS, false, true);
        assertNull(details.build(0, 0, 0, 1, new FoliageDetails.Surface() {
            public boolean leaf(int x, int y, int z) {
                return false;
            }

            public boolean empty(int x, int y, int z) {
                return true;
            }
        }));
        assertNull(details.build(0, 0, 0, 1, new FoliageDetails.Surface() {
            public boolean leaf(int x, int y, int z) {
                return true;
            }

            public boolean empty(int x, int y, int z) {
                return false;
            }
        }));
    }
}
