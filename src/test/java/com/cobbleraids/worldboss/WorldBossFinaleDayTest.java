package com.cobbleraids.worldboss;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** The daily boss's slot is 19:00 in New York, 23:00 UTC in July. */
class WorldBossFinaleDayTest {
    private static final WorldBossConfig.Daily DAILY = WorldBossConfig.Daily.defaults();

    private static Optional<String> skip(String at, String lastDay) {
        return WorldBossDaily.dayToSkip(Instant.parse(at), DAILY, lastDay);
    }

    @Test
    void theDayIsMarkedUsedFromSixInTheEvening() {
        assertEquals(Optional.empty(), skip("2026-07-04T21:59:59Z", ""));
        assertEquals(Optional.of("2026-07-04"), skip("2026-07-04T22:00:00Z", "2026-07-03"));
        assertEquals(Optional.of("2026-07-04"), skip("2026-07-04T23:59:59Z", ""), "a server that comes up late still marks it");
        assertEquals(Optional.empty(), skip("2026-07-05T00:00:00Z", ""), "the late start is over");
        assertEquals(Optional.empty(), skip("2026-07-04T22:00:00Z", "2026-07-04"), "once");
    }

    @Test
    void aMarkedDayNeverStartsAndTheNextDayDoes() {
        assertEquals(Optional.empty(), WorldBossDaily.dueDay(Instant.parse("2026-07-04T23:30:00Z"), DAILY, "2026-07-04"));
        assertEquals(Optional.of("2026-07-05"), WorldBossDaily.dueDay(Instant.parse("2026-07-05T23:00:00Z"), DAILY, "2026-07-04"));
    }
}
