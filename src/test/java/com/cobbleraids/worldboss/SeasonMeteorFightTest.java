package com.cobbleraids.worldboss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cobbleraids.celestialboss.CelestialBoss;
import com.cobbleraids.config.RaidRarityTier;
import com.cobbleraids.lifecycle.RaidOutcome;
import com.cobbleraids.lifecycle.RaidRewardEligibility;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/** The cases the season plan wants settled before the wipe, as far as they can be played without a server. */
class SeasonMeteorFightTest {
    private static final WorldBossConfig.Meteor SEASON = WorldBossConfig.defaults().meteorFor(true);
    private static final Map<Integer, Float> WEIGHTS = SEASON.season().hitWeights();
    /** What the plan guesses one level 100 player deals in a minute. */
    private static final float DAMAGE_A_MINUTE = 1700f;

    private final UUID low = UUID.randomUUID();
    private final UUID high = UUID.randomUUID();

    private static WorldBossState smallMeteor(float pool) {
        WorldBossState state = new WorldBossState();
        state.begin(WorldBossKind.METEOR, UUID.randomUUID(), "cobbleraids:gengar", "minecraft:overworld", 0, 70, 0, 10L, 20L,
                new WorldBossPool(pool), false);
        state.setMeteorSize("small");
        state.setSeasonRules(true);
        return state;
    }

    private static WorldBossState restart(WorldBossState state) {
        return WorldBossState.factory().deserializer().apply(state.save(new CompoundTag(), null), null);
    }

    /** What the damage formula gives with the plan's typical move, training and items: power, effort values, extra. */
    private static double hit(int level, double power, int ev, double extra) {
        double trained = (2 * 90 + 31 + ev / 4) * level / 100 + 5;
        double plain = (2 * 90 + 31) * level / 100 + 5;
        return (((2.0 * level / 5 + 2) * power * trained / plain) / 50 + 2) * 1.5 * extra;
    }

    @Test
    void theWeightTableIsTheOneTheFormulaGives() {
        double top = hit(100, 95, 252, 1.35);
        double[][] kit = {{20, 50, 0, 1.0}, {25, 55, 0, 1.0}, {32, 60, 20, 1.0}, {38, 65, 40, 1.05}, {45, 70, 60, 1.05}, {52, 75, 80, 1.1},
                {58, 80, 100, 1.1}, {65, 80, 140, 1.15}, {70, 85, 160, 1.15}, {85, 90, 220, 1.25}, {100, 95, 252, 1.35}};
        for (double[] row : kit) {
            int level = (int) row[0];
            assertEquals(top / hit(level, row[1], (int) row[2], row[3]), MeteorWeights.weight(WEIGHTS, level), 0.011, "level " + level);
        }
        assertEquals(kit.length, WEIGHTS.size());
    }

    @Test
    void aWeightBetweenTwoStepsLiesBetweenThemAndPastTheEndsItIsTheLast() {
        float between = MeteorWeights.weight(WEIGHTS, 28);
        assertTrue(between < MeteorWeights.weight(WEIGHTS, 25) && between > MeteorWeights.weight(WEIGHTS, 32));
        assertEquals(MeteorWeights.weight(WEIGHTS, 20), MeteorWeights.weight(WEIGHTS, 5));
        assertEquals(1f, MeteorWeights.weight(WEIGHTS, 100));
        assertEquals(1f, MeteorWeights.weight(Map.of(), 25), "no table: every hit counts once");
    }

    @Test
    void aCap25AndACap100PlayerDoTheSamePartOfASmallMeteor() {
        WorldBossPool pool = new WorldBossPool(CelestialBoss.pool(SEASON, "small", 2));
        float lowWeight = MeteorWeights.weight(WEIGHTS, 25);
        for (int turn = 0; turn < 10; turn++) {
            pool.strike(high, 300f);
            pool.strike(low, 300f / lowWeight * lowWeight);   // the same slice of a bar that is that much smaller
        }
        assertEquals(0.5, pool.shareOf(low), 1e-4);
        assertEquals(pool.current() / pool.max(), (pool.current() / lowWeight) / (pool.max() / lowWeight), 1e-5, "both bars show the same percentage");
        assertEquals(MeteorPay.EARLY, MeteorPay.of("EARLY", 25, 0.5, 2, true));
        assertEquals(MeteorPay.FULL, MeteorPay.of("GRANTED", 100, 0.5, 2, true));
    }

    @Test
    void aLoneCap25PlayerCanBringASmallMeteorDownInTime() {
        WorldBossPool pool = new WorldBossPool(CelestialBoss.pool(SEASON, "small", 1));
        float weight = MeteorWeights.weight(WEIGHTS, 25);
        int minutes = 0;
        while (pool.current() > 0f && minutes < 60) {
            pool.strike(low, DAMAGE_A_MINUTE / weight * weight);
            minutes++;
        }
        assertTrue(minutes < SEASON.size("small").lifetimeMinutes(), "took " + minutes + " minutes");
        assertEquals(3 * 5000f, CelestialBoss.pool(WorldBossConfig.defaults().meteorFor(false), "small", 1) / 3, 0.5f,
                "without the season a lone player still faces three players' pool");
    }

    @Test
    void roundingNeverLeavesAnUnbeatableSliver() {
        float weight = MeteorWeights.weight(WEIGHTS, 25);
        assertTrue(MeteorWeights.nothingLeft(4f, weight), "under half a point on this bar");
        assertFalse(MeteorWeights.nothingLeft(5f, weight));
        assertTrue(MeteorWeights.nothingLeft(0.4f, 1f));
        assertFalse(MeteorWeights.nothingLeft(0.6f, 1f));
    }

    @Test
    void aRestartInTheMiddleKeepsTheCapsTheHitsAndTheRules() {
        WorldBossState state = smallMeteor(15_000f);
        state.addParticipant(low);
        state.fighters().join(low, 25);
        state.fighters().rode(low);
        for (int i = 0; i < 4; i++) state.fighters().hit(low);
        for (int i = 0; i < 59; i++) state.fighters().second(low);
        state.pool().strike(low, 700f);
        state.markLastMeteor(99L);

        WorldBossState loaded = restart(state);
        assertTrue(loaded.seasonRules());
        assertEquals("small", loaded.meteorSize());
        assertEquals(25, loaded.fighters().cap(low, 32), "the badge earned meanwhile changes nothing until the next meteor");
        assertFalse(loaded.fighters().fought(low));
        loaded.fighters().second(low);
        assertTrue(loaded.fighters().fought(low), "the 60th second");
        assertTrue(loaded.fighters().hasRidden(low));
        assertTrue(loaded.fighters().mayGoBack(low));
        assertEquals(700f, loaded.pool().contributionOf(low));
        assertEquals(99L, loaded.lastMeteorFallen());

        loaded.begin(WorldBossKind.METEOR, UUID.randomUUID(), "cobbleraids:gengar", "minecraft:overworld", 0, 70, 0, 30L, 40L, new WorldBossPool(1f), false);
        assertFalse(loaded.seasonRules());
        assertEquals(32, loaded.fighters().cap(low, 32), "the next meteor asks again");
        assertEquals(99L, loaded.lastMeteorFallen(), "the last meteor is remembered for good");
    }

    @Test
    void aStateSavedBeforeTheSeasonExistedLoads() {
        CompoundTag old = smallMeteor(100f).save(new CompoundTag(), null);
        old.remove("season_rules");
        old.remove("fighters");
        old.remove("last_meteor");
        WorldBossState loaded = WorldBossState.factory().deserializer().apply(old, null);
        assertFalse(loaded.seasonRules());
        assertTrue(loaded.fighters().entries().isEmpty());
        assertEquals(0L, loaded.lastMeteorFallen());
    }

    @Test
    void whoIsOfflineAtThePayoutIsPaidByWhatWasSaved() {
        WorldBossState state = smallMeteor(15_000f);
        state.fighters().join(low, 25);
        state.fighters().join(high, 100);
        for (int i = 0; i < 5; i++) state.fighters().hit(low);
        WorldBossState loaded = restart(state);
        assertEquals(Map.of(low, 25, high, 100), loaded.fighters().caps(List.of(low, high)));
        assertTrue(loaded.fighters().fought(low), "five hits");
        assertEquals(MeteorPay.EARLY, MeteorPay.of(null, 25, 0.001, 8, loaded.fighters().fought(low)), "paid beside seven strong players");
    }

    @Test
    void theWayBackOutlivesARestartAndTheNextBossButNotItsAge() {
        WayBack way = new WayBack("minecraft:the_nether", 1.5, 64, -7.25, 90f, -10f, 1_000L);
        WorldBossState state = smallMeteor(15_000f);
        state.setWayBack(low, way, 1_000L);
        state.finish(5L);
        WorldBossState loaded = restart(state);
        assertEquals(Map.of(low, way), loaded.waysBack());
        loaded.begin(WorldBossKind.DAILY, UUID.randomUUID(), "cobbleraids:mewtwo", "minecraft:overworld", 0, 0, 0, 0L, 0L, new WorldBossPool(1000f), false);
        assertEquals(way, restart(loaded).waysBack().get(low), "the next boss does not strand anybody");

        loaded.setWayBack(low, null, 2_000L);
        assertTrue(restart(loaded).waysBack().isEmpty(), "used once, also across a restart");

        loaded.setWayBack(low, way, 1_000L);
        loaded.setWayBack(high, null, 1_000L + WorldBossRules.ORIGIN_TTL_MILLIS + 1);
        assertTrue(loaded.waysBack().isEmpty(), "a stale one is dropped");
    }

    @Test
    void aPayoutSetAsideOutlivesTheNextBossAndARestart() {
        WorldBossState state = smallMeteor(1_000f);
        UUID boss = state.bossId();
        state.fighters().join(low, 25);
        for (int i = 0; i < 5; i++) state.fighters().hit(low);
        state.pool().strike(low, 1_000f);
        assertTrue(state.pool().claimDefeat());
        state.owe();
        state.finish(5L);
        state = restart(state);
        state.begin(WorldBossKind.DAILY, UUID.randomUUID(), "cobbleraids:mewtwo", "minecraft:overworld", 0, 0, 0, 0L, 0L, new WorldBossPool(1000f), false);
        state = restart(state);
        WorldBossState owed = state.owedPayout().orElseThrow();
        assertEquals(boss, owed.bossId());
        assertEquals("small", owed.meteorSize());
        assertTrue(owed.seasonRules());
        assertFalse(owed.rewardsPaid());
        assertEquals(Map.of(low, 1_000f), owed.pool().contributions());
        assertEquals(25, owed.fighters().cap(low, 100));
        assertTrue(owed.fighters().fought(low));
        assertEquals(WorldBossKind.DAILY, state.kind(), "the boss that is up is untouched");
        state.owedPaid();
        assertTrue(restart(state).owedPayout().isEmpty(), "paid once");
    }

    @Test
    void towersIslandsAndDungeonsAreRuns() {
        for (String world : List.of("cobbletowers:tower", "ascensionlib:atlas", "ascensionlib:legends_dusk", "fantasy:qwertz")) {
            assertTrue(WorldBossRules.runWorld(ResourceLocation.parse(world).getNamespace()), world);
        }
        for (String world : List.of("minecraft:overworld", "minecraft:the_nether", "snobblemon:hub")) {
            assertFalse(WorldBossRules.runWorld(ResourceLocation.parse(world).getNamespace()), world);
        }
    }

    @Test
    void aStateThatNeverHadABossKeepsItsWaysBack() {
        WorldBossState state = new WorldBossState();
        assertFalse(state.save(new CompoundTag(), null).contains("ways_back"), "nothing is written without a rider");
        state.setWayBack(low, new WayBack("minecraft:overworld", 0, 0, 0, 0f, 0f, 5L), 5L);
        assertEquals(1, restart(state).waysBack().size());
    }

    /**
     * One real fighter, and one who starts a duel, does nothing and leaves again. Seconds until the boss falls, or -1 when it still stands after
     * {@code limit} seconds.
     */
    private int fight(int perMinute, int inDuel, int outside, int limit) {
        WorldBossState state = smallMeteor(15_000f);
        MeteorFighters fighters = state.fighters();
        FighterPlaces places = new FighterPlaces();
        Set<UUID> holders = Set.of(low, high);
        for (UUID id : holders) places.joined(id, 0L);
        for (int second = 1; second <= limit; second++) {
            long now = second * 1_000L;
            boolean dueling = inDuel > 0 && second % (inDuel + outside) < inDuel;
            if (inDuel > 0 && second % (inDuel + outside) == inDuel) places.duelEnded(low, now);
            places.hit(high, now);
            fighters.size(state.pool(), places.who(holders, dueling ? Set.of(low, high) : Set.of(high), now, 180_000L), n -> 15_000.0 * Math.max(1, n));
            state.pool().strike(high, perMinute / 60f);
            if (state.pool().current() <= 0f) return second;
        }
        return -1;
    }

    @Test
    void goingInAndOutOfDuelsDoesNotHealTheMeteor() {
        int alone = fight(3_400, 0, 0, 3_600);
        assertTrue(alone > 0);
        for (int[] cycle : new int[][] {{5, 5}, {10, 10}, {30, 30}, {5, 190}, {60, 190}}) {
            int beside = fight(3_400, cycle[0], cycle[1], 3_600);
            assertTrue(beside > 0 && beside <= alone * 2 + 1, "in " + cycle[0] + " s, out " + cycle[1] + " s: " + beside + " s, alone " + alone);
        }
    }

    @Test
    void comingBackKeepsThePercentageAlsoAfterARestartAndSomebodyNewBringsAFullPart() {
        WorldBossState state = smallMeteor(1_000f);
        for (UUID id : List.of(low, high)) state.fighters().join(id, 25);
        java.util.function.IntToDoubleFunction size = n -> 1_000.0 * Math.max(1, n);
        state.fighters().size(state.pool(), Set.of(low, high), size);
        assertEquals(2_000f, state.pool().current(), "both bring a full part the first time");
        state.pool().strike(high, 1_000f);
        for (int i = 0; i < 20; i++) {
            state.fighters().size(state.pool(), Set.of(high), size);
            assertEquals(500f, state.pool().current(), 0.5f);
            state = restart(state);
            state.fighters().size(state.pool(), Set.of(low, high), size);
            assertEquals(2_000f, state.pool().max(), 0.5f);
            assertEquals(1_000f, state.pool().current(), 0.5f, "half before, half after");
        }
        UUID late = new UUID(9, 9);
        state.fighters().join(late, 25);
        state.fighters().size(state.pool(), Set.of(low, high, late), size);
        assertEquals(2_000f, state.pool().current(), 0.5f);
        assertEquals(3_000f, state.pool().max(), 0.5f);
        // One leaves in the same second as somebody new comes: the size stays, and the new part is still whole.
        UUID later = new UUID(9, 10);
        state.fighters().join(later, 25);
        state.fighters().size(state.pool(), Set.of(low, high, later), size);
        assertEquals(3_000f, state.pool().max(), 0.5f);
        assertEquals(2_000f * 2 / 3 + 1_000f, state.pool().current(), 0.5f);
    }

    @Test
    void theCapIsTheOneOfTheFirstJoin() {
        MeteorFighters fighters = new MeteorFighters();
        assertEquals(45, fighters.cap(low, 45), "before joining it is the one they have now");
        fighters.join(low, 45);
        fighters.join(low, 52);
        assertEquals(45, fighters.cap(low, 52));
        fighters.join(high, Integer.MAX_VALUE);
        assertEquals(100, fighters.cap(high, Integer.MAX_VALUE), "no level cap mod counts as 100");
    }

    @Test
    void aStarRideGoesOnceEachWay() {
        MeteorFighters fighters = new MeteorFighters();
        assertFalse(fighters.mayGoBack(low), "whoever walked here walks back");
        fighters.rode(low);
        assertTrue(fighters.hasRidden(low));
        assertEquals(25, fighters.cap(low, 25), "riding there is not joining");
        fighters.returned(low);
        assertFalse(fighters.mayGoBack(low));
        assertTrue(fighters.hasRidden(low));
    }

    @Test
    void lowPlayersArePaidForFightingAndNotForOneHit() {
        assertEquals(MeteorPay.EARLY, MeteorPay.of("EARLY_FULL", 45, 0.1, 5, true), "all eight cores used up: still loot");
        assertEquals(MeteorPay.EARLY, MeteorPay.of("EARLY", 25, 0.0001, 9, false), "the first meteor pays for any hit");
        assertEquals(MeteorPay.NONE, MeteorPay.of("TOO_SMALL", 25, 0.0001, 9, false));
        assertEquals(MeteorPay.NONE, MeteorPay.of(null, 25, 0.0001, 9, false), "the library is missing: the same rule here");
        assertEquals(MeteorPay.EARLY, MeteorPay.of("DISABLED", 25, 0.2, 5, false));
        assertEquals(MeteorPay.FULL, MeteorPay.of("TOO_SMALL", 85, 0.0001, 9, false), "from cap 85 as before the season");
        assertTrue(MeteorPay.fairPart(0.05, 5));
        assertFalse(MeteorPay.fairPart(0.049, 5));
        assertFalse(MeteorPay.fairPart(0, 1));
    }

    @Test
    void anEarlyClaimIsAStarterRaidsAndTheOthersAreTheBosss() {
        Map<UUID, Float> damage = new LinkedHashMap<>(Map.of(low, 1f, high, 1f));
        RaidRewardEligibility claims = new RaidRewardEligibility(UUID.randomUUID(), ResourceLocation.parse("cobbleraids:mewtwo"), RaidOutcome.VICTORY,
                damage, damage.keySet(), 10, "", "", "world_boss", Map.of(), false, Set.of(low));
        assertEquals(RaidRarityTier.STARTER, claims.tierFor(low, RaidRarityTier.MYTHICAL));
        assertEquals("starter", claims.tablesFor(low));
        assertEquals(RaidRarityTier.MYTHICAL, claims.tierFor(high, RaidRarityTier.MYTHICAL));
        assertEquals("world_boss", claims.tablesFor(high));
    }
}
