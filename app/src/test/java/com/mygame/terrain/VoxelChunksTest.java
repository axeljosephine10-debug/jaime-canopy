package com.mygame.terrain;

import com.mygame.TestAssets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.jme3.asset.AssetManager;
import com.jme3.asset.DesktopAssetManager;
import com.jme3.material.Material;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import org.junit.jupiter.api.Test;

/**
 * Tests meshing at chunk boundaries, including negative world coordinates.
 */
class VoxelChunksTest {
    @Test
    void hangingVineFollowsSupportAndClearanceAcrossVerticalChunkBoundary() {
        AssetManager assets = TestAssets.ASSETS;
        Material material = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        Node root = new Node();
        VoxelChunks chunks = new VoxelChunks(assets, root,
                new Material[] { material, material, material, material });
        chunks.set(6, 16, 10, 3);
        chunks.rebuildAll();
        assertEquals(1, vineCount(root));
        chunks.set(6, 12, 10, 1);
        chunks.rebuildAround(6, 12, 10);
        assertEquals(0, vineCount(root));
        chunks.set(6, 12, 10, 0);
        chunks.rebuildAround(6, 12, 10);
        assertEquals(1, vineCount(root));
        chunks.set(6, 16, 10, 0);
        chunks.rebuildAround(6, 16, 10);
        assertEquals(0, vineCount(root));
    }

    private static long vineCount(Node root) {
        return root.getChildren().stream().map(s -> (Node) s).filter(n -> n.getChild("canopy-vines") != null)
                .count();
    }

    @Test
    void richerLeafDetailUsesCompactVariedOpaqueVertexColors() {
        AssetManager assets = TestAssets.ASSETS;
        Material material = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        Node root = new Node();
        VoxelChunks chunks = new VoxelChunks(assets, root,
                new Material[] { material, material, material, material });
        for (int x = 0; x < 16; x++) chunks.set(x, 0, 0, 3);
        chunks.rebuildAll();
        Node chunk = (Node) root.getChild(0);
        Geometry detail = (Geometry) chunk.getChild("foliage-details");
        com.jme3.scene.VertexBuffer color = detail.getMesh()
                .getBuffer(com.jme3.scene.VertexBuffer.Type.Color);
        assertNotNull(color);
        assertEquals(com.jme3.scene.VertexBuffer.Format.UnsignedByte, color.getFormat());
        org.junit.jupiter.api.Assertions.assertTrue(color.isNormalized());
        java.nio.ByteBuffer data = (java.nio.ByteBuffer) color.getData();
        int minimum = 255, maximum = 0;
        for (int i = 0; i < detail.getMesh().getVertexCount(); i++) {
            int red = Byte.toUnsignedInt(data.get(i * 4));
            minimum = Math.min(minimum, red);
            maximum = Math.max(maximum, red);
            assertEquals(255, Byte.toUnsignedInt(data.get(i * 4 + 3)));
        }
        org.junit.jupiter.api.Assertions.assertTrue(minimum < maximum);
    }

    @Test
    void leafDetailTexturesRequestMipmapsAndLinearDataMaps() {
        AssetManager assets = TestAssets.ASSETS;
        Material material = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        Node root = new Node();
        VoxelChunks chunks = new VoxelChunks(assets, root,
                new Material[] { material, material, material, material });
        chunks.set(0, 0, 0, 3);
        chunks.rebuildAll();
        Geometry detail = (Geometry) ((Node) root.getChild(0)).getChild("foliage-details");
        for (String name : new String[] { "BaseColorMap", "NormalMap", "RoughnessMap" }) {
            com.jme3.texture.Texture texture = (com.jme3.texture.Texture) detail.getMaterial().getParam(name)
                    .getValue();
            assertEquals(com.jme3.texture.Texture.MinFilter.Trilinear, texture.getMinFilter());
            org.junit.jupiter.api.Assertions
                    .assertTrue(((com.jme3.asset.TextureKey) texture.getKey()).isGenerateMips());
            if (!name.equals("BaseColorMap"))
                assertEquals(com.jme3.texture.image.ColorSpace.Linear, texture.getImage().getColorSpace());
        }
    }

    @Test
    void editingAcrossNegativeChunkBoundaryRestoresExposedFaces() {
        AssetManager assets = TestAssets.ASSETS;
        Material material = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        Node root = new Node();
        VoxelChunks chunks = new VoxelChunks(assets, root,
                new Material[] { material, material, material, material });
        chunks.set(-1, 0, 0, 1);
        chunks.set(0, 0, 0, 1);
        chunks.rebuildAll();
        int joinedTriangles = triangles(root);
        org.junit.jupiter.api.Assertions.assertTrue(joinedTriangles > 20);
        root.updateGeometricState();
        com.jme3.bounding.BoundingBox bounds = (com.jme3.bounding.BoundingBox) root.getWorldBound();
        assertEquals(0f, bounds.getCenter().x, .0001f);
        assertEquals(.5f, bounds.getXExtent(), .0001f);
        assertEquals(.25f, bounds.getYExtent(), .0001f);
        chunks.set(0, 0, 0, 0);
        chunks.rebuildAround(0, 0, 0);
        org.junit.jupiter.api.Assertions.assertTrue(triangles(root) > 12);
        chunks.set(0, 0, 0, 1);
        chunks.rebuildAround(0, 0, 0);
        assertEquals(joinedTriangles, triangles(root));
    }

    @Test
    void slabMeshHasHalfVoxelHeight() {
        AssetManager assets = TestAssets.ASSETS;
        Material material = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        Node root = new Node();
        VoxelChunks chunks = new VoxelChunks(assets, root,
                new Material[] { material, material, material, material });
        chunks.set(0, 0, 0, VoxelGeometry.WOOD_SLAB);
        chunks.rebuildAll();
        root.updateGeometricState();
        com.jme3.bounding.BoundingBox bounds = (com.jme3.bounding.BoundingBox) root.getWorldBound();
        assertEquals(.125f, bounds.getCenter().y, .0001f);
        assertEquals(.125f, bounds.getYExtent(), .0001f);
        assertEquals(12, triangles(root));
    }

    @Test
    void foliageUsesContinuousWorldCoordinatesAcrossChunks() {
        AssetManager assets = TestAssets.ASSETS;
        Material material = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        Node root = new Node();
        VoxelChunks chunks = new VoxelChunks(assets, root,
                new Material[] { material, material, material, material });
        chunks.set(-1, 0, 0, 3);
        chunks.set(0, 0, 0, 3);
        chunks.rebuildAll();
        assertEquals(2, root.getQuantity());
        for (Spatial spatial : root.getChildren()) {
            Node chunk = (Node) spatial;
            Geometry geometry = (Geometry) chunk.getChild("jaimecanopy-2");
            java.nio.FloatBuffer pos = geometry.getMesh()
                    .getFloatBuffer(com.jme3.scene.VertexBuffer.Type.Position);
            java.nio.FloatBuffer normal = geometry.getMesh()
                    .getFloatBuffer(com.jme3.scene.VertexBuffer.Type.Normal);
            java.nio.FloatBuffer uv = geometry.getMesh()
                    .getFloatBuffer(com.jme3.scene.VertexBuffer.Type.TexCoord);
            for (int i = 0; i < geometry.getMesh().getVertexCount(); i++) {
                float x = pos.get(i * 3) + chunk.getLocalTranslation().x;
                float z = pos.get(i * 3 + 2) + chunk.getLocalTranslation().z;
                float expectedU = Math.abs(normal.get(i * 3 + 1)) > .5f ? x
                        / 2f : Math.abs(normal.get(i * 3)) > .5f ? z / 2f : x / 2f;
                assertEquals(expectedU, uv.get(i * 2), .0001f);
            }
        }
    }

    @Test
    void thatchBlocksAndSlabsShareWorldAlignedTextureScale() {
        AssetManager assets = TestAssets.ASSETS;
        Material material = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        Node root = new Node();
        VoxelChunks chunks = new VoxelChunks(assets, root,
                new Material[] { material, material, material, material });
        chunks.set(-1, 0, 0, VoxelGeometry.THATCH);
        chunks.set(0, 0, 0, VoxelGeometry.THATCH_SLAB);
        chunks.rebuildAll();
        for (Spatial spatial : root.getChildren()) {
            Node chunk = (Node) spatial;
            Geometry geometry = (Geometry) chunk
                    .getChild(chunk.getLocalTranslation().x < 0 ? "jaimecanopy-11" : "jaimecanopy-13");
            assertNotNull(geometry);
            java.nio.FloatBuffer pos = geometry.getMesh()
                    .getFloatBuffer(com.jme3.scene.VertexBuffer.Type.Position);
            java.nio.FloatBuffer normals = geometry.getMesh()
                    .getFloatBuffer(com.jme3.scene.VertexBuffer.Type.Normal);
            java.nio.FloatBuffer uv = geometry.getMesh()
                    .getFloatBuffer(com.jme3.scene.VertexBuffer.Type.TexCoord);
            for (int i = 0; i < geometry.getMesh().getVertexCount(); i++) {
                float x = pos.get(i * 3) + chunk.getLocalTranslation().x;
                float z = pos.get(i * 3 + 2) + chunk.getLocalTranslation().z;
                float expected = Math.abs(normals.get(i * 3 + 1)) > .5f ? x
                        / 1.4f : Math.abs(normals.get(i * 3)) > .5f ? z / 1.4f : x / 1.4f;
                assertEquals(expected, uv.get(i * 2), .0001f);
            }
        }
    }

    @Test
    void tangentsAreRetainedForNormalMappedMaterialsOnly() {
        AssetManager assets = TestAssets.ASSETS;
        Material bark = new Material(assets, "Common/MatDefs/Light/PBRLighting.j3md");
        bark.setTexture("NormalMap", assets.loadTexture("Textures/leaves-v2.png"));
        Material leaves = new Material(assets, "Common/MatDefs/Light/PBRLighting.j3md");
        Node root = new Node();
        VoxelChunks chunks = new VoxelChunks(assets, root, new Material[] { bark, bark, leaves, leaves });
        chunks.set(0, 0, 0, 1);
        chunks.set(2, 0, 0, 3);
        chunks.rebuildAll();
        Node chunk = (Node) root.getChild(0);
        Geometry wood = (Geometry) chunk.getChild("jaimecanopy-0");
        Geometry foliage = (Geometry) chunk.getChild("jaimecanopy-2");
        assertNotNull(wood.getMesh().getBuffer(com.jme3.scene.VertexBuffer.Type.Tangent));
        assertNull(foliage.getMesh().getBuffer(com.jme3.scene.VertexBuffer.Type.Tangent));
    }

    @Test
    void leafDecorationTracksVoxelEditsAcrossChunkBoundaries() {
        AssetManager assets = TestAssets.ASSETS;
        Material material = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        Node root = new Node();
        VoxelChunks chunks = new VoxelChunks(assets, root,
                new Material[] { material, material, material, material });
        chunks.set(0, 0, 0, 3);
        chunks.set(1, 0, 0, 1);
        chunks.set(-1, 0, 0, 1);
        chunks.set(0, 0, 1, 1);
        chunks.set(0, 0, -1, 1);
        chunks.set(0, 1, 0, 1);
        chunks.set(0, -1, 0, 1);
        chunks.rebuildAll();
        assertEquals(0, details(root));
        chunks.set(0, -1, 0, 0);
        chunks.rebuildAround(0, -1, 0);
        assertEquals(1, details(root));
        chunks.set(0, -1, 0, 1);
        chunks.rebuildAround(0, -1, 0);
        assertEquals(0, details(root));
        chunks.set(-1, 0, 0, 0);
        chunks.rebuildAround(-1, 0, 0);
        assertEquals(1, details(root));
        chunks.set(0, 0, 0, 0);
        chunks.rebuildAround(0, 0, 0);
        assertEquals(0, details(root));
    }

    @Test
    void leafDetailsFollowTheSupportingVoxelsColour() {
        AssetManager assets = TestAssets.ASSETS;
        Material material = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        Node root = new Node();
        VoxelChunks chunks = new VoxelChunks(assets, root,
                new Material[] { material, material, material, material });
        chunks.set(0, 0, 0, 4);
        chunks.rebuildAll();
        Node chunk = (Node) root.getChild(0);
        Geometry warm = (Geometry) chunk.getChild("foliage-details");
        assertNotNull(warm);
        assertNotNull(warm.getMaterial().getParam("HSVOffset"));
        chunks.set(0, 0, 0, 3);
        chunks.rebuildAround(0, 0, 0);
        chunk = (Node) root.getChild(0);
        Geometry green = (Geometry) chunk.getChild("foliage-details");
        assertNotNull(green);
        com.jme3.material.MatParam greenOffset = green.getMaterial().getParam("HSVOffset");
        if (greenOffset != null)
            assertEquals(0f, ((com.jme3.math.Vector3f) greenOffset.getValue()).x, .0001f);
    }

    @Test
    void leafDecorationIsAnchoredToTheSupportingVoxelFace() {
        AssetManager assets = TestAssets.ASSETS;
        Material material = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        Node root = new Node();
        VoxelChunks chunks = new VoxelChunks(assets, root,
                new Material[] { material, material, material, material });
        chunks.set(0, 0, 0, 3);
        chunks.set(0, -1, 0, 1);
        chunks.rebuildAll();
        Node chunk = root.getChildren().stream().map(s -> (Node) s)
                .filter(n -> n.getLocalTranslation().y == .25f).findFirst().orElseThrow();
        Geometry detail = (Geometry) chunk.getChild("foliage-details");
        java.nio.FloatBuffer p = detail.getMesh().getFloatBuffer(com.jme3.scene.VertexBuffer.Type.Position);
        assertEquals(.5f, (p.get(0) + p.get(6)) / 2f + chunk.getLocalTranslation().x, .0001f);
        assertEquals(.25f, (p.get(2) + p.get(8)) / 2f + chunk.getLocalTranslation().z, .0001f);
        assertEquals(.075f, p.get(1) + chunk.getLocalTranslation().y, .0001f);
        assertEquals(18, detail.getMesh().getVertexCount());
        java.nio.FloatBuffer normal = detail.getMesh()
                .getFloatBuffer(com.jme3.scene.VertexBuffer.Type.Normal);
        java.nio.FloatBuffer tangent = detail.getMesh()
                .getFloatBuffer(com.jme3.scene.VertexBuffer.Type.Tangent);
        assertNotNull(tangent);
        assertNotNull(detail.getMaterial().getTextureParam("NormalMap"));
        assertNotNull(detail.getMaterial().getTextureParam("RoughnessMap"));
        assertEquals(com.jme3.texture.image.ColorSpace.Linear, detail.getMaterial()
                .getTextureParam("NormalMap").getTextureValue().getImage().getColorSpace());
        for (int i = 0; i < detail.getMesh().getVertexCount(); i++) {
            float nx = normal.get(i * 3), ny = normal.get(i * 3 + 1), nz = normal.get(i * 3 + 2);
            float tx = tangent.get(i * 4), ty = tangent.get(i * 4 + 1), tz = tangent.get(i * 4 + 2);
            assertEquals(1f, (float) Math.sqrt(nx * nx + ny * ny + nz * nz), .0001f);
            assertEquals(1f, (float) Math.sqrt(tx * tx + ty * ty + tz * tz), .0001f);
            assertEquals(0f, nx * tx + ny * ty + nz * tz, .0001f);
        }
    }

    @Test
    void rampCollisionHeightMatchesBlocksMeshInEveryOrientation() {
        AssetManager assets = TestAssets.ASSETS;
        Material material = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        for (int facing = 0; facing < 4; facing++) {
            Node root = new Node();
            VoxelChunks chunks = new VoxelChunks(assets, root,
                    new Material[] { material, material, material, material });
            int type = VoxelGeometry.WOOD_RAMP + facing;
            chunks.set(0, 0, 0, type);
            chunks.rebuildAll();
            Node chunk = (Node) root.getChild(0);
            Geometry geometry = (Geometry) chunk.getChild("jaimecanopy-" + (6 + facing));
            java.nio.FloatBuffer pos = geometry.getMesh()
                    .getFloatBuffer(com.jme3.scene.VertexBuffer.Type.Position);
            java.nio.FloatBuffer normals = geometry.getMesh()
                    .getFloatBuffer(com.jme3.scene.VertexBuffer.Type.Normal);
            int slopeVertices = 0;
            for (int i = 0; i < geometry.getMesh().getVertexCount(); i++) {
                if (normals.get(i * 3 + 1) < .6f) continue;
                float x = pos.get(i * 3) + chunk.getLocalTranslation().x;
                float y = pos.get(i * 3 + 1) + chunk.getLocalTranslation().y;
                float z = pos.get(i * 3 + 2) + chunk.getLocalTranslation().z;
                assertEquals(VoxelGeometry.rampHeight(type, 0, 0, x, z), y, .0001f);
                slopeVertices++;
            }
            assertEquals(4, slopeVertices);
        }
    }

    private int details(Node node) {
        int result = 0;
        for (Spatial child : node.getChildren()) {
            if (child instanceof Geometry && child.getName().equals("foliage-details")) result++;
            else if (child instanceof Node) result += details((Node) child);
        }
        return result;
    }

    private int triangles(Node node) {
        int result = 0;
        for (Spatial child : node.getChildren()) {
            if (child instanceof Geometry) result += ((Geometry) child).getMesh().getTriangleCount();
            else if (child instanceof Node) result += triangles((Node) child);
        }
        return result;
    }
}
