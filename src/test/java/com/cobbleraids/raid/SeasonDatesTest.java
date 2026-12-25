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

    /** The finale on Saturday 13 February 2027, 8 pm in New York; its second show is on Sunday at 2 pm. Doors half an hour before each. */
    @Test
    void nothingRunsIntoTheDoorsOfEitherShow() {
        java.time.ZoneId zone = java.time.ZoneId.of("America/New_York");
        java.util.function.Function<String, Long> at = time -> java.time.LocalDateTime.parse(time).atZone(zone).toInstant().toEpochMilli();
        SeasonDates dates = SeasonDates.parse(true, "{\"phase\":\"after\",\"finaleAt\":" + at.apply("2027-02-13T20:00") + "}");
        assertFalse(dates.runsIntoShow(at.apply("2027-02-13T17:00"), at.apply("2027-02-13T19:30")), "gone when the doors open");
        assertTrue(dates.runsIntoShow(at.apply("2027-02-13T17:00"), at.apply("2027-02-13T19:31")));
        assertTrue(dates.runsIntoShow(at.apply("2027-02-12T19:00"), at.apply("2027-02-15T19:00")));
        assertFalse(dates.runsIntoShow(at.apply("2027-02-13T22:00"), at.apply("2027-02-14T13:30")));
        assertTrue(dates.runsIntoShow(at.apply("2027-02-14T12:00"), at.apply("2027-02-14T14:00")));
        assertFalse(dates.runsIntoShow(at.apply("2027-02-14T19:00"), at.apply("2027-02-14T21:00")), "after both shows");
        // The night the clocks change is no longer or shorter for the second show.
        SeasonDates march = SeasonDates.parse(true, "{\"finaleAt\":" + at.apply("2027-03-13T20:00") + "}");
        assertFalse(march.runsIntoShow(at.apply("2027-03-14T09:00"), at.apply("2027-03-14T13:30")));
        assertTrue(march.runsIntoShow(at.apply("2027-03-14T09:00"), at.apply("2027-03-14T13:31")));
        assertFalse(SeasonDates.NONE.runsIntoShow(0L, Long.MAX_VALUE), "no season, no show");
        // Staff moved the first show past midnight, and the calendar tells the second: not the day after the first.
        SeasonDates moved = SeasonDates.parse(true, "{\"finaleAt\":" + at.apply("2027-02-14T00:30") + ",\"encoreAt\":" + at.apply("2027-02-14T15:00") + "}");
        assertTrue(moved.runsIntoShow(at.apply("2027-02-13T23:00"), at.apply("2027-02-14T00:01")));
        assertFalse(moved.runsIntoShow(at.apply("2027-02-14T09:00"), at.apply("2027-02-14T14:30")));
        assertTrue(moved.runsIntoShow(at.apply("2027-02-14T09:00"), at.apply("2027-02-14T14:31")));
        assertFalse(moved.runsIntoShow(at.apply("2027-02-15T12:00"), at.apply("2027-02-15T14:00")), "nothing on Monday");
        assertTrue(SeasonDates.parse(true, "{\"encoreAt\":" + at.apply("2027-02-14T14:00") + "}")
                .runsIntoShow(at.apply("2027-02-14T12:00"), at.apply("2027-02-14T14:00")), "only the second is known");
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
