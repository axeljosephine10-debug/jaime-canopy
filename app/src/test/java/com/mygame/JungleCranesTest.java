package com.mygame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.material.Material;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import org.junit.jupiter.api.Test;

class JungleCranesTest {
    @Test
    void removedSupportHidesCraneAndItsMastColliderWithoutTrappingRestoredPlayer() {
        Node scene = new Node();
        Material material = new Material(new DesktopAssetManager(true), "Common/MatDefs/Misc/Unshaded.j3md");
        JungleCranes cranes = new JungleCranes(scene, material, material, material);
        Node root = (Node) scene.getChild("jungle-cranes");
        Vector3f inside = new Vector3f(28.5f, 14f, -3.5f);
        Vector3f outside = new Vector3f(25f, 14f, -3.5f);
        cranes.refresh(point -> true);
        cranes.updateColliders(outside, 1.65f);
        assertTrue(cranes.collision(inside, 1.65f));
        assertFalse(cranes.collision(inside.add(0, 5.31f, 0), 1.65f));
        cranes.refresh(point -> point.x != 28.5f);
        assertEquals(Spatial.CullHint.Always, root.getChild(0).getLocalCullHint());
        assertEquals(Spatial.CullHint.Inherit, root.getChild(1).getLocalCullHint());
        assertFalse(cranes.collision(inside, 1.65f));
        cranes.refresh(point -> true);
        cranes.resetColliders();
        cranes.updateColliders(inside, 1.65f);
        assertFalse(cranes.collision(inside, 1.65f));
        cranes.updateColliders(outside, 1.65f);
        assertTrue(cranes.collision(inside, 1.65f));
        cranes.cleanup();
        assertNull(scene.getChild("jungle-cranes"));
    }

    @Test
    void visibleMastBlocksConstructionButNotItsSupportingFloor() {
        Node scene = new Node();
        Material material = new Material(new DesktopAssetManager(true), "Common/MatDefs/Misc/Unshaded.j3md");
        JungleCranes cranes = new JungleCranes(scene, material, material, material);
        cranes.refresh(point -> true);
        assertTrue(cranes.blocksPlacement(1, 57, 28, -7));
        assertFalse(cranes.blocksPlacement(1, 57, 27, -7));
        assertFalse(cranes.blocksPlacement(1, 54, 28, -7));
        cranes.refresh(point -> false);
        assertFalse(cranes.blocksPlacement(1, 57, 28, -7));
        cranes.cleanup();
    }

    @Test
    void workshopCraneRespectsVersionSupportAndExistingConstruction() {
        Node scene = new Node();
        Material material = new Material(new DesktopAssetManager(true), "Common/MatDefs/Misc/Unshaded.j3md");
        JungleCranes cranes = new JungleCranes(scene, material, material, material);
        Node root = (Node) scene.getChild("jungle-cranes");
        Spatial workshop = root.getChild(2);
        cranes.refresh(point -> point.y < 14f);
        assertEquals(Spatial.CullHint.Always, workshop.getLocalCullHint());
        cranes.setExpansionEnabled(true);
        cranes.refresh(point -> point.y < 14f);
        assertEquals(Spatial.CullHint.Inherit, workshop.getLocalCullHint());
        Vector3f inside = new Vector3f(88.25f, 14f, 4.75f);
        cranes.updateColliders(new Vector3f(85f, 14f, 3f), 1.65f);
        assertTrue(cranes.collision(inside, 1.65f));
        assertTrue(cranes.blocksPlacement(1, 176, 28, 9));
        assertFalse(cranes.blocksPlacement(1, 176, 27, 9));
        cranes.refresh(point -> point.y < 14f || (point.x > 88f && point.x < 88.5f && point.y > 15f
                && point.y < 16f && point.z > 4.5f && point.z < 5f));
        assertEquals(Spatial.CullHint.Always, workshop.getLocalCullHint());
        assertFalse(cranes.collision(inside, 1.65f));
        cranes.refresh(point -> point.y < 14f);
        cranes.resetColliders();
        cranes.updateColliders(inside, 1.65f);
        assertFalse(cranes.collision(inside, 1.65f));
        cranes.updateColliders(new Vector3f(85f, 14f, 3f), 1.65f);
        assertTrue(cranes.collision(inside, 1.65f));
        cranes.setExpansionEnabled(false);
        cranes.refresh(point -> point.y < 14f);
        assertEquals(Spatial.CullHint.Always, workshop.getLocalCullHint());
    }
}
