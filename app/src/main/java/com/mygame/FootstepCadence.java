package com.mygame;

/**
 * Tracks actual grounded travel, independent of frame rate.
 */
final class FootstepCadence {
    private static final float STRIDE = 1.35f;
    private float travelled;

    boolean advance(float distance, boolean grounded, boolean walking) {
        if (!grounded || !walking) {
            travelled = 0;
            return false;
        }
        travelled += Math.max(0, distance);
        if (travelled < STRIDE) return false;
        travelled %= STRIDE;
        return true;
    }

    void reset() {
        travelled = 0;
    }
}
