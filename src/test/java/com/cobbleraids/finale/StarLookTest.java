package com.cobbleraids.finale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StarLookTest {

    /** Minior's base defences: 100 in its shell, 60 without. */
    private static int guard(StarLook look) { return 2 * (look.core() ? 60 : 100) + look.guardIv() + look.guardEv() / 4; }

    @Test
    @DisplayName("a shell in rounds 1 and 2, the bright core in round 3")
    void looks() {
        assertFalse(StarLook.of(1).core());
        assertFalse(StarLook.of(2).core());
        assertTrue(StarLook.of(3).core());
        assertTrue(StarLook.of(1).properties().contains("meteor_shield=meteor"));
        assertTrue(StarLook.of(3).properties().contains("meteor_shield=core"));
    }

    @Test
    @DisplayName("the core takes a hit exactly as the shell does, so the bar runs no faster")
    void sameDefence() { assertEquals(guard(StarLook.of(1)), guard(StarLook.of(3))); }

    @Test
    @DisplayName("two to two and a half blocks high: the model is 15 pixels with its shell and 17 and a half without, at three quarters of a block")
    void size() {
        for (double pixels : new double[] {15, 17.5}) {
            double high = pixels / 16 * 0.75 * StarLook.SCALE;
            assertTrue(high >= 2 && high <= 2.5, "was " + high);
        }
    }
}
