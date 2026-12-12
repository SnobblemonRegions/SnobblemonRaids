package com.cobbleraids.worldboss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

class WorldBossMeteorTest {
    private static final WorldBossConfig.Meteor METEOR = WorldBossConfig.Meteor.defaults();
    private static final WorldBossConfig.Daily DAILY = WorldBossConfig.Daily.defaults();   // 19:00 America/New_York, late start 60

    @Test
    void meteorsAreOffByDefaultAndThreeSizesAreConfigured() {
        assertFalse(METEOR.enabled());
        assertEquals(List.of("small", "medium", "large"), METEOR.sizes().stream().map(WorldBossConfig.Meteor.Size::id).toList());
        assertFalse(WorldBossConfig.defaults().meteorsOn());
    }

    @Test
    void theWaitIsDrawnBetweenTheLeastAndTheMost() {
        Random random = new Random(7);
        for (int i = 0; i < 500; i++) {
            long wait = WorldBossMeteor.nextArrival(0L, METEOR, random);
            assertTrue(wait >= METEOR.minMinutes() * 60_000L && wait <= METEOR.maxMinutes() * 60_000L, "wait " + wait);
        }
        WorldBossConfig.Meteor fixed = new WorldBossConfig.Meteor(true, 30, 30, 0, 25, 5_000L, 3, 180, METEOR.sizes());
        assertEquals(1_800_000L + 5L, WorldBossMeteor.nextArrival(5L, fixed, new Random(1)), "min = max is exactly that wait");
    }

    @Test
    void sizesAreDrawnByWeightAndAZeroWeightNeverFalls() {
        Map<String, Integer> seen = new HashMap<>();
        Random random = new Random(11);
        for (int i = 0; i < 10_000; i++) seen.merge(WorldBossMeteor.pickSize(METEOR, random).id(), 1, Integer::sum);
        assertTrue(seen.get("small") > seen.get("medium") && seen.get("medium") > seen.get("large"), seen.toString());
        assertTrue(seen.get("large") > 600 && seen.get("large") < 1400, "about 10% large, was " + seen.get("large"));

        WorldBossConfig.Meteor onlyLarge = new WorldBossConfig.Meteor(true, 30, 60, 0, 25, 5_000L, 3, 180, List.of(
                new WorldBossConfig.Meteor.Size("small", 0, 3f, 20, List.of("starter")),
                new WorldBossConfig.Meteor.Size("large", 5, 10f, 45, List.of("mythical"))));
        for (int i = 0; i < 200; i++) assertEquals("large", WorldBossMeteor.pickSize(onlyLarge, random).id());
    }

    @Test
    void aMeteorWaitsForTheDailyBossFromTheQuietTimeUntilItsLateStartCloses() {
        // The slot is 23:00 UTC in July; the quiet time is 45 minutes before it and the late start runs 60 minutes after it.
        assertFalse(WorldBossMeteor.clashesWithDaily(Instant.parse("2026-07-01T22:14:59Z"), METEOR, DAILY, true, ""));
        assertTrue(WorldBossMeteor.clashesWithDaily(Instant.parse("2026-07-01T22:15:00Z"), METEOR, DAILY, true, ""));
        assertTrue(WorldBossMeteor.clashesWithDaily(Instant.parse("2026-07-01T23:30:00Z"), METEOR, DAILY, true, ""));
        assertFalse(WorldBossMeteor.clashesWithDaily(Instant.parse("2026-07-02T00:00:00Z"), METEOR, DAILY, true, ""),
                "the late start is over: the day is skipped and a meteor may fall");
    }

    @Test
    void onceTheDaysBossHasRunOrTheDailyBossIsOffNothingClashes() {
        assertFalse(WorldBossMeteor.clashesWithDaily(Instant.parse("2026-07-01T23:30:00Z"), METEOR, DAILY, true, "2026-07-01"),
                "that day's boss already ran");
        assertFalse(WorldBossMeteor.clashesWithDaily(Instant.parse("2026-07-01T23:30:00Z"), METEOR, DAILY, false, ""));
    }

    @Test
    void theQuietTimeBeforeTomorrowsSlotCountsAcrossMidnight() {
        // 00:30 UTC on 2 July is 20:30 on 1 July in New York: today's boss is due or running, tomorrow's is far off.
        assertFalse(WorldBossMeteor.clashesWithDaily(Instant.parse("2026-07-02T10:00:00Z"), METEOR, DAILY, true, "2026-07-01"));
        assertTrue(WorldBossMeteor.clashesWithDaily(Instant.parse("2026-07-02T22:30:00Z"), METEOR, DAILY, true, "2026-07-01"),
                "tomorrow's quiet time has begun");
    }

    @Test
    void aMeteorFallsOnlyOnceTheWaitIsOverWithNoBossRunningAndNoClash() {
        assertFalse(WorldBossMeteor.due(1000L, 0L, false, false), "no wait drawn yet");
        assertTrue(WorldBossMeteor.needsDraw(0L));
        assertFalse(WorldBossMeteor.due(999L, 1000L, false, false));
        assertTrue(WorldBossMeteor.due(1000L, 1000L, false, false));
        assertFalse(WorldBossMeteor.due(1000L, 1000L, true, false), "another boss is running");
        assertFalse(WorldBossMeteor.due(1000L, 1000L, false, true), "the daily boss is due");
    }

    @Test
    void theConfigRoundTripsAndAnOlderFileWithoutTheSectionGetsTheDefaults() {
        WorldBossConfig custom = WorldBossConfig.fromJson(JsonParser.parseString("""
                {"meteor": {"enabled": true, "min_minutes": 10, "max_minutes": 20, "max_players": 12,
                  "sizes": [{"id": "large", "weight": 5, "lifetime_minutes": 60}]}}""").getAsJsonObject());
        assertTrue(custom.meteor().enabled());
        assertEquals(10, custom.meteor().minMinutes());
        assertEquals(12, custom.meteor().maxPlayers());
        assertEquals(1, custom.meteor().sizes().size());
        assertEquals(10f, custom.meteor().sizes().get(0).winsPerPlayer(), "an unset field keeps the size's default");
        assertEquals(60, custom.meteor().sizes().get(0).lifetimeMinutes());

        assertEquals(custom.meteor(), WorldBossConfig.fromJson(custom.toJson()).meteor());
        assertEquals(WorldBossConfig.Meteor.defaults(), WorldBossConfig.fromJson(new JsonObject()).meteor());
    }

    @Test
    void badMeteorSettingsAreRefusedWithTheKeyNamed() {
        assertThrows(IllegalArgumentException.class, () -> WorldBossConfig.fromJson(JsonParser.parseString(
                "{\"meteor\": {\"min_minutes\": 50, \"max_minutes\": 10}}").getAsJsonObject()));
        assertThrows(IllegalArgumentException.class, () -> WorldBossConfig.fromJson(JsonParser.parseString(
                "{\"meteor\": {\"sizes\": [{\"id\": \"huge\"}]}}").getAsJsonObject()));
        assertThrows(IllegalArgumentException.class, () -> WorldBossConfig.fromJson(JsonParser.parseString(
                "{\"meteor\": {\"sizes\": [{\"id\": \"small\", \"weight\": 0}]}}").getAsJsonObject()));
    }

    @Test
    void aMeteorBossKeepsItsSizeAndTheNextWaitAcrossARestartAndAnotherKindClearsTheSize() {
        WorldBossState state = new WorldBossState();
        state.setMeteorNextAt(123_456L);
        state.begin(WorldBossKind.METEOR, UUID.randomUUID(), "cobbleraids:gengar", "minecraft:overworld", 1, 2, 3, 10L, 20L, new WorldBossPool(1000f), false);
        state.setMeteorSize("large");
        CompoundTag tag = state.save(new CompoundTag(), null);
        WorldBossState loaded = WorldBossState.factory().deserializer().apply(tag, null);
        assertEquals(WorldBossKind.METEOR, loaded.kind());
        assertEquals("large", loaded.meteorSize());
        assertEquals(123_456L, loaded.meteorNextAtMillis());
        assertTrue(loaded.kind().pooled());

        loaded.finish(30L);
        loaded.begin(WorldBossKind.DAILY, UUID.randomUUID(), "cobbleraids:mewtwo", "minecraft:overworld", 1, 2, 3, 40L, 50L, new WorldBossPool(1000f), false);
        assertEquals("", loaded.meteorSize(), "a daily boss is not a meteor");
        assertEquals(123_456L, loaded.meteorNextAtMillis(), "the schedule is untouched by other bosses");
    }

    @Test
    void anOlderStateWithoutTheMeteorFieldsReadsAsNoMeteorAndNoWaitDrawn() {
        CompoundTag tag = new WorldBossState().save(new CompoundTag(), null);
        tag.remove("meteor_size");
        tag.remove("meteor_next_at");
        WorldBossState loaded = WorldBossState.factory().deserializer().apply(tag, null);
        assertEquals("", loaded.meteorSize());
        assertTrue(WorldBossMeteor.needsDraw(loaded.meteorNextAtMillis()));
    }
}
