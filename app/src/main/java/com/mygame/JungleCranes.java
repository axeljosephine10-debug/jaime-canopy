package com.mygame;

import com.mygame.terrain.VoxelGeometry;
import com.mygame.terrain.VineMesh;

import com.mygame.player.PlayerDimensions;

import com.jme3.material.Material;
import com.jme3.math.FastMath;
import com.jme3.math.Quaternion;
import com.jme3.math.Vector3f;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.shape.Cylinder;
import com.jme3.scene.shape.Torus;
import com.jme3.util.mikktspace.MikktspaceTangentGenerator;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Decorative branch-mounted lifting gear, tied to editable porch supports.
 */
final class JungleCranes {
    private final Node root = new Node("jungle-cranes");
    private final List<Crane> cranes = new ArrayList<>();
    private final Mesh beam = new Cylinder(2, 14, 1, 1, true);
    private final Mesh wheel = new Torus(12, 24, .085f, .34f);
    private final Material wood, rope, dark;
    private boolean expansionEnabled;

    JungleCranes(Node parent, Material wood, Material rope, Material dark) {
        this.wood = wood;
        this.rope = rope;
        this.dark = dark;
        MikktspaceTangentGenerator.generate(beam);
        MikktspaceTangentGenerator.generate(wheel);
        parent.attachChild(root);
        add(new Vector3f(28.5f, 14f, -3.5f), -1, false);
        add(new Vector3f(6.5f, 14f, 20.5f), -1, false);
        add(new Vector3f(88.25f, 14f, 4.75f), 1, true);
    }

    void setExpansionEnabled(boolean enabled) {
        expansionEnabled = enabled;
    }

    private void add(Vector3f origin, int direction, boolean expansionOnly) {
        Node crane = new Node("branch-crane");
        root.attachChild(crane);
        crane.setLocalTranslation(origin);
        crane.setShadowMode(RenderQueue.ShadowMode.Receive);
        Node frame = new Node("crane-frame");
        Node cords = new Node("crane-cords");
        cords.setShadowMode(RenderQueue.ShadowMode.Off);
        Vector3f mastBase = new Vector3f(0, 0, 0);
        Vector3f mastTop = new Vector3f(0, 5.3f, 0);
        Vector3f tip = new Vector3f(0, 4.65f, direction * 5.2f);
        beam(frame, mastBase, mastTop, .18f, wood);
        beam(frame, new Vector3f(0, 3.65f, .3f), tip, .15f, wood);
        beam(frame, new Vector3f(0, 1.15f, 0), new Vector3f(0, 4.1f, direction * 2.4f), .095f, wood);
        beam(frame, new Vector3f(-.7f, .12f, 0), new Vector3f(.7f, .12f, 0), .12f, wood);
        beam(frame, new Vector3f(0, .12f, -.7f), new Vector3f(0, .12f, .7f), .12f, wood);
        // A winding drum and hand crank make the lift legible at porch level.
        beam(frame, new Vector3f(-.48f, 1.65f, .05f), new Vector3f(.48f, 1.65f, .05f), .24f, wood);
        for (float x : new float[] { -.36f, -.18f, 0, .18f, .36f }) {
            Geometry coil = new Geometry("crane-winch-coil", wheel);
            coil.setMaterial(rope);
            coil.setLocalTranslation(x, 1.65f, .05f);
            coil.setLocalScale(.78f);
            coil.rotate(0, FastMath.HALF_PI, 0);
            frame.attachChild(coil);
        }
        beam(frame, new Vector3f(.5f, 1.65f, .05f), new Vector3f(.58f, 2.15f, .25f), .045f, dark);
        beam(frame, new Vector3f(.58f, 2.15f, .25f), new Vector3f(.82f, 2.15f, .25f), .07f, wood);
        Geometry pulley = new Geometry("crane-pulley", wheel);
        pulley.setMaterial(wood);
        pulley.setLocalTranslation(tip);
        pulley.rotate(0, FastMath.HALF_PI, 0);
        frame.attachChild(pulley);
        beam(frame, tip.add(-.16f, 0, 0), tip.add(.16f, 0, 0), .08f, dark);
        rope(cords, mastTop.add(0, -.05f, 0), tip.add(0, .22f, 0), .12f);
        rope(cords, tip.add(0, -.22f, 0), tip.add(0, -3.25f, 0), .04f);
        // The basket's rim is 0.13 m above its local origin at this scale.
        for (float x : new float[] { -.18f, .18f })
            for (float z : new float[] { -.13f, .13f })
                rope(cords, tip.add(0, -3.25f, 0), tip.add(x, -3.57f, z), .01f);
        // Each crane is a small, independently culled static assembly. Keep its
        // non-shadowing ropes separate from the shadow-casting frame.
        frame.updateGeometricState();
        cords.updateGeometricState();
        if (!Boolean.getBoolean("jaimecanopy.unbatchedCranes")) {
            jme3tools.optimize.GeometryBatchFactory.optimize(frame, false);
            jme3tools.optimize.GeometryBatchFactory.optimize(cords, false);
        }
        crane.attachChild(frame);
        crane.attachChild(cords);
        Node cargo = new Node("crane-cargo");
        cargo.setLocalTranslation(tip.add(0, -3.7f, 0));
        crane.attachChild(cargo);
        cranes.add(new Crane(origin.add(0, -.02f, 0), crane, cargo, expansionOnly, direction));
    }

    private void beam(Node parent, Vector3f from, Vector3f to, float radius, Material material) {
        Vector3f delta = to.subtract(from);
        Geometry part = new Geometry("crane-timber", beam);
        part.setMaterial(material);
        part.setLocalTranslation(from.add(to).multLocal(.5f));
        Vector3f up = Math.abs(delta.normalize().dot(Vector3f.UNIT_Y)) > .95f ? Vector3f.UNIT_X
                                                                              : Vector3f.UNIT_Y;
        part.setLocalRotation(new Quaternion().lookAt(delta.normalize(), up));
        part.setLocalScale(radius, radius, delta.length());
        parent.attachChild(part);
    }

    private void rope(Node parent, Vector3f from, Vector3f to, float slack) {
        VineMesh mesh = new VineMesh(.032f);
        mesh.update(from, to, from.distance(to) + slack);
        mesh.setStatic();
        Geometry cord = new Geometry("crane-rope", mesh);
        cord.setMaterial(rope);
        cord.setShadowMode(RenderQueue.ShadowMode.Off);
        parent.attachChild(cord);
    }

    void installBasket(Spatial prototype, Spatial fruitPrototype) {
        for (Crane crane : cranes) {
            Spatial basket = prototype.clone(false);
            basket.setName("suspended-basket");
            basket.setLocalScale(1.15f);
            crane.cargo.attachChild(basket);
            if (fruitPrototype != null) for (int i = 0; i < 2; i++) {
                Spatial fruit = fruitPrototype.clone(false);
                fruit.setName("basket-banana");
                Node item = new Node("cargo-fruit");
                item.attachChild(fruit);
                item.setLocalTranslation((i - .5f) * .1f, .14f, 0);
                item.rotate(0, i == 0 ? -.35f : .45f, 0);
                crane.cargo.attachChild(item);
            }
        }
    }

    void refresh(Predicate<Vector3f> support) {
        for (Crane crane : cranes) {
            boolean visible = (!crane.expansionOnly || expansionEnabled) && support.test(crane.support);
            if (visible && crane.expansionOnly) visible = hasClearance(crane, support);
            crane.node.setCullHint(visible ? Spatial.CullHint.Inherit : Spatial.CullHint.Always);
            if (crane.node.getLocalCullHint() == Spatial.CullHint.Always) crane.colliderEnabled = false;
        }
    }

    /**
     * Avoid spawning the added rig through edits in an existing expanded save.
     */
    private boolean hasClearance(Crane crane, Predicate<Vector3f> solid) {
        Vector3f origin = crane.node.getLocalTranslation();
        for (float y = .25f; y <= 5.25f; y += .5f)
            for (float dx : new float[] { -.12f, .12f })
                for (float dz : new float[] { -.12f, .12f })
                    if (solid.test(origin.add(dx, y, dz))) return false;
        for (int i = 0; i <= 10; i++) {
            float t = i / 10f;
            float y = 3.65f + t, z = .3f + t * (crane.direction * 5.2f - .3f);
            for (float dx : new float[] { -.12f, .12f }) if (solid.test(origin.add(dx, y, z))) return false;
        }
        return true;
    }

    /**
     * Arm a mast only after the player has exited it, including after loading an old save.
     */
    void updateColliders(Vector3f player, float height) {
        for (Crane crane : cranes) {
            if (crane.node.getLocalCullHint() == Spatial.CullHint.Always) crane.colliderEnabled = false;
            else if (!intersects(crane, player, height)) crane.colliderEnabled = true;
        }
    }

    void resetColliders() {
        for (Crane crane : cranes) crane.colliderEnabled = false;
    }

    boolean collision(Vector3f player, float height) {
        for (Crane crane : cranes)
            if (crane.colliderEnabled && intersects(crane, player, height)) return true;
        return false;
    }

    boolean blocksPlacement(int type, int x, int y, int z) {
        for (Crane crane : cranes) {
            if (crane.node.getLocalCullHint() == Spatial.CullHint.Always) continue;
            Vector3f p = crane.node.getLocalTranslation();
            if (VoxelGeometry.intersectsBox(type, x, y, z, p.x - .18f, p.y, p.z - .18f, p.x + .18f,
                    p.y + 5.3f, p.z + .18f))
                return true;
        }
        return false;
    }

    private boolean intersects(Crane crane, Vector3f player, float height) {
        Vector3f center = crane.node.getLocalTranslation();
        float reach = PlayerDimensions.RADIUS + .18f;
        float dx = player.x - center.x, dz = player.z - center.z;
        return dx * dx + dz * dz < reach * reach && player.y + height > center.y
                && player.y < center.y + 5.3f;
    }

    void cleanup() {
        root.removeFromParent();
        cranes.clear();
    }

    private static final class Crane {
        final Vector3f support;
        final Node node, cargo;
        final boolean expansionOnly;
        final int direction;
        boolean colliderEnabled;

        Crane(Vector3f support, Node node, Node cargo, boolean expansionOnly, int direction) {
            this.support = support;
            this.node = node;
            this.cargo = cargo;
            this.expansionOnly = expansionOnly;
            this.direction = direction;
        }
    }
}
