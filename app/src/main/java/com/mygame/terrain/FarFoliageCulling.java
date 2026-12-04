package com.mygame.terrain;

import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;

/**
 * Hides only decorative foliage meshes when their chunk is far from the camera. Voxel surfaces, collisions
 * and shadows keep their existing behavior.
 */
final class FarFoliageCulling {
    private static final float HIDE_SQUARED = 64f * 64f;
    private static final float SHOW_SQUARED = 56f * 56f;

    private FarFoliageCulling() {
    }

    static void update(Node chunks, Vector3f camera) {
        for (Spatial chunk : chunks.getChildren()) {
            if (!(chunk instanceof Node)) continue;
            for (Spatial detail : ((Node) chunk).getChildren()) {
                if (!(detail instanceof Geometry) || detail.getWorldBound() == null) continue;
                if (!"foliage-details".equals(detail.getName()) && !"canopy-vines".equals(detail.getName()))
                    continue;
                float distanceSquared = detail.getWorldBound().getCenter().distanceSquared(camera);
                boolean hidden = detail.getLocalCullHint() == Spatial.CullHint.Always;
                boolean shouldHide = distanceSquared > (hidden ? SHOW_SQUARED : HIDE_SQUARED);
                if (shouldHide != hidden)
                    detail.setCullHint(shouldHide ? Spatial.CullHint.Always : Spatial.CullHint.Inherit);
            }
        }
    }
}
