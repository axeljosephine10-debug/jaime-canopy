package com.mygame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MiningProgressTest {
    @Test
    void requiresContinuousTimeOnTheSameTarget() {
        MiningProgress<String> mining = new MiningProgress<>();
        assertFalse(mining.advance("wood", .8f, .3f));
        assertEquals(.375f, mining.fraction("wood", .8f), .0001f);
        assertFalse(mining.advance("leaves", .4f, .2f));
        assertEquals(0f, mining.fraction("wood", .8f));
        assertFalse(mining.advance("wood", .8f, .4f));
        mining.clear();
        assertFalse(mining.advance("wood", .8f, .4f));
        assertTrue(mining.advance("wood", .8f, .4f));
        assertEquals(0f, mining.fraction("wood", .8f));
        assertFalse(mining.advance(null, .8f, 1f));
    }
}
