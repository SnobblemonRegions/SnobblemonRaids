package com.cobbleraids.showdown;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
}
