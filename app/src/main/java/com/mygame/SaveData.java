package com.mygame;

import com.jme3.math.Vector3f;
import com.jme3.math.Quaternion;
import java.util.ArrayList;
import java.util.List;

/**
 * A snapshot of gameplay data, independent of live engine objects.
 */
final class SaveData {
    static final int CURRENT_WORLD_VERSION = 11;
    static final float BANANA_REGROW_SECONDS = 45f;
    int worldVersion = CURRENT_WORLD_VERSION;
    final List<Edit> edits = new ArrayList<>();
    final List<Vector3f> pickups = new ArrayList<>();
    final List<RegrowingPickup> regrowingPickups = new ArrayList<>();
    final List<PlantAnchor> plantAnchors = new ArrayList<>();
    boolean legacyPickups;
    final List<Enemy> enemies = new ArrayList<>();
    final List<Lantern> lanterns = new ArrayList<>();
    Vector3f position, direction;
    int health, bananas, logs, leaves, planks, selected, kills;
    int paleLogs, warmLeaves;
    int palePlanks, thatch;
    boolean slabSelected, rampSelected, ended, victoryContinued;
    int rampFacing;

    /**
     * A detached lantern, or one that fell out of the world.
     */
    static final class Lantern {
        final int id;
        final boolean lost;
        final Vector3f center, linear, angular;
        final Quaternion rotation;

        Lantern(int id, boolean lost, Vector3f center, Quaternion rotation, Vector3f linear,
                Vector3f angular) {
            this.id = id;
            this.lost = lost;
            this.center = center == null ? null : center.clone();
            this.rotation = rotation == null ? null : rotation.clone();
            this.linear = linear == null ? null : linear.clone();
            this.angular = angular == null ? null : angular.clone();
        }
    }

    static final class Edit {
        final int x, y, z, type;

        Edit(int x, int y, int z, int type) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.type = type;
        }
    }

    static final class Enemy {
        final Vector3f position, home;
        final int health;

        Enemy(Vector3f position, Vector3f home, int health) {
            this.position = position.clone();
            this.home = home.clone();
            this.health = health;
        }
    }

    static final class PlantAnchor {
        final Vector3f position, offset;

        PlantAnchor(Vector3f position, Vector3f offset) {
            this.position = position.clone();
            this.offset = offset.clone();
        }
    }

    static final class RegrowingPickup {
        final Vector3f position;
        final float seconds;

        RegrowingPickup(Vector3f position, float seconds) {
            this.position = position.clone();
            this.seconds = seconds;
        }
    }
}
