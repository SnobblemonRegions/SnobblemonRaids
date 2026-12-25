package com.cobbleraids.worldboss;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WorldBossQuietTest {

    @Test
    @DisplayName("during a finale show only who joined the boss or hit it hears its news; otherwise everybody does")
    void hears() {
        UUID joined = new UUID(0, 1), hit = new UUID(0, 2), other = new UUID(0, 3);
        for (UUID player : new UUID[] {joined, hit, other}) assertTrue(WorldBossRules.hears(player, false, Set.of(joined), Set.of(hit)));
        assertTrue(WorldBossRules.hears(joined, true, Set.of(joined), Set.of(hit)));
        assertTrue(WorldBossRules.hears(hit, true, Set.of(joined), Set.of(hit)));
        assertFalse(WorldBossRules.hears(other, true, Set.of(joined), Set.of(hit)));
    }
}
