package com.cobbleraids.worldboss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

class WorldBossLookTest {

    @Test
    void theZoneHasNoGlowByDefault() {
        assertTrue(WorldBossConfig.defaults().look().noGlowInZone());
    }

    @Test
    void hidingTheDuelCopiesIsNotASettingAndAnOldConfigThatTurnedItOffStillLoads() {
        var config = WorldBossConfig.fromJson(JsonParser.parseString(
                "{\"visual\":{\"duel_boss_invisible\":false,\"no_glow_in_zone\":false}}").getAsJsonObject());
        assertFalse(config.look().noGlowInZone(), "the rest of visual still reads");
        assertFalse(config.toJson().getAsJsonObject("visual").has("duel_boss_invisible"), "duel copies are always hidden");
    }

    @Test
    void lookSurvivesAJsonRoundTripAndReadsFromTheVisualBlock() {
        var config = WorldBossConfig.fromJson(JsonParser.parseString("{\"visual\":{\"no_glow_in_zone\":false}}").getAsJsonObject());
        assertEquals(config.look(), WorldBossConfig.fromJson(config.toJson()).look());
        assertEquals(config.wallColor(), WorldBossConfig.fromJson(config.toJson()).wallColor(), "the rest of visual is untouched");
    }
}
