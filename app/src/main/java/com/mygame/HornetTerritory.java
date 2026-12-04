package com.mygame;

import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;

/**
 * A local patrol, limited pursuit, and deliberate return to the saved nest.
 */
final class HornetTerritory {
    enum Mode {
        PATROL, CHASE, RETURN
    }

    private static final float DETECTION = 9f, PLAYER_LEASH = 14f, HORNET_LEASH = 16f;
    private static final float MAX_CHASE = 12f, COOLDOWN = 3f;
    private final Vector3f home;
    private final float phase;
    private Mode mode = Mode.PATROL;
    private float time, chaseRemaining, cooldown;

    HornetTerritory(Vector3f home) {
        this.home = home;
        phase = Math.floorMod(Float.floatToIntBits(home.x) ^ Float.floatToIntBits(home.z), 628) / 100f;
    }

    Vector3f target(Vector3f at, Vector3f player, float dt) {
        float step = Math.max(0, dt);
        time += step;
        cooldown = Math.max(0, cooldown - step);
        if (mode == Mode.CHASE) {
            chaseRemaining -= step;
            if (chaseRemaining <= 0 || player.distanceSquared(home) > PLAYER_LEASH * PLAYER_LEASH
                    || at.distanceSquared(home) > HORNET_LEASH * HORNET_LEASH)
                mode = Mode.RETURN;
        }
        if (mode == Mode.RETURN && at.distanceSquared(home) < 1f) {
            mode = Mode.PATROL;
            cooldown = COOLDOWN;
        }
        if (mode == Mode.PATROL && cooldown <= 0 && at.distanceSquared(player) < DETECTION * DETECTION
                && player.distanceSquared(home) <= PLAYER_LEASH * PLAYER_LEASH) {
            mode = Mode.CHASE;
            chaseRemaining = MAX_CHASE;
        }
        if (mode == Mode.CHASE) return player;
        if (mode == Mode.RETURN) return home;
        float angle = phase + time * .24f;
        return home.add(FastMath.cos(angle) * 2f, .35f * FastMath.sin(angle * .7f), FastMath.sin(angle) * 2f);
    }

    float speed() {
        return mode == Mode.CHASE ? 3f : mode == Mode.RETURN ? 2.2f : 1.15f;
    }

    boolean attacking() {
        return mode == Mode.CHASE;
    }

    Mode mode() {
        return mode;
    }
}
