package com.mygame.render;

import com.jme3.material.Material;
import com.jme3.renderer.RenderManager;
import com.jme3.renderer.queue.GeometryList;
import com.jme3.scene.Geometry;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Renders opaque geometry into the G-buffer, restoring each original material immediately. Unsupported opaque
 * materials fail explicitly instead of switching to forward rendering.
 */
final class DeferredGeometryPass {
    private final DeferredMaterialAdapter adapter;
    private final Map<Material, Material> converted = new IdentityHashMap<>();
    private final Set<Geometry> rendered = Collections
            .newSetFromMap(new IdentityHashMap<Geometry, Boolean>());

    DeferredGeometryPass(DeferredMaterialAdapter adapter) {
        this.adapter = adapter;
    }

    /**
     * Returns whether the geometry accepts directional shadowing in the lighting pass.
     *
     * @param mode
     *            the resolved scene-graph shadow mode
     * @return true for receiving modes
     */
    static boolean receivesShadows(com.jme3.renderer.queue.RenderQueue.ShadowMode mode) {
        return mode == com.jme3.renderer.queue.RenderQueue.ShadowMode.Receive
                || mode == com.jme3.renderer.queue.RenderQueue.ShadowMode.CastAndReceive;
    }

    /**
     * Render using temporary per-frame material snapshots, including current animation uniforms. The caller
     * owns framebuffer setup, clearing and subsequent depth composition.
     */
    Set<Geometry> render(RenderManager manager, GeometryList opaque) {
        converted.clear();
        rendered.clear();
        for (int i = 0; i < opaque.size(); i++) {
            Geometry geometry = opaque.get(i);
            if (manager.getRenderFilter() != null && !manager.getRenderFilter().test(geometry)) continue;
            Material source = geometry.getMaterial();
            if (!converted.containsKey(source)) converted.put(source, adapter.convert(source));
            Material target = converted.get(source);
            if (target == null) throw new IllegalStateException("Unsupported opaque deferred material on "
                    + geometry.getName() + ": " + source.getMaterialDef().getAssetName());
            com.jme3.renderer.queue.RenderQueue.ShadowMode shadowMode = geometry.getShadowMode();
            target.setBoolean("ReceivesShadows", receivesShadows(shadowMode));
            geometry.setMaterial(target);
            try {
                manager.renderGeometry(geometry);
                rendered.add(geometry);
            } finally {
                geometry.setMaterial(source);
            }
        }
        return rendered;
    }
}
