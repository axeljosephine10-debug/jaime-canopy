package com.mygame;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.control.BillboardControl;
import com.jme3.scene.shape.Quad;

/**
 * A short-lived, occluded health indicator shown only after a successful hit.
 */
final class HornetHealthIndicator {
    private final Node root = new Node("hornet-health");
    private final Geometry[] segments = new Geometry[3];
    private float remaining;

    HornetHealthIndicator(AssetManager assets, Node parent) {
        Material background = material(assets, new ColorRGBA(.045f, .025f, .012f, 1));
        Material fill = material(assets, new ColorRGBA(1f, .69f, .12f, 1));
        Geometry panel = new Geometry("health-background", new Quad(.68f, .09f));
        panel.setMaterial(background);
        panel.setLocalTranslation(-.34f, 0, 0);
        root.attachChild(panel);
        for (int i = 0; i < segments.length; i++) {
            segments[i] = new Geometry("health-segment", new Quad(.19f, .05f));
            segments[i].setMaterial(fill);
            segments[i].setLocalTranslation(-.30f + i * .205f, .02f, .002f);
            root.attachChild(segments[i]);
        }
        root.setLocalTranslation(0, .52f, 0);
        root.setShadowMode(RenderQueue.ShadowMode.Off);
        BillboardControl billboard = new BillboardControl();
        billboard.setAlignment(BillboardControl.Alignment.Screen);
        root.addControl(billboard);
        root.setCullHint(Spatial.CullHint.Always);
        parent.attachChild(root);
    }

    private static Material material(AssetManager assets, ColorRGBA color) {
        Material result = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        result.setColor("Color", color);
        return result;
    }

    void show(int hp) {
        remaining = 2f;
        for (int i = 0; i < segments.length; i++)
            segments[i].setCullHint(i < hp ? Spatial.CullHint.Inherit : Spatial.CullHint.Always);
        root.setCullHint(Spatial.CullHint.Inherit);
    }

    void update(float dt) {
        if (remaining <= 0) return;
        remaining = Math.max(0, remaining - dt);
        if (remaining == 0) root.setCullHint(Spatial.CullHint.Always);
    }
}
