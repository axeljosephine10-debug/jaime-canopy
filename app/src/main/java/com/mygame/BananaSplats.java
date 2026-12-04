package com.mygame;

import com.jme3.material.Material;
import com.jme3.math.Quaternion;
import com.jme3.math.Vector3f;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Sphere;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Predicate;

/**
 * Bounded, noninteractive banana splats, owned by the game render thread.
 */
final class BananaSplats {
    static final int LIMIT = 128;
    private final Node world;
    private final Material peel, flesh;
    private final Sphere sphere = new Sphere(10, 14, 1);
    private final List<Mark> marks = new ArrayList<>();

    BananaSplats(Node world, Material peel, Material flesh) {
        this.world = world;
        this.peel = peel;
        this.flesh = flesh;
    }

    /**
     * A surface mark remains attached to its supporting voxel until it is removed.
     */
    void surface(Vector3f contact, Vector3f normal, Vector3f support) {
        add(world, contact, normal, support);
    }

    /**
     * A hornet mark follows the enemy's translation and rotation for as long as it exists.
     */
    void enemy(Node enemy, Vector3f contact, Vector3f normal) {
        Vector3f local = enemy.worldToLocal(contact, null);
        Vector3f localNormal = enemy.getWorldRotation().inverse().mult(normal);
        add(enemy, local, localNormal, null);
    }

    private void add(Node parent, Vector3f contact, Vector3f normal, Vector3f support) {
        if (marks.size() == LIMIT) remove(marks.remove(0));
        Node splat = new Node("banana-splat");
        splat.setLocalTranslation(contact.add(normal.mult(.025f)));
        Vector3f direction = normal.normalize();
        Vector3f axis = Vector3f.UNIT_Y.cross(direction);
        float dot = Math.max(-1f, Math.min(1f, Vector3f.UNIT_Y.dot(direction)));
        if (axis.lengthSquared() < .00001f) axis.set(Vector3f.UNIT_X);
        splat.setLocalRotation(
                new Quaternion().fromAngleNormalAxis((float) Math.acos(dot), axis.normalizeLocal()));
        blob(splat, flesh, 0, 0, .20f, .025f, .13f);
        blob(splat, peel, -.13f, -.06f, .13f, .02f, .065f);
        blob(splat, peel, .13f, .045f, .12f, .02f, .055f);
        parent.attachChild(splat);
        marks.add(new Mark(splat, parent, support));
    }

    private void blob(Node parent, Material material, float x, float z, float sx, float sy, float sz) {
        Geometry blob = new Geometry("banana-splat-piece", sphere);
        blob.setMaterial(material);
        blob.setLocalTranslation(x, 0, z);
        blob.setLocalScale(sx, sy, sz);
        blob.setShadowMode(RenderQueue.ShadowMode.Off);
        parent.attachChild(blob);
    }

    void update(float dt, Predicate<Vector3f> supported) {
        Iterator<Mark> iterator = marks.iterator();
        while (iterator.hasNext()) {
            Mark mark = iterator.next();
            if ((mark.support != null && !supported.test(mark.support))
                    || (mark.parent != world && mark.parent.getParent() == null)) {
                remove(mark);
                iterator.remove();
            }
        }
    }

    void clear() {
        for (Mark mark : marks) remove(mark);
        marks.clear();
    }

    private void remove(Mark mark) {
        mark.node.removeFromParent();
    }

    private static final class Mark {
        final Node node, parent;
        final Vector3f support;

        Mark(Node node, Node parent, Vector3f support) {
            this.node = node;
            this.parent = parent;
            this.support = support == null ? null : support.clone();
        }
    }
}
