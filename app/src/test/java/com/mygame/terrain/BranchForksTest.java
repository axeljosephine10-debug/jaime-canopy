package com.mygame.terrain;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class BranchForksTest {
    private List<String> forks(int kind, int branch) {
        List<String> result = new ArrayList<>();
        BranchForks.generate(0, 0, 8, 0, 18, 22, kind, branch, new BranchForks.Sink() {
            @Override
            public void wood(int x, int y, int z) {
                result.add("w:" + x + "," + y + "," + z);
            }

            @Override
            public void crown(int x, int y, int z) {
                result.add("c:" + x + "," + y + "," + z);
            }
        });
        return result;
    }

    @Test
    void forksAreStableDistinctAndAboveWalkingHeight() {
        List<String> first = forks(0, 0);
        assertEquals(first, forks(0, 0));
        assertNotEquals(first, forks(1, 0));
        assertNotEquals(first, forks(0, 1));
        assertEquals(2, first.stream().filter(s -> s.startsWith("c:")).count());
        for (String item : first) {
            String[] coordinates = item.substring(2).split(",");
            int y = Integer.parseInt(coordinates[1]);
            assertTrue(item.startsWith("c:") ? y >= 18 : y >= 36);
        }
    }
}
