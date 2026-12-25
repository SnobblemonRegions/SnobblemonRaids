package com.cobbleraids.finale;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FinaleTowerTest {

    /** As CobbleTowers' PersistedRun. */
    public record Run(boolean retired) {
        public boolean isRetired() { return retired; }
    }

    @Test
    @DisplayName("a run that goes on keeps its player from the star; a finished one, none, or no CobbleTowers does not")
    void running() throws ReflectiveOperationException {
        assertTrue(FinaleTower.running(Optional.of(new Run(false))));
        assertFalse(FinaleTower.running(Optional.of(new Run(true))));
        assertFalse(FinaleTower.running(Optional.empty()));
        assertFalse(FinaleTower.running(null));
        assertFalse(FinaleTower.climbing(UUID.randomUUID()), "CobbleTowers is not on the test's class path");
    }
}
