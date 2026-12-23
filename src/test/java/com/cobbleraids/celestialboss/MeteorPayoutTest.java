package com.cobbleraids.celestialboss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** A fallen meteor is paid once, whatever crashes or is not ready in between. */
class MeteorPayoutTest {

    private final UUID meteor = new UUID(1, 1);
    private final UUID player = new UUID(2, 2);

    /** AscensionLib and this mod's own save, both of which survive a crash. */
    private class World implements MeteorPayout.Library {
        boolean installed = true;
        boolean open = true;
        boolean settleFails;
        boolean crashInCount;
        boolean crashBeforeTheMark;
        int cores;
        int wins;
        int loot;
        int settleCalls;
        boolean markedPaid;
        Map<UUID, String> lastAnswer;
        private final Map<UUID, String> settled = new HashMap<>();
        private final Set<UUID> counted = new HashSet<>();

        @Override public boolean ready() { return !installed || open; }

        @Override public Map<UUID, String> settle() {
            settleCalls++;
            if (!installed) return Map.of();
            if (settleFails) return null;
            if (!open) return Map.of(player, "DISABLED");
            if (settled.putIfAbsent(player, "GRANTED") != null) return Map.of(player, "ALREADY_GRANTED");
            cores++;
            return Map.of(player, "GRANTED");
        }

        @Override public boolean count(Map<UUID, String> answers) {
            if (crashInCount) throw new IllegalStateException("crash");
            if (installed && counted.add(player)) wins++;
            return true;
        }

        void pay(Map<UUID, String> answers) {
            if (crashBeforeTheMark) throw new IllegalStateException("crash");
            markedPaid = true;
            lastAnswer = answers;
            loot++;
        }

        /** What finishDefeat does: a fight marked paid is not paid again. */
        boolean run(MeteorPayout payout, long now) { return markedPaid || payout.attempt(meteor, now, this, this::pay); }
    }

    @Test
    void aStoreThatIsNotReadyIsWaitedForAndThenPaidOnce() {
        World world = new World();
        world.open = false;
        MeteorPayout payout = new MeteorPayout();
        for (long now = 0; now < 3_600_000L; now += 1_000L) assertFalse(world.run(payout, now), "however long it takes");
        assertTrue(payout.waiting());
        assertFalse(world.markedPaid);
        assertEquals(0, world.settleCalls + world.loot + world.wins);

        world.open = true;
        assertTrue(world.run(payout, 3_600_000L));
        assertFalse(payout.waiting());
        assertTrue(world.run(payout, 3_601_000L));
        assertEquals(1, world.cores);
        assertEquals(1, world.wins);
        assertEquals(1, world.loot);
        assertEquals(Map.of(player, "GRANTED"), world.lastAnswer);
    }

    @Test
    void aStoreThatClosesBetweenTheQuestionAndThePaymentIsWaitedForToo() {
        World world = new World() {
            @Override public boolean ready() { return true; }
        };
        world.open = false;
        MeteorPayout payout = new MeteorPayout();
        for (long now = 0; now < 100_000L; now += 1_000L) assertFalse(world.run(payout, now));
        assertFalse(world.markedPaid);
        world.open = true;
        assertTrue(world.run(payout, 100_000L));
        assertEquals(1, world.loot);
    }

    @Test
    void aCrashAfterTheCoresButBeforeTheMarkPaysNothingTwice() {
        World world = new World();
        world.crashBeforeTheMark = true;
        assertThrows(IllegalStateException.class, () -> world.run(new MeteorPayout(), 0L));
        assertEquals(1, world.cores);
        assertFalse(world.markedPaid, "so the restart finishes it");

        world.crashBeforeTheMark = false;
        MeteorPayout afterRestart = new MeteorPayout();
        assertTrue(world.run(afterRestart, 60_000L));
        assertTrue(world.run(afterRestart, 61_000L), "a second replay");
        assertEquals(1, world.cores);
        assertEquals(1, world.wins);
        assertEquals(1, world.loot);
        assertEquals(Map.of(player, "ALREADY_GRANTED"), world.lastAnswer, "and the player is still told of their cores");
    }

    @Test
    void aCrashWhileCountingLeavesTheFightUnpaid() {
        World world = new World();
        world.crashInCount = true;
        assertThrows(IllegalStateException.class, () -> world.run(new MeteorPayout(), 0L));
        assertFalse(world.markedPaid);
        world.crashInCount = false;
        assertTrue(world.run(new MeteorPayout(), 60_000L));
        assertEquals(1, world.cores);
        assertEquals(1, world.wins);
        assertEquals(1, world.loot);
    }

    @Test
    void withoutAscensionLibTheLootIsPaidAtOnce() {
        World world = new World();
        world.installed = false;
        world.open = false;
        MeteorPayout payout = new MeteorPayout();
        assertTrue(world.run(payout, 0L));
        assertFalse(payout.waiting());
        assertFalse(payout.gaveUp());
        assertEquals(1, world.loot);
        assertEquals(Map.of(), world.lastAnswer);
    }

    @Test
    void aPaymentThatKeepsFailingDoesNotHoldUpTheLootForGood() {
        World world = new World();
        world.settleFails = true;
        MeteorPayout payout = new MeteorPayout();
        long now = 0L;
        while (!world.run(payout, now)) now += 1_000L;
        assertEquals(MeteorPayout.TRIES, world.settleCalls);
        assertEquals((MeteorPayout.TRIES - 1) * MeteorPayout.RETRY_MILLIS, now);
        assertTrue(payout.gaveUp());
        assertEquals(1, world.loot);
        assertEquals(1, world.wins, "the win still counts");
    }

    @Test
    void afterTenMinutesItIsSetAsideAndStillPaidOnceLater() {
        World world = new World();
        world.open = false;
        MeteorPayout payout = new MeteorPayout();
        assertFalse(world.run(payout, 0L));
        assertFalse(payout.setAside(599_999L));
        assertFalse(world.run(payout, 600_000L));
        assertTrue(payout.setAside(600_000L));
        assertFalse(world.markedPaid);
        world.open = true;
        assertTrue(world.run(payout, 9_000_000L));
        assertFalse(payout.setAside(9_000_001L));
        assertEquals(1, world.cores);
        assertEquals(1, world.loot);
    }

    @Test
    void theNextMeteorStartsAfresh() {
        World world = new World();
        world.settleFails = true;
        MeteorPayout payout = new MeteorPayout();
        assertFalse(world.run(payout, 0L));
        world.settleFails = false;
        assertTrue(payout.attempt(new UUID(3, 3), 1L, world, world::pay), "it does not wait out the last one's pause");
        assertFalse(payout.gaveUp());
    }
}
