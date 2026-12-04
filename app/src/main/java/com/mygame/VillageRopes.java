package com.mygame;

import com.mygame.terrain.VineMesh;

import com.jme3.material.Material;
import com.jme3.math.Vector3f;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Decorative rope rails are visible only while both supporting posts exist.
 */
final class VillageRopes {
    private final Node root = new Node("village-ropes");
    private final List<Span> spans = new ArrayList<>();
    private final Material material;
    private final Map<String, RopeGroup> groups = new LinkedHashMap<>();
    private boolean expansionEnabled, observatoryEnabled;

    VillageRopes(Node parent, Material material) {
        this.material = material;
        parent.attachChild(root);
        for (int z : new int[] { -2, 2 })
            for (int x = 12; x < 18; x += 2)
                add(new Vector3f(x + .25f, 14.75f, z + .25f), new Vector3f(x + 2.25f, 14.75f, z + .25f));
        for (int[] center : new int[][] { { 22, 0 }, { -25, -24 }, { 0, 24 }, { 48, 25 } }) {
            int x0 = (center[0] + 5) * 2 - 2, x1 = (center[0] + 12) * 2 - 1 + 2;
            int z0 = (center[1] - 3) * 2 - 2, z1 = (center[1] + 4) * 2 - 1 + 2;
            for (int z : new int[] { z0, z1 })
                for (int x = x0; x + 3 <= x1; x += 3)
                    add(new Vector3f((x + .5f) * .5f, 14.75f, (z + .5f) * .5f),
                            new Vector3f((x + 3.5f) * .5f, 14.75f, (z + .5f) * .5f));
        }
        // Existing half-metre posts on both long sides of the outer workshop.
        for (int z : new int[] { -8, 8 })
            for (int x = 160; x + 3 <= 172; x += 3)
                add(new Vector3f((x + .5f) * .5f, 14.75f, (z + .5f) * .5f),
                        new Vector3f((x + 3.5f) * .5f, 14.75f, (z + .5f) * .5f), true);
        // Intermittent spans between the observatory's existing side posts.
        for (int z : new int[] { -12, 12 })
            for (int x = -136; x + 3 <= -115; x += 6)
                add(new Vector3f((x + .5f) * .5f, 14.75f, (z + .5f) * .5f),
                        new Vector3f((x + 3.5f) * .5f, 14.75f, (z + .5f) * .5f), false, true);
    }

    void setExpansionEnabled(boolean enabled) {
        expansionEnabled = enabled;
    }

    void setObservatoryEnabled(boolean enabled) {
        observatoryEnabled = enabled;
    }

    private void add(Vector3f from, Vector3f to) {
        add(from, to, false);
    }

    private void add(Vector3f from, Vector3f to, boolean expansionOnly) {
        add(from, to, expansionOnly, false);
    }

    private void add(Vector3f from, Vector3f to, boolean expansionOnly, boolean observatoryOnly) {
        VineMesh mesh = new VineMesh(.035f);
        mesh.update(from, to, from.distance(to) + .55f);
        mesh.setStatic();
        Geometry geometry = new Geometry("rail-rope", mesh);
        geometry.setMaterial(material);
        geometry.setShadowMode(RenderQueue.ShadowMode.Off);
        int x = (int) Math.floor((from.x + to.x) / 32f);
        int z = (int) Math.floor((from.z + to.z) / 32f);
        String key = x + ":" + z;
        RopeGroup group = groups.computeIfAbsent(key, k -> {
            RopeGroup created = new RopeGroup();
            root.attachChild(created.node);
            return created;
        });
        Span span = new Span(from, to, geometry, expansionOnly, observatoryOnly, group);
        spans.add(span);
        group.spans.add(span);
    }

    void refresh(Predicate<Vector3f> support) {
        for (Span span : spans) {
            boolean visible = (!span.expansionOnly || expansionEnabled)
                    && (!span.observatoryOnly || observatoryEnabled) && support.test(span.from)
                    && support.test(span.to);
            Spatial.CullHint hint = visible ? Spatial.CullHint.Inherit : Spatial.CullHint.Always;
            if (!span.initialized || span.geometry.getLocalCullHint() != hint) {
                span.initialized = true;
                span.geometry.setCullHint(hint);
                span.group.dirty = true;
            }
        }
        for (RopeGroup group : groups.values()) if (group.dirty) {
            // Merge while detached so parent transforms and light updates cannot be stale.
            Node staging = new Node("rope-staging");
            for (Span span : group.spans)
                if (span.geometry.getLocalCullHint() != Spatial.CullHint.Always)
                    staging.attachChild(span.geometry.clone(false));
            staging.updateGeometricState();
            if (!Boolean.getBoolean("jaimecanopy.unbatchedRopes") && staging.getQuantity() > 1)
                jme3tools.optimize.GeometryBatchFactory.optimize(staging, false);
            group.node.detachAllChildren();
            while (staging.getQuantity() > 0) {
                Spatial child = staging.getChild(0);
                child.removeFromParent();
                group.node.attachChild(child);
            }
            group.dirty = false;
        }
    }

    long visibleSpanCount() {
        return spans.stream().filter(s -> s.geometry.getLocalCullHint() != Spatial.CullHint.Always).count();
    }

    void cleanup() {
        root.removeFromParent();
        spans.clear();
        groups.clear();
    }

    private static final class RopeGroup {
        final Node node = new Node("rope-batch");
        final List<Span> spans = new ArrayList<>();
        boolean dirty = true;

        RopeGroup() {
            node.setShadowMode(RenderQueue.ShadowMode.Off);
        }
    }

    private static final class Span {
        final Vector3f from, to;
        final Geometry geometry;
        final boolean expansionOnly, observatoryOnly;
        final RopeGroup group;
        boolean initialized;

        Span(Vector3f from, Vector3f to, Geometry geometry, boolean expansionOnly, boolean observatoryOnly,
                RopeGroup group) {
            this.from = from;
            this.to = to;
            this.geometry = geometry;
            this.expansionOnly = expansionOnly;
            this.observatoryOnly = observatoryOnly;
            this.group = group;
        }
    }
}
