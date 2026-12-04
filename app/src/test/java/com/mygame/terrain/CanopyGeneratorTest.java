package com.mygame.terrain;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CanopyGeneratorTest {
    private Set<String> canopy(int x, int y, int z) {
        Set<String> cells = new HashSet<>();
        CanopyGenerator.generate(x, y, z, 10, (a, b, c) -> cells.add(a + "," + b + "," + c));
        return cells;
    }

    @Test
    void crownsAreStableAndVaryBetweenTrees() {
        Set<String> first = canopy(0, 40, 0);
        assertEquals(first, canopy(0, 40, 0));
        assertNotEquals(first, canopy(1, 40, 0));
        assertTrue(first.size() > 500);
        assertTrue(first.size() < 5000);
        assertTrue(first.contains("0,40,0"));
    }

    @Test
    void presetsAreDeterministicDistinctAndBounded() {
        java.util.List<Set<String>> shapes = new java.util.ArrayList<>();
        for (int kind = 0; kind < 4; kind++) {
            Set<String> first = new HashSet<>(), repeat = new HashSet<>();
            CanopyGenerator.generatePreset(0, 40, 0, 10, kind, (x, y, z) -> first.add(x + "," + y + "," + z));
            CanopyGenerator.generatePreset(0, 40, 0, 10, kind,
                    (x, y, z) -> repeat.add(x + "," + y + "," + z));
            assertEquals(first, repeat);
            assertTrue(first.size() > 350 && first.size() < 5000, "unexpected volume: " + first.size());
            assertTrue(first.contains("0,40,0"));
            for (Set<String> previous : shapes) assertNotEquals(previous, first);
            shapes.add(first);
        }
    }

}
