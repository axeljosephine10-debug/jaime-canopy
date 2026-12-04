package com.mygame.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TreeTrunksTest {
    private static Set<String> trunk(int cx, int cz, int kind, int height) {
        Set<String> cells = new HashSet<>();
        TreeTrunks.generate(cx, cz, kind, height, (x, y, z) -> cells.add(x + "," + y + "," + z));
        return cells;
    }

    @Test
    void presetsAreDeterministicDifferentAndReachBelowFallBoundary() {
        Set<String> first = trunk(0, 0, 0, 24);
        assertEquals(first, trunk(0, 0, 0, 24));
        assertNotEquals(first, trunk(0, 0, 1, 24));
        assertTrue(first.contains("0,-25,0"));
        assertTrue(first.contains("0,0,0"));
    }

    @Test
    void everySliceAndSuccessiveSlicesRemainConnected() {
        for (int kind = 0; kind < 4; kind++) {
            int height = kind == 1 ? 28 : kind == 2 ? 33 : kind == 3 ? 22 : 24;
            Set<String> cells = trunk(-25, 24, kind, height);
            Set<String> visited = new HashSet<>();
            ArrayDeque<int[]> queue = new ArrayDeque<>();
            queue.add(new int[] { -50, -25, 48 });
            while (!queue.isEmpty()) {
                int[] p = queue.removeFirst();
                String key = p[0] + "," + p[1] + "," + p[2];
                if (!cells.contains(key) || !visited.add(key)) continue;
                queue.add(new int[] { p[0] - 1, p[1], p[2] });
                queue.add(new int[] { p[0] + 1, p[1], p[2] });
                queue.add(new int[] { p[0], p[1] - 1, p[2] });
                queue.add(new int[] { p[0], p[1] + 1, p[2] });
                queue.add(new int[] { p[0], p[1], p[2] - 1 });
                queue.add(new int[] { p[0], p[1], p[2] + 1 });
            }
            assertEquals(cells.size(), visited.size(), "disconnected wood for preset " + kind);
        }
    }
}
