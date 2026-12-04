package com.mygame.terrain;

import com.jme3.asset.AssetManager;
import com.jme3.asset.TextureKey;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.math.ColorRGBA;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.VertexBuffer;
import com.jme3.texture.Texture;

/**
 * Outlines the targeted voxel and the candidate placement without altering collision.
 */
public final class VoxelSelection {
    private static final ColorRGBA TARGET = new ColorRGBA(1f, .8f, .25f, 1f);
    private static final ColorRGBA VALID = new ColorRGBA(.42f, 1f, .42f, 1f);
    private static final ColorRGBA INVALID = new ColorRGBA(1f, .25f, .18f, 1f);
    private final Node root = new Node("voxel-selection");
    private final Geometry target;
    private final Geometry placement;
    private final Geometry highlight;
    private final Geometry cracks;
    private final Material crackMaterial;
    private final Texture[] crackTextures = new Texture[3];
    private final Mesh[] surfaces = new Mesh[6];
    private final Material placementMaterial;
    private final Material targetMaterial;
    private final Mesh[] outlines = new Mesh[6];

    VoxelSelection(AssetManager assets, Node parent) {
        outlines[0] = outline(1);
        outlines[1] = outline(VoxelGeometry.WOOD_SLAB);
        for (int i = 0; i < 4; i++) outlines[i + 2] = outline(VoxelGeometry.WOOD_RAMP + i);
        surfaces[0] = surface(1);
        surfaces[1] = surface(VoxelGeometry.WOOD_SLAB);
        for (int i = 0; i < 4; i++) surfaces[i + 2] = surface(VoxelGeometry.WOOD_RAMP + i);
        for (int i = 0; i < crackTextures.length; i++) {
            TextureKey key = new TextureKey("Textures/Mining/cracks-" + (i + 1) + ".png", true);
            key.setGenerateMips(true);
            crackTextures[i] = assets.loadTexture(key);
            crackTextures[i].setMinFilter(Texture.MinFilter.Trilinear);
        }
        targetMaterial = material(assets, TARGET);
        placementMaterial = material(assets, VALID);
        target = geometry("target-voxel", targetMaterial);
        placement = geometry("placement-voxel", placementMaterial);
        Material highlightMaterial = translucent(assets, new ColorRGBA(1f, .8f, .35f, .12f));
        crackMaterial = translucent(assets, ColorRGBA.White);
        highlight = overlay("highlight-voxel", highlightMaterial);
        cracks = overlay("cracks-voxel", crackMaterial);
        root.attachChild(highlight);
        root.attachChild(cracks);
        root.attachChild(target);
        root.attachChild(placement);
        parent.attachChild(root);
        hide();
    }

    private static Material material(AssetManager assets, ColorRGBA color) {
        Material material = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        material.setColor("Color", color);
        material.getAdditionalRenderState().setLineWidth(2f);
        return material;
    }

    private static Material translucent(AssetManager assets, ColorRGBA color) {
        Material material = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        material.setColor("Color", color);
        material.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);
        material.getAdditionalRenderState().setDepthWrite(false);
        material.getAdditionalRenderState().setFaceCullMode(RenderState.FaceCullMode.Off);
        return material;
    }

    private Geometry overlay(String name, Material material) {
        Geometry geometry = new Geometry(name, surfaces[0]);
        geometry.setMaterial(material);
        geometry.setQueueBucket(RenderQueue.Bucket.Transparent);
        geometry.setShadowMode(RenderQueue.ShadowMode.Off);
        return geometry;
    }

    private Geometry geometry(String name, Material material) {
        Geometry geometry = new Geometry(name, outlines[0]);
        geometry.setMaterial(material);
        geometry.setShadowMode(RenderQueue.ShadowMode.Off);
        return geometry;
    }

    static Mesh outline(int type) {
        float size = VoxelScale.SIZE, epsilon = .004f;
        float[] vertices = new float[24];
        for (int i = 0; i < 4; i++) {
            float x = (i == 1 || i == 2) ? size : 0;
            float z = i >= 2 ? size : 0;
            float expandedX = x == 0 ? -epsilon : size + epsilon;
            float expandedZ = z == 0 ? -epsilon : size + epsilon;
            int lower = i * 3, upper = (i + 4) * 3;
            vertices[lower] = vertices[upper] = expandedX;
            vertices[lower + 1] = -epsilon;
            vertices[upper + 1] = (VoxelGeometry.ramp(type) ? VoxelGeometry.rampHeight(type, 0, 0, x, z)
                                                            : VoxelGeometry.height(type))
                    + epsilon;
            vertices[lower + 2] = vertices[upper + 2] = expandedZ;
        }
        int[] edges = { 0, 1, 1, 2, 2, 3, 3, 0, 4, 5, 5, 6, 6, 7, 7, 4, 0, 4, 1, 5, 2, 6, 3, 7 };
        Mesh mesh = new Mesh();
        mesh.setMode(Mesh.Mode.Lines);
        mesh.setBuffer(VertexBuffer.Type.Position, 3, vertices);
        mesh.setBuffer(VertexBuffer.Type.Index, 2, edges);
        mesh.updateBound();
        return mesh;
    }

    /**
     * Six textured faces following the exact height profile of a cube, slab or ramp.
     */
    static Mesh surface(int type) {
        float size = VoxelScale.SIZE, e = .006f;
        float h00 = top(type, 0, 0), h10 = top(type, size, 0);
        float h11 = top(type, size, size), h01 = top(type, 0, size);
        float[] vertices = { 0, h00 + e, 0, size, h10 + e, 0, size, h11 + e, size, 0, h01 + e, size, 0, -e, 0,
                size, -e, 0, size, -e, size, 0, -e, size, 0, 0, -e, size, 0, -e, size, h10, -e, 0, h00, -e, 0,
                0, size + e, size, 0, size + e, size, h11, size + e, 0, h01, size + e, -e, 0, 0, -e, 0, size,
                -e, h01, size, -e, h00, 0, size + e, 0, 0, size + e, 0, size, size + e, h11, size, size + e,
                h10, 0 };
        float[] uv = new float[6 * 8];
        int[] indices = new int[6 * 6];
        for (int face = 0; face < 6; face++) {
            int u = face * 8, v = face * 4, k = face * 6;
            uv[u] = 0;
            uv[u + 1] = 0;
            uv[u + 2] = 1;
            uv[u + 3] = 0;
            uv[u + 4] = 1;
            uv[u + 5] = 1;
            uv[u + 6] = 0;
            uv[u + 7] = 1;
            indices[k] = v;
            indices[k + 1] = v + 1;
            indices[k + 2] = v + 2;
            indices[k + 3] = v;
            indices[k + 4] = v + 2;
            indices[k + 5] = v + 3;
        }
        Mesh mesh = new Mesh();
        mesh.setBuffer(VertexBuffer.Type.Position, 3, vertices);
        mesh.setBuffer(VertexBuffer.Type.TexCoord, 2, uv);
        mesh.setBuffer(VertexBuffer.Type.Index, 3, indices);
        mesh.updateBound();
        return mesh;
    }

    private static float top(int type, float x, float z) {
        return VoxelGeometry.ramp(type) ? VoxelGeometry.rampHeight(type, 0, 0, x, z)
                                        : VoxelGeometry.height(type);
    }

    private Mesh overlayShape(int type) {
        if (VoxelGeometry.partial(type) && !VoxelGeometry.ramp(type)) return surfaces[1];
        if (VoxelGeometry.ramp(type)) return surfaces[type - VoxelGeometry.WOOD_RAMP + 2];
        return surfaces[0];
    }

    private Mesh shape(int type) {
        if (VoxelGeometry.partial(type) && !VoxelGeometry.ramp(type)) return outlines[1];
        if (VoxelGeometry.ramp(type)) return outlines[type - VoxelGeometry.WOOD_RAMP + 2];
        return outlines[0];
    }

    public void target(int x, int y, int z, int type) {
        target(x, y, z, type, 0);
    }

    public void target(int x, int y, int z, int type, float progress) {
        float value = Math.max(0, Math.min(1, progress));
        targetMaterial.setColor("Color", new ColorRGBA(1f, .8f - .62f * value, .25f - .17f * value, 1f));
        show(target, x, y, z, type);
        showOverlay(highlight, x, y, z, type);
        if (value > 0) {
            int stage = Math.min(2, (int) (value * 3));
            crackMaterial.setTexture("ColorMap", crackTextures[stage]);
            showOverlay(cracks, x, y, z, type);
        } else cracks.setCullHint(Spatial.CullHint.Always);
    }

    private void showOverlay(Geometry geometry, int x, int y, int z, int type) {
        geometry.setMesh(overlayShape(type));
        geometry.setLocalTranslation(VoxelScale.min(x), VoxelScale.min(y), VoxelScale.min(z));
        geometry.setCullHint(Spatial.CullHint.Inherit);
    }

    public void placement(int x, int y, int z, int type, boolean valid) {
        placementMaterial.setColor("Color", valid ? VALID : INVALID);
        show(placement, x, y, z, type);
    }

    private void show(Geometry geometry, int x, int y, int z, int type) {
        geometry.setMesh(shape(type));
        geometry.setLocalTranslation(VoxelScale.min(x), VoxelScale.min(y), VoxelScale.min(z));
        geometry.setCullHint(Spatial.CullHint.Inherit);
    }

    public void hideTarget() {
        target.setCullHint(Spatial.CullHint.Always);
        highlight.setCullHint(Spatial.CullHint.Always);
        cracks.setCullHint(Spatial.CullHint.Always);
    }

    public void hidePlacement() {
        placement.setCullHint(Spatial.CullHint.Always);
    }

    public void hide() {
        hideTarget();
        hidePlacement();
    }

    void cleanup() {
        root.removeFromParent();
    }
}
