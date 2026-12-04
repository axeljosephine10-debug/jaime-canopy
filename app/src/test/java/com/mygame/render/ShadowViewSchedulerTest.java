package com.mygame.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Checks that cascades and point-light faces share the configured frame budget.
 */
class ShadowViewSchedulerTest {
    @Test
    void honorsEveryBudgetAndEventuallyUpdatesBothLights() {
        for (int budget = 1; budget <= 8; budget++) {
            ShadowViewScheduler scheduler = new ShadowViewScheduler();
            int[] remaining = { 2, 6 };
            int[] rendered = { 0, 0 };
            while (remaining[0] + remaining[1] > 0) {
                int before = rendered[0] + rendered[1];
                scheduler.schedule(budget, () -> remaining[0] > 0, () -> {
                    remaining[0]--;
                    rendered[0]++;
                }, () -> remaining[1] > 0, () -> {
                    remaining[1]--;
                    rendered[1]++;
                });
                int updated = rendered[0] + rendered[1] - before;
                assertTrue(updated > 0 && updated <= budget, "budget " + budget + ": " + updated);
            }
            assertEquals(2, rendered[0]);
            assertEquals(6, rendered[1]);
        }
    }

    @Test
    void alternatesWhenBothLightsAlwaysNeedAView() {
        ShadowViewScheduler scheduler = new ShadowViewScheduler();
        StringBuilder order = new StringBuilder();
        for (int i = 0; i < 4; i++)
            scheduler.schedule(1, () -> true, () -> order.append('D'), () -> true, () -> order.append('P'));
        assertEquals("DPDP", order.toString());
    }
}
