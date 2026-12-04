package com.mygame;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import org.junit.jupiter.api.Test;

class HeartMeterTest {
    @Test
    void reflectsFullPartialAndEmptyHealth() {
        Node root = new Node();
        HeartMeter meter = new HeartMeter(TestAssets.ASSETS, root);
        meter.update(75, 400);
        Node hearts = (Node) root.getChild("health-hearts");
        assertEquals(1f, ((Geometry) hearts.getChild("heart-fill-6")).getLocalScale().x, .0001f);
        assertEquals(.5f, ((Geometry) hearts.getChild("heart-fill-7")).getLocalScale().x, .0001f);
        assertEquals(Spatial.CullHint.Always, hearts.getChild("heart-fill-8").getLocalCullHint());
        meter.update(100, 400);
        assertEquals(Spatial.CullHint.Inherit, hearts.getChild("heart-fill-9").getLocalCullHint());
        meter.update(0, 400);
        assertEquals(Spatial.CullHint.Always, hearts.getChild("heart-fill-0").getLocalCullHint());
    }
}
