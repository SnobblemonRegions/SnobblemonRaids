package com.cobbleraids.showdown;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ShowdownWarmupTest {

    @Test
    @DisplayName("the warm-up battle is one line of script that ends what it opens and tells no player anything")
    void script() {
        String script = ShowdownWarmup.script("{\"mod\":\"it's\"}");
        assertEquals(-1, script.indexOf('\n'));
        assertTrue(script.contains("it\\'s"), "a quote cannot end the text early");
        assertTrue(script.indexOf("startBattle(nobody") > 0 && script.indexOf("endBattle(") > script.indexOf("startBattle("));
    }

    @Test
    void itRunsOnTheFirstTickOfAnEmptyServerAndThenOnEveryTickUntilItIsWarm() {
        int done = 0;
        for (int tick = 0; tick < 100; tick++) if (ShowdownWarmup.due(done, tick, 0, () -> true, () -> true)) done++;
        assertEquals(ShowdownWarmup.TIMES, done);
        assertTrue(ShowdownWarmup.due(0, 0, 0, () -> true, () -> true));
        assertTrue(ShowdownWarmup.due(1, 1, 0, () -> true, () -> true));
    }

    @Test
    void nobodyOnlineEverFeelsIt() {
        for (int done = 0; done < ShowdownWarmup.TIMES; done++) {
            assertFalse(ShowdownWarmup.due(done, 0, 1, () -> true, () -> true));
        }
    }

    @Test
    void withoutASeasonOrASimulatorItWaitsAndTheSeasonIsAskedOnceASecond() {
        int[] asked = {0};
        for (int tick = 0; tick < 200; tick++) {
            assertFalse(ShowdownWarmup.due(0, tick, 0, () -> true, () -> { asked[0]++; return false; }));
            assertFalse(ShowdownWarmup.due(0, tick, 0, () -> false, () -> true));
        }
        assertEquals(10, asked[0]);
    }
}
