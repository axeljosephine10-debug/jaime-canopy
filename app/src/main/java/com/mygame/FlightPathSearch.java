package com.mygame;

import com.jme3.math.Vector3f;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.function.Predicate;

/**
 * Incremental, bounded grid search for a flying enemy; owned by the render thread.
 */
final class FlightPathSearch {
    private static final float GRID = .75f;
    private static final float SAMPLE = .15f;
    private static final int LIMIT = 22;
    private static final int MAX_EXPANDED = 1600;
    private static final int[][] NEIGHBOURS = { { 1, 0, 0 }, { -1, 0, 0 }, { 0, 1, 0 }, { 0, -1, 0 },
            { 0, 0, 1 }, { 0, 0, -1 } };
    private final Vector3f origin, target;
    private final PriorityQueue<Step> open = new PriorityQueue<>((a, b) -> Float.compare(a.score, b.score));
    private final Map<Integer, Step> best = new HashMap<>();
    private int expanded;
    private boolean done;
    private List<Vector3f> result;

    FlightPathSearch(Vector3f origin, Vector3f target) {
        this.origin = origin.clone();
        this.target = target.clone();
        Step start = new Step(0, 0, 0, 0, heuristic(0, 0, 0), null);
        open.add(start);
        best.put(key(0, 0, 0), start);
    }

    /**
     * Performs at most budget expansions, returning whether the search is finished.
     */
    boolean advance(int budget, Predicate<Vector3f> blocked) {
        while (!done && budget-- > 0) {
            Step current = open.poll();
            if (current == null || expanded >= MAX_EXPANDED) {
                done = true;
                break;
            }
            if (best.get(key(current.x, current.y, current.z)) != current) continue;
            expanded++;
            Vector3f position = position(current.x, current.y, current.z);
            if (position.distanceSquared(target) <= 1f && clear(position, target, blocked)) {
                result = new ArrayList<>();
                result.add(target.clone());
                for (Step step = current; step.parent != null; step = step.parent)
                    result.add(position(step.x, step.y, step.z));
                Collections.reverse(result);
                done = true;
                break;
            }
            for (int[] delta : NEIGHBOURS) {
                int x = current.x + delta[0], y = current.y + delta[1], z = current.z + delta[2];
                if (Math.abs(x) > LIMIT || Math.abs(y) > LIMIT || Math.abs(z) > LIMIT) continue;
                int key = key(x, y, z);
                float cost = current.cost + 1f;
                Step prior = best.get(key);
                if (prior != null && prior.cost <= cost) continue;
                Vector3f next = position(x, y, z);
                if (!clear(position, next, blocked)) continue;
                Step step = new Step(x, y, z, cost, cost + heuristic(x, y, z), current);
                best.put(key, step);
                open.add(step);
            }
        }
        return done;
    }

    List<Vector3f> result() {
        return result;
    }

    Vector3f target() {
        return target;
    }

    private Vector3f position(int x, int y, int z) {
        return origin.add(x * GRID, y * GRID, z * GRID);
    }

    private float heuristic(int x, int y, int z) {
        return position(x, y, z).distance(target) / GRID;
    }

    private static int key(int x, int y, int z) {
        return (x + LIMIT) | ((y + LIMIT) << 6) | ((z + LIMIT) << 12);
    }

    private static boolean clear(Vector3f start, Vector3f end, Predicate<Vector3f> blocked) {
        Vector3f delta = end.subtract(start);
        int count = Math.max(1, (int) Math.ceil(delta.length() / SAMPLE));
        Vector3f sample = new Vector3f();
        for (int i = 1; i <= count; i++) {
            sample.set(delta).multLocal(i / (float) count).addLocal(start);
            if (blocked.test(sample)) return false;
        }
        return true;
    }

    private static final class Step {
        final int x, y, z;
        final float cost, score;
        final Step parent;

        Step(int x, int y, int z, float cost, float score, Step parent) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.cost = cost;
            this.score = score;
            this.parent = parent;
        }
    }
}
