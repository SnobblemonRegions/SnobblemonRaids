package com.cobbleraids.worldboss;

import static org.junit.jupiter.api.Assertions.*;
import com.cobbleraids.catching.WorldBossPointsFixture;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Real journal + point-file boundary, without fabricating live calibration or a native victory. */
class WorldBossOutcomeRecoveryIntegrationTest {
    @TempDir Path directory;
    private static final UUID PLAYER = new UUID(2, 2), UNQUALIFIED = new UUID(3, 3);
    private WorldBossJournal journal;
    private WorldBossState state;
    private WorldBossPointsFixture points;
    private void commit() throws Exception {
        var root = new CompoundTag(); root.put("data", state.save(new CompoundTag(), null));
        state.commitRoot(directory.resolve("state.dat"), root);
    }
    private void restart() throws Exception {
        points.reload();
        journal = WorldBossJournal.open(directory.resolve("state.journal"), directory.resolve("journal.head"), null);
        journal.reconcile(journal.installation(), points.proofs());
        state = WorldBossState.load(journal.snapshot().getCompound("data"), null);
        assertFalse(state.isQuarantined());
        // Mirrors the native recovery adapter's final binding; no production visibility is widened for a test.
        var authority = WorldBossState.class.getDeclaredField("journal"); authority.setAccessible(true); authority.set(state, journal);
    }
    private void setupVictory() throws Exception {
        journal = WorldBossJournal.open(directory.resolve("state.journal"), directory.resolve("journal.head"), null);
        points = new WorldBossPointsFixture(directory.resolve("points"), journal.installation());
        state = new WorldBossState(journal);
        var campaign = WorldBossCampaignTest.planned(); var event = campaign.require(WorldBossCampaignTest.KEY);
        campaign = campaign.transition(event.key(), event.eventId(), WorldBossCampaign.Status.PREPARING, "", WorldBossCampaignTest.PREP);
        state.campaign(campaign);
        state.begin(event.eventId(), event.definition(), "minecraft:overworld", 0, 64, 0, WorldBossCampaignTest.PREP, 0, new WorldBossPool(1), true);
        state.configureAudience(74);
        state.clock(WorldBossClock.begin(0, WorldBossCampaignTest.PREP));
        state.stageOpeningRules(WorldBossOpeningRules.capture(WorldBossConfig.defaults(),
                new WorldBossCalibration(event.definition(), "a".repeat(64), BigDecimal.valueOf(100), "unit integration fixture only")));
        state.configureWardPylon(new WorldBossWards.Pylon("minecraft:overworld", 2, 64, 2)); state.bindOccurrence(event.key());
        state.freezeOpening(List.of(PLAYER, UNQUALIFIED, new UUID(0, 3), new UUID(0, 4), new UUID(0, 5)));
        state.clock(state.clock().advance(0, WorldBossCampaignTest.COMBAT, true));
        state.campaign(state.campaign().transition(event.key(), event.eventId(), WorldBossCampaign.Status.OPEN, "", WorldBossCampaignTest.COMBAT));
        for (int index = 0; index < 2; index++) {
            var duel = UUID.randomUUID(); state.merit().register(duel, PLAYER);
            for (int turn = 1; turn <= 5; turn++) state.damageAction(duel, PLAYER, turn, turn, 1, 5);
        }
        var last = UUID.randomUUID(); state.merit().register(last, UNQUALIFIED);
        state.damageAction(last, UNQUALIFIED, 1, 1, Float.MAX_VALUE, 5); state.pool().claimDefeat();
        assertTrue(state.freezeWorldheartVictory(WorldBossCampaignTest.COMBAT + 1));
        assertFalse(state.testMode()); assertEquals(Map.of(PLAYER, 200), state.rewardPlan());
        commit();
    }
    @ParameterizedTest(name = "restart after settlement boundary {0}")
    @ValueSource(ints = {0, 1, 2, 3, 4})
    void victoryKeepsExactRecipientsCoinsCollectionLegacyAndTranscriptAcrossFiles(int boundary) throws Exception {
        setupVictory(); var event = state.bossId(); var character = state.campaignEvent().characterId();
        var collection = state.collection().snapshot();
        assertThrows(IllegalStateException.class, () -> state.qualifiedPlayers(event), "unsecured points cannot be advertised to integrations");
        if (boundary == 0) restart();
        assertEquals(journal.installation(), state.recoveryInstallation(event, state.rewardPlan()));
        points.settle(event, state.rewardPlan());
        if (boundary == 1) restart();
        // Replay the actual point writer while the event still says payment is pending.
        points.settle(event, state.rewardPlan()); assertEquals(200, points.balance(PLAYER)); assertEquals(0, points.balance(UNQUALIFIED));
        assertFalse(state.freezeWorldheartVictory(WorldBossCampaignTest.COMBAT + 2));
        state.markRewardsPaid(); commit();
        if (boundary == 2) restart();
        assertEquals(Set.of(PLAYER), state.qualifiedPlayers(event));
        state.recordScene(WorldBossSceneScript.Kind.VICTORY, WorldBossCampaignTest.COMBAT + 3); commit();
        if (boundary == 3) restart();
        state.recordScene(WorldBossSceneScript.Kind.VICTORY, WorldBossCampaignTest.COMBAT + 4);
        state.markDefeatAnnounced(); state.finish(WorldBossCampaignTest.COMBAT + 5); commit();
        if (boundary == 4) restart();
        restart(); points.settle(event, state.rewardPlan());
        assertEquals(200, points.balance(PLAYER)); assertEquals(0, points.balance(UNQUALIFIED));
        assertEquals(collection, state.collection().snapshot());
        assertEquals(1, state.collection().progress(PLAYER, character).steps());
        assertEquals(0, state.collection().progress(UNQUALIFIED, character).steps());
        assertEquals(2, state.campaign().active().awakening()); assertEquals(1, state.campaign().active().victories());
        assertEquals(1, state.scenesView().receipts().size());
        var scene = state.scenesView().receipts().values().iterator().next();
        assertEquals("distortion_victory_first_v2", scene.script().id()); assertEquals(1, scene.awakening());
        assertFalse(state.active()); assertTrue(state.rewardsPaid()); assertTrue(journal.promise(event).paid());
        var amounts = Map.of(UNQUALIFIED, 200);
        assertThrows(IllegalStateException.class, () -> points.settle(event, amounts));
    }
    @Test void pointFileRollbackCannotTurnAnUnfinishedVictoryIntoASecondPayment() throws Exception {
        setupVictory(); var event = state.bossId(); var pointsFile = directory.resolve("points/records.dat");
        byte[] before = java.nio.file.Files.readAllBytes(pointsFile);
        points.settle(event, state.rewardPlan());
        java.nio.file.Files.write(pointsFile, before);
        assertThrows(java.io.IOException.class, () -> points.reload(), "external point head must detect a rolled-back balance file");
        assertFalse(journal.promise(event).paid());
        assertThrows(IllegalStateException.class, () -> state.qualifiedPlayers(event));
        assertEquals(1, state.collection().progress(PLAYER, state.campaignEvent().characterId()).steps());
    }
    @Test void journalFromAnotherRecoverySetCannotAcceptExistingCoinReceipts() throws Exception {
        setupVictory(); points.settle(state.bossId(), state.rewardPlan());
        var foreign = WorldBossJournal.open(directory.resolve("foreign.journal"), directory.resolve("foreign.head"), null);
        assertThrows(java.io.IOException.class, () -> foreign.reconcile(journal.installation(), points.proofs()));
        assertEquals(200, points.balance(PLAYER)); assertFalse(journal.promise(state.bossId()).paid());
    }
}
