package com.mygame;

import com.jme3.math.Vector3f;
import java.util.function.Function;

/**
 * Samples a projectile's complete movement in order, rather than only its endpoint.
 */
final class ProjectileSweep {
    private static final float MAX_STEP = .05f;

    private ProjectileSweep() {
    }

    /**
     * Returns the first collision reported by the caller, including at the starting point.
     */
    static <T> T firstHit(Vector3f start, Vector3f end, Function<Vector3f, T> collision) {
        Vector3f delta = end.subtract(start);
        int steps = Math.max(1, (int) Math.ceil(delta.length() / MAX_STEP));
        Vector3f point = new Vector3f();
        for (int i = 0; i <= steps; i++) {
            point.set(delta).multLocal(i / (float) steps).addLocal(start);
            T hit = collision.apply(point);
            if (hit != null) return hit;
        }
        return null;
    }
}
