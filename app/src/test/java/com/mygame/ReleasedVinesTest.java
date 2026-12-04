package com.mygame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import org.junit.jupiter.api.Test;

class ReleasedVinesTest {
    @Test
    void hangsThenFadesAndExpiresWithoutChangingSourceMaterial() {
        Material source = new Material(TestAssets.ASSETS, "Common/MatDefs/Light/PBRLighting.j3md");
        source.setColor("BaseColor", new ColorRGBA(.45f, .75f, .32f, 1));
        Node root = new Node();
        ReleasedVines vines = new ReleasedVines(root, source);
        vines.release(new Vector3f(0, 10, 0), new Vector3f(5, 10, 0), new Vector3f(0, 0, 4));
        Node node = (Node) root.getChild("released-vines");
        assertEquals(1, node.getQuantity());
        Geometry geometry = (Geometry) node.getChild(0);
        float initialY = geometry.getMesh().getBound().getCenter().y;
        for (int i = 0; i < 10; i++) vines.update(.05f, p -> true);
        assertTrue(geometry.getMesh().getBound().getCenter().y < initialY);
        vines.update(3.75f, p -> true);
        ColorRGBA faded = (ColorRGBA) geometry.getMaterial().getParam("BaseColor").getValue();
        assertTrue(faded.a > 0 && faded.a < 1);
        assertEquals(1f, ((ColorRGBA) source.getParam("BaseColor").getValue()).a, .0001f);
        vines.update(1f, p -> true);
        assertEquals(0, node.getQuantity());
        vines.cleanup();
        assertEquals(0, root.getQuantity());
    }

    @Test
    void boundsCountAndRemovesUnsupportedVines() {
        Material source = new Material(TestAssets.ASSETS, "Common/MatDefs/Light/PBRLighting.j3md");
        Node root = new Node();
        ReleasedVines vines = new ReleasedVines(root, source);
        for (int i = 0; i < ReleasedVines.LIMIT + 3; i++)
            vines.release(new Vector3f(i, 10, 0), new Vector3f(i, 8, 0), new Vector3f());
        Node node = (Node) root.getChild("released-vines");
        assertEquals(ReleasedVines.LIMIT, node.getQuantity());
        vines.update(.01f, p -> p.x != 3);
        assertEquals(ReleasedVines.LIMIT - 1, node.getQuantity());
        vines.clear();
        assertEquals(0, node.getQuantity());
    }
}
