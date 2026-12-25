package com.cobbleraids.finale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class OpenPaceTest {

    private static final long MILLI = 1_000_000L;

    /** Opens everybody at a fixed cost each, one call a tick. @return how many each tick opened */
    private static List<Integer> ticks(int people, long millisEach, List<Integer> order) {
        Queue<Integer> line = new ArrayDeque<>();
        for (int i = 0; i < people; i++) line.add(i);
        long[] clock = {0};
        List<Integer> ticks = new ArrayList<>();
        while (!line.isEmpty()) {
            ticks.add(OpenPace.run(line::poll, one -> { order.add(one); clock[0] += millisEach * MILLI; }, () -> clock[0]));
            clock[0] += 50 * MILLI;
        }
        return ticks;
    }

    @Test
    @DisplayName("forty battles of any cost: at most the budget and one battle in a tick, nobody left out, all within two seconds")
    void fortyOpen() {
        for (long cost : new long[] {1, 4, 10, 15, 30, 50, 1_100}) {
            List<Integer> order = new ArrayList<>();
            List<Integer> ticks = ticks(40, cost, order);
            assertTrue(ticks.size() <= 40, "40 ticks are two seconds, was " + ticks.size());
            for (int opened : ticks) {
                assertTrue(opened >= 1, "every tick opens one");
                assertTrue((opened - 1) * cost < 15, opened + " of " + cost + " ms in one tick");
            }
            for (int i = 0; i < 40; i++) assertEquals(i, order.get(i));
        }
    }

    @Test
    @DisplayName("a slow battle is alone in its tick, quick ones share it")
    void sizes() {
        assertEquals(List.of(1, 1, 1), ticks(3, 50, new ArrayList<>()));
        assertEquals(List.of(4, 4, 2), ticks(10, 4, new ArrayList<>()));
        assertEquals(0, OpenPace.run(() -> null, one -> { }, () -> 0));
    }

    @Test
    @DisplayName("with a hundred people in line the forty places go to those who battled least, one after the other")
    void leastBattledFirst() {
        StarTurns turns = new StarTurns(40);
        List<UUID> people = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            UUID id = new UUID(0, i);
            people.add(id);
            turns.join(id);
        }
        List<UUID> second = new ArrayList<>();
        for (int round = 0; round < 2; round++) {
            turns.newRound();
            second.clear();
            long[] clock = {0};
            for (int tick = 0; tick < 40; tick++) {
                OpenPace.run(() -> turns.next(id -> true, 0, 1).stream().findFirst().orElse(null), id -> {
                    turns.opened(id, 0);
                    second.add(id);
                    clock[0] += 30 * MILLI;
                }, () -> clock[0]);
            }
            assertEquals(40, turns.taken());
        }
        assertEquals(people.subList(40, 80), second);
    }
}
