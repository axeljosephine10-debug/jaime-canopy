package com.mygame;

import com.jme3.math.Vector3f;
import java.util.function.Predicate;

/**
 * Local, collision-aware steering for a flying enemy.
 */
final class HornetNavigation {
    private static final float PROBE_DISTANCE = .65f;
    private static final float SAMPLE_DISTANCE = .12f;
    private static final float AVOID_TIME = .65f;
    private Vector3f avoidance;
    private float remaining;
    private float bestDistance = Float.POSITIVE_INFINITY, stalled, retryDelay;
    private FlightPathSearch search;
    private java.util.List<Vector3f> path;
    private Vector3f pathTarget;
    private int waypoint, searchWork;

    /**
     * Returns the next position without crossing an occupied volume.
     */
    Vector3f next(Vector3f at, Vector3f target, float speed, float dt, Predicate<Vector3f> blocked,
            int preference) {
        return next(at, target, speed, dt, blocked, preference, 12);
    }

    /**
     * Search budget limits total path-planning work across enemies in a frame.
     */
    Vector3f next(Vector3f at, Vector3f target, float speed, float dt, Predicate<Vector3f> blocked,
            int preference, int searchBudget) {
        searchWork = 0;
        float distance = at.distance(target);
        float movement = Math.min(distance, Math.max(0, speed * dt));
        if (movement <= 0f || blocked.test(at)) return at.clone();
        retryDelay = Math.max(0, retryDelay - dt);
        if (pathTarget != null && target.distanceSquared(pathTarget) > 4f) {
            path = null;
            pathTarget = null;
            search = null;
            bestDistance = distance;
            stalled = 0;
        }
        if (path != null) {
            while (waypoint < path.size() && at.distanceSquared(path.get(waypoint)) < .0025f) waypoint++;
            if (waypoint < path.size()) {
                Vector3f delta = path.get(waypoint).subtract(at);
                float step = Math.min(movement, delta.length());
                Vector3f direction = delta.normalizeLocal();
                if (clear(at, direction, step, blocked)) return at.add(direction.mult(step));
                path = null;
                pathTarget = null;
                retryDelay = .5f;
            } else {
                path = null;
                pathTarget = null;
                bestDistance = distance;
                stalled = 0;
            }
        }
        if (search != null) {
            if (target.distanceSquared(search.target()) > 4f) {
                search = null;
                stalled = 0;
                bestDistance = distance;
            } else if (searchBudget > 0 && advanceSearch(searchBudget, blocked)) {
                path = search.result();
                pathTarget = path == null ? null : search.target().clone();
                waypoint = 0;
                search = null;
                stalled = 0;
                bestDistance = distance;
                retryDelay = path == null ? 3f : 0f;
            }
            // Do not move the search origin while its grid is being explored.
            return at.clone();
        }
        if (distance + .25f < bestDistance) {
            bestDistance = distance;
            stalled = 0;
        } else stalled += dt;
        if (stalled >= 2.5f && retryDelay <= 0) {
            search = new FlightPathSearch(at, target);
            avoidance = null;
            return at.clone();
        }
        Vector3f direction = target.subtract(at).normalizeLocal();
        remaining -= dt;
        if (avoidance != null && remaining > 0 && clear(at, avoidance, movement, blocked)) {
            return at.add(avoidance.mult(movement));
        }
        avoidance = null;
        if (clear(at, direction, Math.max(movement, PROBE_DISTANCE), blocked)) {
            return at.add(direction.mult(movement));
        }

        Vector3f best = null;
        float bestScore = -Float.MAX_VALUE;
        int side = preference < 0 ? -1 : 1;
        for (float angle : new float[] { side * .7853982f, -side * .7853982f, side * 1.5707964f,
                -side * 1.5707964f, side * 2.3561945f, -side * 2.3561945f }) {
            float sin = (float) Math.sin(angle), cos = (float) Math.cos(angle);
            Vector3f candidate = new Vector3f(direction.x * cos - direction.z * sin, direction.y,
                    direction.x * sin + direction.z * cos).normalizeLocal();
            if (!clear(at, candidate, Math.max(movement, PROBE_DISTANCE), blocked)) continue;
            float score = candidate.dot(direction);
            if (score > bestScore) {
                bestScore = score;
                best = candidate;
            }
        }
        for (float sign : new float[] { 1f, -1f }) {
            Vector3f candidate = new Vector3f(direction.x * .35f, sign, direction.z * .35f).normalizeLocal();
            if (!clear(at, candidate, Math.max(movement, PROBE_DISTANCE), blocked)) continue;
            float score = candidate.dot(direction) - .08f;
            if (score > bestScore) {
                bestScore = score;
                best = candidate;
            }
        }
        if (best == null) return at.clone();
        avoidance = best;
        remaining = AVOID_TIME;
        return at.add(best.mult(movement));
    }

    int searchWork() {
        return searchWork;
    }

    void reset() {
        avoidance = null;
        remaining = 0;
        bestDistance = Float.POSITIVE_INFINITY;
        stalled = 0;
        retryDelay = 0;
        search = null;
        path = null;
        pathTarget = null;
        waypoint = 0;
        searchWork = 0;
    }

    private boolean advanceSearch(int budget, Predicate<Vector3f> blocked) {
        searchWork = Math.min(12, budget);
        return search.advance(searchWork, blocked);
    }

    private boolean clear(Vector3f at, Vector3f direction, float distance, Predicate<Vector3f> blocked) {
        int steps = Math.max(1, (int) Math.ceil(distance / SAMPLE_DISTANCE));
        Vector3f sample = new Vector3f();
        for (int i = 1; i <= steps; i++) {
            sample.set(direction).multLocal(distance * i / steps).addLocal(at);
            if (blocked.test(sample)) return false;
        }
        return true;
    }
}
