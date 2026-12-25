package com.cobbleraids.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Who may enter which raid, read from the player's level cap. */
class EntryCapsTest {

    private static final EntryCaps DEFAULTS = EntryCaps.defaults();

    @Test
    @DisplayName("starter and powerhouse raids open at badge 3, everything bigger after the Elite Four")
    void defaultThresholds() {
        assertEquals(38, DEFAULTS.requiredFor(RaidRarityTier.STARTER));
        assertEquals(38, DEFAULTS.requiredFor(RaidRarityTier.POWERHOUSE));
        assertEquals(85, DEFAULTS.requiredFor(RaidRarityTier.LEGENDARY));
        assertEquals(85, DEFAULTS.requiredFor(RaidRarityTier.MYTHICAL));
        assertEquals(85, DEFAULTS.worldBoss());
    }

    @Test
    @DisplayName("a cap at or above the threshold enters; below it the player is told what to do")
    void refusalNamesTheNextStep() {
        assertNull(EntryCaps.refusal("Legendary raids", 85, 85));
        assertNull(EntryCaps.refusal("Legendary raids", 100, 85));
        assertEquals("Legendary raids need a level cap of 85 (beat the Elite Four). Yours is 70.",
                EntryCaps.refusal("Legendary raids", 70, 85));
        assertEquals("Starter raids need a level cap of 38 (earn 3 badges). Yours is 20.",
                EntryCaps.refusal("Starter raids", 20, 38));
        assertEquals("Starter raids need a level cap of 25 (earn 1 badge). Yours is 20.",
                EntryCaps.refusal("Starter raids", 20, 25));
        assertEquals("World Bosses need a level cap of 100 (beat the Champion). Yours is 85.",
                EntryCaps.refusal("World Bosses", 85, 100));
        // A number off the ladder has no step to name.
        assertEquals("World Bosses need a level cap of 60. Yours is 52.", EntryCaps.refusal("World Bosses", 52, 60));
    }

    @Test
    @DisplayName("with no level cap mod, or a threshold of 0, nothing is locked")
    void openWhenNothingGates() {
        assertNull(EntryCaps.refusal("Legendary raids", Integer.MAX_VALUE, 100));
        assertNull(EntryCaps.refusal("Legendary raids", 20, 0));
    }

    @Test
    @DisplayName("a starter or powerhouse boss comes down when nobody in the group can reach its level")
    void lowTiersAreLoweredToTheGroup() {
        assertEquals(38, EntryCaps.fittedLevel(RaidRarityTier.POWERHOUSE, 50, 38));
        // One member who can reach it keeps it where it is, so a friend cannot make it easier for them.
        assertEquals(50, EntryCaps.fittedLevel(RaidRarityTier.POWERHOUSE, 50, 70));
        assertEquals(25, EntryCaps.fittedLevel(RaidRarityTier.STARTER, 25, 38));
        assertEquals(100, EntryCaps.fittedLevel(RaidRarityTier.LEGENDARY, 100, 85));
        assertEquals(100, EntryCaps.fittedLevel(RaidRarityTier.MYTHICAL, 100, 85));
        assertEquals(50, EntryCaps.fittedLevel(RaidRarityTier.POWERHOUSE, 50, Integer.MAX_VALUE));
    }

    @Test
    @DisplayName("a lowered boss's health comes down with it, and no other boss's changes")
    void loweredBossesHaveLessHealth() {
        assertEquals(1064, EntryCaps.trimmedHealth(1400, 50, 38));
        assertEquals(1400, EntryCaps.trimmedHealth(1400, 50, 50));
        assertEquals(1400, EntryCaps.trimmedHealth(1400, 50, 90));
        assertEquals(1400, EntryCaps.trimmedHealth(1400, 0, 38));
        assertEquals(1, EntryCaps.trimmedHealth(1, 100, 1));
    }

    @Test
    @DisplayName("the file round-trips, fills in what it leaves out and refuses a number off the scale")
    void fileValues() {
        assertEquals(DEFAULTS, EntryCaps.fromJson(DEFAULTS.toJson()));
        EntryCaps lowered = EntryCaps.fromJson(JsonParser.parseString("{\"legendary\": 70, \"world_boss\": 0}").getAsJsonObject());
        assertEquals(new EntryCaps(38, 38, 70, 85, 0), lowered);
        assertThrows(IllegalArgumentException.class,
                () -> EntryCaps.fromJson(JsonParser.parseString("{\"mythical\": 101}").getAsJsonObject()));
        assertThrows(IllegalArgumentException.class,
                () -> EntryCaps.fromJson(JsonParser.parseString("{\"starter\": -1}").getAsJsonObject()));
    }

    @Test
    @DisplayName("a meteor asks for a cap by its size, and a file from before the season gets the defaults")
    void meteorCaps() {
        assertEquals(25, DEFAULTS.requiredForMeteor("small"));
        assertEquals(45, DEFAULTS.requiredForMeteor("medium"));
        assertEquals(85, DEFAULTS.requiredForMeteor("large"));
        assertEquals(85, DEFAULTS.requiredForMeteor(""), "a size nobody knows asks for the most");
        EntryCaps custom = EntryCaps.fromJson(JsonParser.parseString("{\"meteor_small\": 32}").getAsJsonObject());
        assertEquals(32, custom.requiredForMeteor("small"));
        assertEquals(45, custom.requiredForMeteor("medium"));
        assertEquals(custom, EntryCaps.fromJson(custom.toJson()));
        assertThrows(IllegalArgumentException.class,
                () -> EntryCaps.fromJson(JsonParser.parseString("{\"meteor_large\": 101}").getAsJsonObject()));
        assertEquals("earn 1 badge", EntryCaps.stepFor(25));
        assertEquals("earn 4 badges", EntryCaps.stepFor(45));
        assertEquals("beat the Elite Four", EntryCaps.stepFor(85));
    }
}
