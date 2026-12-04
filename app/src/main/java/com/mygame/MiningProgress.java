package com.mygame;

/**
 * Tracks uninterrupted mining of one target. The owner cancels on release, pause, or a slot change.
 */
final class MiningProgress<T> {
    private T target;
    private float elapsed;

    /**
     * Advances mining and returns true only after this target has been held for its duration.
     */
    boolean advance(T next, float duration, float dt) {
        if (next == null) {
            clear();
            return false;
        }
        if (!next.equals(target)) {
            target = next;
            elapsed = 0;
        }
        elapsed += Math.max(0, dt);
        if (elapsed < duration) return false;
        clear();
        return true;
    }

    float fraction(T current, float duration) {
        return current != null && current.equals(target) ? Math.min(1f, elapsed / duration) : 0f;
    }

    void clear() {
        target = null;
        elapsed = 0;
    }
}
