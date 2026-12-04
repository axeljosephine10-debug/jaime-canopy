package com.mygame;

import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;

/**
 * Describes a target relative to the player's horizontal view; this is a bearing, not a route.
 */
final class HornetLocator {
    private static final String[] DIRECTIONS = { "AHEAD", "AHEAD RIGHT", "RIGHT", "BEHIND RIGHT", "BEHIND",
            "BEHIND LEFT", "LEFT", "AHEAD LEFT" };

    private HornetLocator() {
    }

    /**
     * Formats the bearing and rounded straight-line distance to a living target. A null target produces no
     * indication.
     */
    static String describe(Vector3f eye, Vector3f forward, Vector3f target) {
        if (target == null) return "";
        float dx = target.x - eye.x, dy = target.y - eye.y, dz = target.z - eye.z;
        float horizontal = FastMath.sqrt(dx * dx + dz * dz);
        float distance = FastMath.sqrt(dx * dx + dy * dy + dz * dz);
        String direction;
        if (horizontal < 1f && Math.abs(dy) >= 1f) {
            direction = dy > 0 ? "ABOVE" : "BELOW";
        } else if (horizontal < .001f) {
            direction = "HERE";
        } else {
            float fx = forward.x, fz = forward.z;
            if (fx * fx + fz * fz < .000001f) {
                fx = 0;
                fz = 1;
            }
            float angle = FastMath.atan2(fz * dx - fx * dz, fx * dx + fz * dz);
            int sector = Math.floorMod(Math.round(angle / (FastMath.PI / 4f)), DIRECTIONS.length);
            direction = DIRECTIONS[sector];
            if (dy > 4f) direction += " / ABOVE";
            else if (dy < -4f) direction += " / BELOW";
        }
        return "NEAREST  " + direction + "  ~" + Math.round(distance) + "m";
    }
}
