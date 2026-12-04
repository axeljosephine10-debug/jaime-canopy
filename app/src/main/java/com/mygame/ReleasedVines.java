package com.mygame;

import com.mygame.terrain.VineMesh;

import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Predicate;

/**
 * Short-lived decorative vines. They never participate in player movement or collision. All methods are
 * called on the render thread.
 */
final class ReleasedVines {
    static final int LIMIT = 8;
    static final float LIFETIME = 5f;
    private static final float FADE_TIME = 1.5f;
    private final Node node = new Node("released-vines");
    private final Material source;
    private final List<Released> vines = new ArrayList<>();

    ReleasedVines(Node parent, Material source) {
        this.source = source;
        parent.attachChild(node);
    }

    void release(Vector3f anchor, Vector3f end, Vector3f playerVelocity) {
        if (vines.size() == LIMIT) remove(vines.remove(0));
        Released vine = new Released();
        vine.anchor.set(anchor);
        vine.end.set(end);
        vine.velocity.set(playerVelocity).multLocal(.3f);
        if (vine.velocity.lengthSquared() > 64f) vine.velocity.normalizeLocal().multLocal(8f);
        vine.length = Math.max(.1f, end.distance(anchor));
        vine.material = source.clone();
        vine.material.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);
        vine.material.getAdditionalRenderState().setDepthWrite(false);
        vine.geometry = new Geometry("released-vine", vine.mesh);
        vine.geometry.setMaterial(vine.material);
        vine.geometry.setQueueBucket(RenderQueue.Bucket.Transparent);
        vine.geometry.setShadowMode(RenderQueue.ShadowMode.Off);
        vine.mesh.update(vine.end, vine.anchor, vine.length);
        node.attachChild(vine.geometry);
        vines.add(vine);
    }

    void update(float dt, Predicate<Vector3f> supported) {
        Iterator<Released> iterator = vines.iterator();
        while (iterator.hasNext()) {
            Released vine = iterator.next();
            vine.age += dt;
            if (vine.age >= LIFETIME || !supported.test(vine.anchor)) {
                remove(vine);
                iterator.remove();
                continue;
            }
            vine.velocity.y -= 9.8f * dt;
            vine.velocity.multLocal((float) Math.exp(-.65f * dt));
            vine.end.addLocal(vine.velocity.mult(dt));
            Vector3f offset = vine.end.subtract(vine.anchor);
            float distance = offset.length();
            if (distance > vine.length) {
                offset.divideLocal(distance);
                vine.end.set(vine.anchor).addLocal(offset.mult(vine.length));
                float outward = vine.velocity.dot(offset);
                if (outward > 0) vine.velocity.subtractLocal(offset.mult(outward));
            }
            float alpha = Math.min(1f, (LIFETIME - vine.age) / FADE_TIME);
            vine.material.setColor("BaseColor", new ColorRGBA(.45f, .75f, .32f, alpha));
            vine.mesh.update(vine.end, vine.anchor, vine.length);
        }
    }

    void clear() {
        for (Released vine : vines) remove(vine);
        vines.clear();
    }

    void setVisible(boolean visible) {
        node.setCullHint(visible ? Spatial.CullHint.Inherit : Spatial.CullHint.Always);
    }

    void cleanup() {
        clear();
        node.removeFromParent();
    }

    private void remove(Released vine) {
        vine.geometry.removeFromParent();
    }

    private static final class Released {
        final Vector3f anchor = new Vector3f(), end = new Vector3f(), velocity = new Vector3f();
        final VineMesh mesh = new VineMesh();
        Geometry geometry;
        Material material;
        float length, age;
    }
}
