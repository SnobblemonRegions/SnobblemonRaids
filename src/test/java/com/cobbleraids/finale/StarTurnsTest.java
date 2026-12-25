package com.cobbleraids.finale;

import static com.cobbleraids.finale.StarTurns.End.AWAY;
import static com.cobbleraids.finale.StarTurns.End.FAILED;
import static com.cobbleraids.finale.StarTurns.End.OUT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cobbleraids.worldboss.WorldBossRules;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class StarTurnsTest {

    private static final int PLACES = WorldBossRules.MAX_PLAYERS;

    private static List<UUID> people(int count) { return IntStream.range(0, count).mapToObj(i -> new UUID(7, i)).toList(); }

    private static StarTurns line(List<UUID> people) {
        StarTurns turns = new StarTurns(PLACES);
        people.forEach(turns::join);
        return turns;
    }

    /** Fills every free place and opens the battles, a few at a time as the server does. */
    private static Set<UUID> fill(StarTurns turns, long now) {
        Set<UUID> opened = new HashSet<>();
        for (List<UUID> next = turns.next(id -> true, now, 4); !next.isEmpty(); next = turns.next(id -> true, now, 4)) {
            for (UUID id : next) {
                assertTrue(opened.add(id), "one place each");
                turns.opened(id, now);
            }
            assertTrue(turns.taken() <= PLACES);
        }
        return opened;
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 12, 40})
    @DisplayName("up to forty people all battle in all three rounds")
    void everybodyEveryRound(int count) {
        List<UUID> people = people(count);
        StarTurns turns = line(people);
        for (int round = 1; round <= 3; round++) {
            turns.newRound();
            assertEquals(new HashSet<>(people), fill(turns, round));
        }
    }

    @Test
    @DisplayName("41 people: the one left over comes first in the next round, and nobody ever sits out twice")
    void fortyOne() {
        List<UUID> people = people(41);
        StarTurns turns = line(people);
        turns.newRound();
        assertFalse(fill(turns, 1).contains(people.get(40)));
        assertEquals(1, turns.waiting());
        turns.newRound();
        assertEquals(people.get(40), turns.next(id -> true, 2, 1).getFirst());
        turns.opened(people.get(40), 2);
        fill(turns, 2);
        turns.newRound();
        fill(turns, 3);
        for (UUID id : people) assertTrue(turns.battles(id) >= 2, "battled in at least two of three rounds");
    }

    @Test
    @DisplayName("100 people whose battles all last the whole round: 120 places, and everybody has battled")
    void hundredLongBattles() {
        List<UUID> people = people(100);
        StarTurns turns = line(people);
        for (int round = 1; round <= 3; round++) {
            turns.newRound();
            assertEquals(PLACES, fill(turns, round).size());
        }
        for (UUID id : people) assertTrue(turns.battles(id) == 1 || turns.battles(id) == 2);
        assertEquals(120, people.stream().mapToInt(turns::battles).sum());
    }

    @Test
    @DisplayName("a place that becomes free goes at once to somebody who has not battled, and whoever fainted waits for the next round")
    void freePlace() {
        List<UUID> people = people(42);
        StarTurns turns = line(people);
        turns.newRound();
        fill(turns, 1);
        turns.ended(people.get(0), OUT, 2);
        assertEquals(List.of(people.get(40)), turns.next(id -> true, 2, 4));
        turns.opened(people.get(40), 2);
        turns.ended(people.get(1), OUT, 3);
        turns.ended(people.get(2), OUT, 3);
        assertEquals(List.of(people.get(41)), turns.next(id -> true, 3, 4), "nobody who fainted comes back in this round");
        assertTrue(turns.isOut(people.get(0)));
        turns.newRound();
        assertFalse(turns.isOut(people.get(0)));
    }

    @Test
    @DisplayName("100 people who faint, log out, come back and walk away at random: never over forty places, and everybody battles")
    void hundredAtRandom() {
        for (int seed = 0; seed < 50; seed++) {
            Random random = new Random(seed);
            List<UUID> people = people(100);
            StarTurns turns = line(people);
            Set<UUID> battling = new HashSet<>();
            Set<UUID> offline = new HashSet<>();
            for (int round = 1; round <= 3; round++) {
                turns.newRound();
                battling.clear();
                for (int second = 0; second < 240; second++) {
                    long now = (round * 1_000L + second) * 1_000L;
                    if (random.nextInt(4) == 0) {
                        UUID id = people.get(random.nextInt(100));
                        if (!offline.remove(id)) {
                            offline.add(id);
                            if (battling.remove(id)) turns.ended(id, AWAY, now);
                        }
                    }
                    if (!battling.isEmpty() && random.nextInt(6) == 0) {
                        UUID id = battling.iterator().next();
                        battling.remove(id);
                        turns.ended(id, OUT, now);
                    }
                    for (UUID id : turns.next(other -> !offline.contains(other), now, 80)) {
                        assertFalse(offline.contains(id));
                        turns.opened(id, now);
                        assertTrue(battling.add(id));
                    }
                    assertEquals(battling.size(), turns.taken(), "no place is lost");
                    assertTrue(turns.taken() <= PLACES);
                }
            }
            for (UUID id : people) if (!offline.contains(id)) assertTrue(turns.battles(id) >= 1, "seed " + seed);
        }
    }

    @Test
    @DisplayName("somebody who cannot battle right now is passed over and keeps their turn")
    void notReady() {
        List<UUID> people = people(3);
        StarTurns turns = line(people);
        turns.newRound();
        assertEquals(people.subList(1, 3), turns.next(id -> !id.equals(people.get(0)), 1, 4));
        assertEquals(List.of(people.get(0)), turns.next(id -> true, 2, 4));
    }

    @Test
    @DisplayName("logging out frees the place, and back in the same round they stand behind those who have not battled")
    void loggedOut() {
        List<UUID> people = people(41);
        StarTurns turns = line(people);
        turns.newRound();
        fill(turns, 1);
        turns.ended(people.get(5), AWAY, 2);
        assertEquals(List.of(people.get(40)), turns.next(id -> true, 2, 4));
        turns.ended(people.get(6), OUT, 3);
        assertEquals(List.of(people.get(5)), turns.next(id -> true, 3, 4), "back in: only their connection failed them");
    }

    @Test
    @DisplayName("a battle that does not open costs no turn, and is tried again a little later")
    void failed() {
        List<UUID> people = people(1);
        StarTurns turns = line(people);
        turns.newRound();
        turns.next(id -> true, 1, 4);
        turns.ended(people.get(0), FAILED, 1);
        assertEquals(0, turns.battles(people.get(0)));
        assertTrue(turns.next(id -> true, 2, 4).isEmpty());
        assertEquals(people, turns.next(id -> true, 1 + StarTurns.RETRY_MILLIS, 4));
    }

    @Test
    @DisplayName("whoever does nothing gives way, but only to somebody who has battled less, and only when it is full")
    void idle() {
        long late = 1 + StarTurns.IDLE_MILLIS;
        StarTurns alone = line(people(40));
        alone.newRound();
        fill(alone, 1);
        assertTrue(alone.idle(id -> true, late).isEmpty(), "nobody waits");

        List<UUID> people = people(41);
        StarTurns turns = line(people);
        turns.newRound();
        fill(turns, 1);
        for (UUID id : people.subList(1, 40)) turns.hit(id, late - 1);
        assertTrue(turns.idle(id -> true, late - 1).isEmpty());
        assertTrue(turns.idle(id -> false, late).isEmpty(), "the one who waits cannot battle now");
        assertEquals(List.of(people.get(0)), turns.idle(id -> true, late));
        turns.ended(people.get(0), OUT, late);
        assertEquals(List.of(people.get(40)), turns.next(id -> true, late, 4));
    }

    @Test
    @DisplayName("leaving the line, a second join and a second end change nothing twice; a new show knows nobody")
    void small() {
        List<UUID> people = people(2);
        StarTurns turns = line(people);
        assertFalse(turns.join(people.get(0)));
        turns.newRound();
        fill(turns, 1);
        turns.ended(people.get(0), AWAY, 2);
        turns.ended(people.get(0), OUT, 2);
        assertFalse(turns.isOut(people.get(0)), "the first end counts");
        assertTrue(turns.quit(people.get(0)));
        assertTrue(turns.next(id -> true, 3, 4).isEmpty());
        turns.clear();
        assertEquals(0, turns.taken());
        assertFalse(turns.inLine(people.get(1)));
        assertEquals(0, turns.battles(people.get(1)));
    }
}
