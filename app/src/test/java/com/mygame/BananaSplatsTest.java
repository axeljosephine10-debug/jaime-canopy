package com.mygame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.material.Material;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import org.junit.jupiter.api.Test;

class BananaSplatsTest {
    @Test
    void surfaceAndEnemyMarksAreBoundedAndFollowTheirOwners() {
        Node world = new Node("world");
        Material material = new Material(new DesktopAssetManager(true), "Common/MatDefs/Misc/Unshaded.j3md");
        BananaSplats splats = new BananaSplats(world, material, material);
        Vector3f p = new Vector3f(1, 2, 3);
        splats.surface(p, Vector3f.UNIT_Y, p);
        Node surface = (Node) world.getChild("banana-splat");
        assertNotNull(surface);
        splats.update(1, point -> false);
        assertNull(surface.getParent());
        Node enemy = new Node("hornet");
        world.attachChild(enemy);
        world.updateGeometricState();
        splats.enemy(enemy, p, Vector3f.UNIT_Y);
        Node mark = (Node) enemy.getChild("banana-splat");
        assertNotNull(mark);
        enemy.setLocalTranslation(4, 0, 0);
        world.updateGeometricState();
        assertEquals(5f, mark.getWorldTranslation().x, .0001f);
        enemy.removeFromParent();
        splats.update(1, point -> true);
        assertNull(mark.getParent());
        for (int i = 0; i < BananaSplats.LIMIT + 3; i++) splats.surface(p, Vector3f.UNIT_Y, p);
        assertEquals(BananaSplats.LIMIT, world.getQuantity());
        splats.update(1000f, point -> true);
        assertEquals(BananaSplats.LIMIT, world.getQuantity());
        splats.clear();
        assertEquals(0, world.getQuantity());
    }
}
