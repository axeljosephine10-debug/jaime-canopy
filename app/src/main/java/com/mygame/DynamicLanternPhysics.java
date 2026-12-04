package com.mygame;

import com.mygame.terrain.VoxelScale;
import com.mygame.terrain.VoxelGeometry;

import com.mygame.player.PlayerDimensions;

import com.jme3.bullet.PhysicsSpace;
import com.jme3.bullet.collision.shapes.BoxCollisionShape;
import com.jme3.bullet.collision.shapes.CapsuleCollisionShape;
import com.jme3.bullet.collision.shapes.CollisionShape;
import com.jme3.bullet.collision.shapes.CompoundCollisionShape;
import com.jme3.bullet.collision.shapes.HullCollisionShape;
import com.jme3.bullet.objects.PhysicsRigidBody;
import com.jme3.math.Quaternion;
import com.jme3.math.Vector3f;
import java.util.HashMap;
import java.util.Iterator;
import java.util.HashSet;
import java.util.Set;
import java.util.Map;

/**
 * A small Bullet simulation for detached lanterns, with colliders only near those bodies. All methods are
 * called from the game thread, and the editable voxel grid remains authoritative.
 */
final class DynamicLanternPhysics {
    interface Voxels {
        int type(int x, int y, int z);
    }

    private static final int HORIZONTAL_RADIUS = 5, VERTICAL_RADIUS = 7, CHUNK_SIZE = 8;
    private final Voxels voxels;
    private final PhysicsSpace space = new PhysicsSpace();
    private final Map<Integer, PhysicsRigidBody> bodies = new HashMap<>();
    private final Map<Cell, TerrainBody> terrain = new HashMap<>();
    private final Map<Integer, Cell> centers = new HashMap<>();
    private final Set<Cell> changedChunks = new HashSet<>();
    private final CollisionShape[] shapes = new CollisionShape[15];
    private final BoxCollisionShape lampShape = new BoxCollisionShape(new Vector3f(.18f, .29f, .18f));
    private final PhysicsRigidBody player;
    private boolean dirty = true, terrainDirty;

    DynamicLanternPhysics(Voxels voxels) {
        this.voxels = voxels;
        space.setGravity(new Vector3f(0, -20f, 0));
        space.setAccuracy(1f / 120f);
        lampShape.setMargin(.005f);
        BoxCollisionShape cube = new BoxCollisionShape(new Vector3f(.25f, .25f, .25f));
        BoxCollisionShape slab = new BoxCollisionShape(new Vector3f(.25f, .125f, .25f));
        cube.setMargin(.005f);
        slab.setMargin(.005f);
        for (int type = 1; type < shapes.length; type++) {
            if (VoxelGeometry.ramp(type)) shapes[type] = ramp(type);
            else shapes[type] = VoxelGeometry.height(type) < VoxelScale.SIZE ? slab : cube;
        }
        player = new PhysicsRigidBody(new CapsuleCollisionShape(PlayerDimensions.RADIUS,
                Math.max(.01f, PlayerDimensions.HEIGHT - 2f * PlayerDimensions.RADIUS)), 0f);
        player.setKinematic(true);
        space.add(player);
    }

    private static CollisionShape ramp(int type) {
        float[] points = new float[24];
        int index = 0;
        for (int x = 0; x <= 1; x++) for (int z = 0; z <= 1; z++) {
            float worldX = x * VoxelScale.SIZE, worldZ = z * VoxelScale.SIZE;
            points[index++] = worldX - .25f;
            points[index++] = -.25f;
            points[index++] = worldZ - .25f;
            points[index++] = worldX - .25f;
            points[index++] = VoxelGeometry.rampHeight(type, 0, 0, worldX, worldZ) - .25f;
            points[index++] = worldZ - .25f;
        }
        HullCollisionShape result = new HullCollisionShape(points);
        result.setMargin(.005f);
        return result;
    }

    void add(int id, Vector3f center, Quaternion rotation, Vector3f linear, Vector3f angular) {
        remove(id);
        PhysicsRigidBody body = new PhysicsRigidBody(lampShape, .7f);
        body.setPhysicsLocation(center);
        body.setPhysicsRotation(rotation);
        body.setLinearVelocity(linear);
        body.setAngularVelocity(angular);
        body.setFriction(.65f);
        body.setRestitution(.08f);
        body.setDamping(.08f, .2f);
        body.setCcdMotionThreshold(.08f);
        body.setCcdSweptSphereRadius(.12f);
        space.add(body);
        bodies.put(id, body);
        dirty = true;
    }

    PhysicsRigidBody body(int id) {
        return bodies.get(id);
    }

    void impulse(int id, Vector3f impulse, Vector3f worldContact) {
        PhysicsRigidBody body = bodies.get(id);
        if (body == null) return;
        Vector3f offset = worldContact.subtract(body.getPhysicsLocation());
        body.applyImpulse(impulse, offset);
        Vector3f linear = body.getLinearVelocity(), angular = body.getAngularVelocity();
        if (linear.lengthSquared() > 400f) body.setLinearVelocity(linear.normalizeLocal().multLocal(20f));
        if (angular.lengthSquared() > 900f) body.setAngularVelocity(angular.normalizeLocal().multLocal(30f));
        body.activate();
    }

    void terrainChanged() {
        dirty = true;
        terrainDirty = true;
        // A sleeping lantern must wake when the voxel supporting it disappears.
        for (PhysicsRigidBody body : bodies.values()) body.activate();
    }

    void terrainChanged(int x, int y, int z) {
        Cell chunk = new Cell(Math.floorDiv(x, CHUNK_SIZE), Math.floorDiv(y, CHUNK_SIZE),
                Math.floorDiv(z, CHUNK_SIZE));
        if (!terrain.containsKey(chunk)) return;
        changedChunks.add(chunk);
        dirty = true;
        for (PhysicsRigidBody body : bodies.values()) body.activate();
    }

    void update(float dt, Vector3f playerFeet) {
        if (bodies.isEmpty()) return;
        player.setPhysicsLocation(playerFeet.add(0, PlayerDimensions.HEIGHT * .5f, 0));
        reconcileTerrain();
        space.update(Math.min(.05f, Math.max(0f, dt)), 8);
    }

    private void reconcileTerrain() {
        boolean changed = dirty || centers.size() != bodies.size();
        Map<Integer, Cell> nextCenters = new HashMap<>();
        for (Map.Entry<Integer, PhysicsRigidBody> entry : bodies.entrySet()) {
            Vector3f position = entry.getValue().getPhysicsLocation();
            Cell center = new Cell(VoxelScale.cell(position.x), VoxelScale.cell(position.y),
                    VoxelScale.cell(position.z));
            nextCenters.put(entry.getKey(), center);
            if (!center.equals(centers.get(entry.getKey()))) changed = true;
        }
        if (!changed) return;
        centers.clear();
        centers.putAll(nextCenters);
        dirty = false;
        Set<Cell> wanted = new HashSet<>();
        for (Cell center : centers.values())
            for (int x = Math.floorDiv(center.x - HORIZONTAL_RADIUS, CHUNK_SIZE); x <= Math
                    .floorDiv(center.x + HORIZONTAL_RADIUS, CHUNK_SIZE); x++)
                for (int y = Math.floorDiv(center.y - VERTICAL_RADIUS, CHUNK_SIZE); y <= Math
                        .floorDiv(center.y + VERTICAL_RADIUS, CHUNK_SIZE); y++)
                    for (int z = Math.floorDiv(center.z - HORIZONTAL_RADIUS, CHUNK_SIZE); z <= Math
                            .floorDiv(center.z + HORIZONTAL_RADIUS, CHUNK_SIZE); z++)
                        wanted.add(new Cell(x, y, z));
        Iterator<Map.Entry<Cell, TerrainBody>> iterator = terrain.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Cell, TerrainBody> entry = iterator.next();
            if (terrainDirty || changedChunks.contains(entry.getKey()) || !wanted.contains(entry.getKey())) {
                if (entry.getValue().body != null) space.remove(entry.getValue().body);
                iterator.remove();
            } else wanted.remove(entry.getKey());
        }
        terrainDirty = false;
        changedChunks.clear();
        for (Cell chunk : wanted) terrain.put(chunk, createTerrain(chunk));
    }

    /**
     * Group nearby static voxels into one compound rigid body per small spatial chunk.
     */
    private TerrainBody createTerrain(Cell chunk) {
        CompoundCollisionShape compound = new CompoundCollisionShape();
        int count = 0;
        int ox = chunk.x * CHUNK_SIZE, oy = chunk.y * CHUNK_SIZE, oz = chunk.z * CHUNK_SIZE;
        for (int x = 0; x < CHUNK_SIZE; x++)
            for (int y = 0; y < CHUNK_SIZE; y++) for (int z = 0; z < CHUNK_SIZE; z++) {
                int type = voxels.type(ox + x, oy + y, oz + z);
                if (type <= 0 || type >= shapes.length) continue;
                float centerY = y * VoxelScale.SIZE
                        + (VoxelGeometry.ramp(type) ? .25f : VoxelGeometry.height(type) * .5f);
                compound.addChildShape(shapes[type],
                        new Vector3f(x * VoxelScale.SIZE + .25f, centerY, z * VoxelScale.SIZE + .25f));
                count++;
            }
        if (count == 0) return new TerrainBody(0, null);
        PhysicsRigidBody body = new PhysicsRigidBody(compound, 0f);
        body.setPhysicsLocation(
                new Vector3f(ox * VoxelScale.SIZE, oy * VoxelScale.SIZE, oz * VoxelScale.SIZE));
        space.add(body);
        return new TerrainBody(count, body);
    }

    void remove(int id) {
        PhysicsRigidBody old = bodies.remove(id);
        if (old != null) {
            space.remove(old);
            dirty = true;
            if (bodies.isEmpty()) clear();
        }
    }

    void clear() {
        for (PhysicsRigidBody body : bodies.values()) space.remove(body);
        bodies.clear();
        for (TerrainBody body : terrain.values()) if (body.body != null) space.remove(body.body);
        terrain.clear();
        centers.clear();
        changedChunks.clear();
        dirty = true;
        terrainDirty = false;
    }

    void cleanup() {
        clear();
        space.remove(player);
        space.destroy();
    }

    private static final class TerrainBody {
        final int voxelCount;
        final PhysicsRigidBody body;

        TerrainBody(int voxelCount, PhysicsRigidBody body) {
            this.voxelCount = voxelCount;
            this.body = body;
        }
    }

    private static final class Cell {
        final int x, y, z;

        Cell(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        @Override
        public boolean equals(Object other) {
            if (!(other instanceof Cell)) return false;
            Cell c = (Cell) other;
            return x == c.x && y == c.y && z == c.z;
        }

        @Override
        public int hashCode() {
            return (x * 31 + y) * 31 + z;
        }
    }
}
