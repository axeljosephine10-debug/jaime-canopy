package com.mygame;

import static org.junit.jupiter.api.Assertions.*;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.bounding.BoundingBox;
import com.jme3.material.Material;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import org.junit.jupiter.api.Test;

class DecorationBatchingTest {
    private static class Measure {
        final int geometries, triangles;
        final BoundingBox bounds;

        Measure(int geometries, int triangles, BoundingBox bounds) {
            this.geometries = geometries;
            this.triangles = triangles;
            this.bounds = bounds;
        }
    }

    private Measure measure(Node root) {
        ((Node) root.getParent()).updateGeometricState();
        int[] counts = new int[2];
        root.depthFirstTraversal(spatial -> {
            if (spatial instanceof Geometry) {
                Geometry geometry = (Geometry) spatial;
                counts[0]++;
                counts[1] += geometry.getMesh().getTriangleCount();
            }
        });
        return new Measure(counts[0], counts[1], (BoundingBox) root.getWorldBound().clone());
    }

    private void sameShape(Measure before, Measure after) {
        assertEquals(before.triangles, after.triangles);
        assertTrue(after.geometries < before.geometries);
        assertEquals(before.bounds.getCenter().x, after.bounds.getCenter().x, .001f);
        assertEquals(before.bounds.getCenter().y, after.bounds.getCenter().y, .001f);
        assertEquals(before.bounds.getCenter().z, after.bounds.getCenter().z, .001f);
        assertEquals(before.bounds.getXExtent(), after.bounds.getXExtent(), .001f);
        assertEquals(before.bounds.getYExtent(), after.bounds.getYExtent(), .001f);
        assertEquals(before.bounds.getZExtent(), after.bounds.getZExtent(), .001f);
    }

    @Test
    void batchesKeepCraneAndRopeGeometryInPlace() {
        Material mat = new Material(new DesktopAssetManager(true), "Common/MatDefs/Misc/Unshaded.j3md");
        String craneOption = System.getProperty("jaimecanopy.unbatchedCranes");
        String ropeOption = System.getProperty("jaimecanopy.unbatchedRopes");
        try {
            System.setProperty("jaimecanopy.unbatchedCranes", "true");
            System.setProperty("jaimecanopy.unbatchedRopes", "true");
            Node unbatched = new Node();
            new JungleCranes(unbatched, mat, mat, mat);
            VillageRopes oldRopes = new VillageRopes(unbatched, mat);
            oldRopes.setExpansionEnabled(true);
            oldRopes.setObservatoryEnabled(true);
            oldRopes.refresh(point -> true);
            Measure oldCranes = measure((Node) unbatched.getChild("jungle-cranes"));
            Measure oldCord = measure((Node) unbatched.getChild("village-ropes"));
            System.clearProperty("jaimecanopy.unbatchedCranes");
            System.clearProperty("jaimecanopy.unbatchedRopes");
            Node batched = new Node();
            new JungleCranes(batched, mat, mat, mat);
            VillageRopes newRopes = new VillageRopes(batched, mat);
            newRopes.setExpansionEnabled(true);
            newRopes.setObservatoryEnabled(true);
            newRopes.refresh(point -> true);
            sameShape(oldCranes, measure((Node) batched.getChild("jungle-cranes")));
            sameShape(oldCord, measure((Node) batched.getChild("village-ropes")));
            assertEquals(oldRopes.visibleSpanCount(), newRopes.visibleSpanCount());
        } finally {
            restore("jaimecanopy.unbatchedCranes", craneOption);
            restore("jaimecanopy.unbatchedRopes", ropeOption);
        }
    }

    private void restore(String key, String value) {
        if (value == null) System.clearProperty(key);
        else System.setProperty(key, value);
    }
}
