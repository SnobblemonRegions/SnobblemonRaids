package com.cobbleraids.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class RaidStatsLogTest {

    @Test
    void aKeyFragmentCountsAsAFragmentOfItsTier() {
        Map<String, Long> stats = RaidStatsLog.itemStats(ResourceLocation.fromNamespaceAndPath("cobbleraids", "legendary_raid_key_fragment"), 3);
        assertEquals(Map.of(
                "rewards.items.cobbleraids_legendary_raid_key_fragment", 3L,
                "keys.fragments_earned", 3L,
                "keys.fragments_earned.legendary", 3L), stats);
    }

    @Test
    void aWholeKeyCountsAsAKeyNotAFragment() {
        Map<String, Long> stats = RaidStatsLog.itemStats(ResourceLocation.fromNamespaceAndPath("cobbleraids", "starter_raid_key"), 1);
        assertEquals(1L, stats.get("keys.earned"));
        assertEquals(1L, stats.get("keys.earned.starter"));
        assertEquals(null, stats.get("keys.fragments_earned"));
    }

    @Test
    void anotherModsItemOnlyCountsAsAnItem() {
        Map<String, Long> stats = RaidStatsLog.itemStats(ResourceLocation.fromNamespaceAndPath("othermod", "fake_raid_key"), 2);
        assertEquals(Map.of("rewards.items.othermod_fake_raid_key", 2L), stats);
    }
}
