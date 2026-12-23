package com.cobbleraids.raid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SeasonDatesTest {

    @Test
    void theSeasonRunsFromItsOpeningToItsFinale() {
        for (String phase : new String[] {"running", "quiet", "finale"}) {
            SeasonDates dates = SeasonDates.parse(true, "{\"phase\":\"" + phase + "\",\"startsAt\":1000}");
            assertTrue(dates.running(), phase);
            assertEquals(1000L, dates.startsAtMillis());
            assertFalse(dates.over());
        }
        assertFalse(SeasonDates.parse(true, "{\"phase\":\"before\"}").running());
        assertFalse(SeasonDates.parse(true, "{\"phase\":\"after\"}").running());
        assertTrue(SeasonDates.parse(true, "{\"phase\":\"after\"}").over());
        assertEquals(77L, SeasonDates.parse(true, "{\"phase\":\"quiet\",\"lastMeteorAt\":77}").lastMeteorAtMillis());
    }

    @Test
    void switchedOffOrUnreadableIsNoSeason() {
        assertEquals(SeasonDates.NONE, SeasonDates.parse(false, "{\"phase\":\"running\",\"startsAt\":1}"));
        for (String bad : new String[] {null, "", "{}", "[]", "nonsense", "{\"phase\":[1]}"}) {
            assertFalse(SeasonDates.parse(true, bad).running(), String.valueOf(bad));
        }
    }

    /** No AscensionLib and no guide on the test's class path: the link answers "no season" and swallows what it is told. */
    @Test
    void withoutTheOtherModsThereIsNoSeason() {
        assertFalse(SeasonLink.on());
        assertFalse(SeasonLink.isFinaleDay());
        assertFalse(SeasonLink.meteorsStopped());
        SeasonLink.count("a", new java.util.UUID(0, 1), "shared_boss", "b", 1);
        SeasonLink.post(null, "meteor.near");
    }
}
