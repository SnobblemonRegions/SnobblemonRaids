package com.cobbleraids.worldboss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Two people who only stand at the crater must not make a lone player's fight longer, and must not hold a place for good. */
class FighterPlacesTest {
    private static final long GRACE = 180_000L;
    private final UUID lone = UUID.randomUUID();
    private final UUID watcher = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();
    private final FighterPlaces places = new FighterPlaces();
    private final Set<UUID> all = new LinkedHashSet<>(List.of(lone, watcher, other));

    @Test
    void twoPeopleStandingThereStopCountingAfterThreeMinutes() {
        for (UUID id : all) places.joined(id, 0L);
        assertEquals(3, places.counting(all, Set.of(lone), GRACE, GRACE), "everybody counts for three minutes after joining");
        for (long now = 1_000L; now <= 400_000L; now += 1_000L) for (UUID id : all) places.seen(id, true, now);
        assertEquals(1, places.counting(all, Set.of(lone), 400_000L, GRACE), "only the one who fights");
    }

    @Test
    void aHitCountsForThreeMinutesAndADuelAsLongAsItLasts() {
        places.joined(lone, 0L);
        places.hit(lone, 100_000L);
        assertEquals(1, places.counting(Set.of(lone), Set.of(), 280_000L, GRACE));
        assertEquals(0, places.counting(Set.of(lone), Set.of(), 280_001L, GRACE));
        assertEquals(1, places.counting(Set.of(lone), Set.of(lone), 9_000_000L, GRACE));
    }

    @Test
    void joiningAgainDoesNotStartTheThreeMinutesAgain() {
        places.joined(watcher, 0L);
        places.joined(watcher, 170_000L);
        assertEquals(0, places.counting(Set.of(watcher), Set.of(), 181_000L, GRACE));
    }

    @Test
    void aPlaceWithoutDamageIsFreeAfterThreeMinutesAway() {
        places.joined(watcher, 0L);
        places.seen(watcher, false, 179_999L);
        assertTrue(places.release(Set.of(watcher), Set.of(), Set.of(), 179_999L).isEmpty());
        assertEquals(List.of(watcher), places.release(Set.of(watcher), Set.of(), Set.of(), 180_000L));
    }

    @Test
    void comingBackDealingDamageOrFightingKeepsThePlace() {
        for (UUID id : all) places.joined(id, 0L);
        places.seen(other, true, 100_000L);
        assertTrue(places.release(all, Set.of(lone), Set.of(watcher), 200_000L).isEmpty());
        assertEquals(List.of(watcher, other), places.release(all, Set.of(lone), Set.of(), 280_000L));
    }

    @Test
    void afterARestartEverybodyGetsThreeMinutesToComeBack() {
        long restart = 5_000_000L;
        places.seen(lone, false, restart);
        assertEquals(1, places.counting(Set.of(lone), Set.of(), restart + 1_000L, GRACE));
        assertTrue(places.release(Set.of(lone), Set.of(), Set.of(), restart + 179_000L).isEmpty());
        assertEquals(List.of(lone), places.release(Set.of(lone), Set.of(), Set.of(), restart + 180_000L));
    }

    @Test
    void aFullCraterOpensWhenSomebodyLeft() {
        Set<UUID> holders = new HashSet<>();
        for (int i = 0; i < 40; i++) holders.add(UUID.randomUUID());
        for (UUID id : holders) places.joined(id, 0L);
        assertFalse(WorldBossRules.hasRoom(holders, lone, 40));
        UUID gone = holders.iterator().next();
        Set<UUID> hit = new HashSet<>(holders);
        hit.remove(gone);
        holders.removeAll(places.release(holders, hit, Set.of(), 180_000L));
        assertFalse(holders.contains(gone));
        assertTrue(WorldBossRules.hasRoom(holders, lone, 40));
    }
}
