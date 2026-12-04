package com.mygame;

import static org.junit.jupiter.api.Assertions.*;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.material.Material;
import com.jme3.scene.Node;
import org.junit.jupiter.api.Test;

class VillageRopesTest {
    @Test
    void removingAndRestoringAPostUpdatesOnlyItsAttachedSpans() {
        Node scene = new Node();
        Material material = new Material(new DesktopAssetManager(true), "Common/MatDefs/Misc/Unshaded.j3md");
        VillageRopes ropes = new VillageRopes(scene, material);
        Node root = (Node) scene.getChild("village-ropes");
        ropes.refresh(point -> true);
        long total = ropes.visibleSpanCount();
        assertTrue(total > 6);
        ropes.refresh(point -> !(point.x == 14.25f && point.z == -1.75f));
        long visible = ropes.visibleSpanCount();
        assertEquals(total - 2, visible);
        ropes.refresh(point -> true);
        assertEquals(total, ropes.visibleSpanCount());
        ropes.cleanup();
        assertNull(scene.getChild("village-ropes"));
    }

    @Test
    void workshopRopesRequireExpansionAndBothPosts() {
        Node scene = new Node();
        Material material = new Material(new DesktopAssetManager(true), "Common/MatDefs/Misc/Unshaded.j3md");
        VillageRopes ropes = new VillageRopes(scene, material);
        Node root = (Node) scene.getChild("village-ropes");
        ropes.refresh(point -> true);
        long baseline = ropes.visibleSpanCount();
        ropes.setExpansionEnabled(true);
        ropes.refresh(point -> true);
        assertEquals(baseline + 8, ropes.visibleSpanCount());
        ropes.refresh(point -> !(point.x == 81.75f && point.z == 4.25f));
        assertEquals(baseline + 6, ropes.visibleSpanCount());
        ropes.setExpansionEnabled(false);
        ropes.refresh(point -> true);
        assertEquals(baseline, ropes.visibleSpanCount());
    }

    @Test
    void observatoryRopesRequireTheirVersionAndBothPosts() {
        Node scene = new Node();
        Material material = new Material(new DesktopAssetManager(true), "Common/MatDefs/Misc/Unshaded.j3md");
        VillageRopes ropes = new VillageRopes(scene, material);
        Node root = (Node) scene.getChild("village-ropes");
        ropes.setExpansionEnabled(true);
        ropes.refresh(point -> true);
        long baseline = ropes.visibleSpanCount();
        ropes.setObservatoryEnabled(true);
        ropes.refresh(point -> true);
        assertEquals(baseline + 8, ropes.visibleSpanCount());
        ropes.refresh(point -> !(point.x == -67.75f && point.z == -5.75f));
        assertEquals(baseline + 7, ropes.visibleSpanCount());
        ropes.setObservatoryEnabled(false);
        ropes.refresh(point -> true);
        assertEquals(baseline, ropes.visibleSpanCount());
    }
}
