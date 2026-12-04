package com.mygame.render;

import java.util.function.BooleanSupplier;

/**
 * Shares a per-frame view budget between directional cascades and point-light faces. The callbacks render
 * exactly one view and update their pending state before returning.
 */
final class ShadowViewScheduler {
    private boolean pointTurn;

    /**
     * Round-robin within one light prevents frequently dirtied early views starving later ones.
     */
    static int nextPending(int mask, int start, int count) {
        for (int offset = 0; offset < count; offset++) {
            int index = (start + offset) % count;
            if ((mask & (1 << index)) != 0) return index;
        }
        throw new IllegalArgumentException("No pending shadow view");
    }

    /**
     * Consumes at most the requested number of views, alternating when both lights need work.
     *
     * @param budget
     *            maximum shadow-map views to render in this frame
     * @param directionalWants
     *            reports whether a directional cascade is pending
     * @param renderDirectional
     *            renders one directional cascade
     * @param pointWants
     *            reports whether a point-light face is pending
     * @param renderPoint
     *            renders one point-light face
     */
    void schedule(int budget, BooleanSupplier directionalWants, Runnable renderDirectional,
            BooleanSupplier pointWants, Runnable renderPoint) {
        for (int view = 0; view < budget; view++) {
            boolean directional = directionalWants.getAsBoolean();
            boolean point = pointWants.getAsBoolean();
            if (!directional && !point) return;
            boolean choosePoint = point && (!directional || pointTurn);
            if (choosePoint) renderPoint.run();
            else renderDirectional.run();
            if (directional && point) pointTurn = !pointTurn;
        }
    }
}
