package com.mygame.render;

import com.jme3.asset.AssetManager;
import com.jme3.light.Light;
import com.jme3.light.LightList;
import com.jme3.material.Material;
import com.jme3.renderer.Camera;
import com.jme3.renderer.RenderManager;
import com.jme3.renderer.queue.GeometryList;
import com.jme3.scene.Geometry;
import com.jme3.scene.shape.FullscreenTriangle;
import com.jme3.texture.FrameBuffer;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Fullscreen PBR lighting for the game G-buffer, including directional shadows when maps are ready. The
 * caller preserves the target framebuffer and camera, and renders sky and transparent geometry separately.
 */
final class DeferredLightingPass {
    private final Material material;
    private final Geometry triangle;
    private final LightList lights;
    private final Set<Light> seen = Collections.newSetFromMap(new IdentityHashMap<Light, Boolean>());

    DeferredLightingPass(AssetManager assets) {
        material = new Material(assets, "MatDefs/CustomDeferredLighting.j3md");
        triangle = new Geometry("Deferred lighting", new FullscreenTriangle());
        triangle.setMaterial(material);
        triangle.updateGeometricState();
        lights = new LightList(triangle);
    }

    /**
     * Render lighting into an already-cleared HDR target. Geometry is used to gather the visible scene's
     * lights; the game currently attaches its dynamic lights and global probe to the scene root.
     *
     * @param manager
     *            render manager for the active context
     * @param camera
     *            gameplay camera used for position reconstruction
     * @param buffer
     *            opaque geometry and depth inputs
     * @param target
     *            HDR framebuffer receiving the illuminated scene
     * @param geometry
     *            visible opaque geometry used to gather lights
     * @param shadows
     *            directional shadow maps, or null when disabled
     */
    void render(RenderManager manager, Camera camera, DeferredGBuffer buffer, FrameBuffer target,
            GeometryList geometry, CachedDirectionalShadowRenderer shadows) {
        seen.clear();
        lights.clear();
        for (int i = 0; i < geometry.size(); i++) {
            LightList source = geometry.get(i).getWorldLightList();
            for (int j = 0; j < source.size(); j++) {
                Light light = source.get(j);
                if (light.isEnabled() && seen.add(light)) lights.add(light);
            }
        }
        material.setTexture("BaseOcclusion", buffer.baseOcclusion());
        material.setTexture("NormalRoughness", buffer.normalRoughness());
        material.setTexture("EmissiveMetallic", buffer.emissiveMetallic());
        material.setTexture("SceneDepth", buffer.depth());
        material.setMatrix4("InverseViewProjection", camera.getViewProjectionMatrix().invert());
        material.setVector3("EyePosition", camera.getLocation());
        if (shadows == null || !shadows.bindDeferredLighting(material, camera)) {
            material.clearParam("DirectionalShadows");
            material.clearParam("ShadowHardware");
            material.clearParam("DirectionalShadow0");
        }
        manager.getRenderer().setFrameBuffer(target);
        Predicate<Geometry> filter = manager.getRenderFilter();
        manager.setRenderFilter(null);
        try {
            manager.renderGeometry(triangle, lights);
        } finally {
            manager.setRenderFilter(filter);
        }
    }
}
