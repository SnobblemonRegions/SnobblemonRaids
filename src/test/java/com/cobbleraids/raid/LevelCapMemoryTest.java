package com.cobbleraids.raid;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;
import org.junit.jupiter.api.Test;

/** One failed read of a level cap opens nothing, and closes nothing for anybody else. */
class LevelCapMemoryTest {

    private final LevelCapMemory memory = new LevelCapMemory();
    private final UUID ann = UUID.randomUUID();
    private final UUID ben = UUID.randomUUID();
    private int logs;

    private int good(UUID who, int cap, long now) { return memory.read(who, () -> cap, now, (f, used) -> logs++); }

    private int bad(UUID who, long now) {
        return memory.read(who, () -> { throw new IllegalStateException("cap mod"); }, now, (f, used) -> logs++);
    }

    @Test
    void aFailedReadKeepsThatPlayersLastCap() {
        assertEquals(45, good(ann, 45, 0));
        assertEquals(45, bad(ann, 10));
        assertEquals(52, good(ann, 52, 20), "the next call asks again");
        assertEquals(52, bad(ann, 30));
    }

    @Test
    void aPlayerNeverReadCountsAsTheLowestCapNotAsUncapped() {
        assertEquals(20, bad(ben, 0));
    }

    @Test
    void oneFailureChangesNothingForAnybodyElse() {
        bad(ann, 0);
        assertEquals(100, good(ben, 100, 1));
        assertEquals(25, good(ann, 25, 2));
    }

    @Test
    void anAnswerThatIsNoCapIsAFailure() {
        assertEquals(20, memory.read(ann, () -> null, 0, (f, used) -> logs++));
        assertEquals(20, memory.read(ann, () -> 0, 0, (f, used) -> logs++));
    }

    @Test
    void itLogsOnceAMinuteAtMost() {
        for (int second = 0; second < 60; second++) bad(ann, second * 1000L);
        assertEquals(1, logs);
        bad(ann, 60_000L);
        assertEquals(2, logs);
    }
}
