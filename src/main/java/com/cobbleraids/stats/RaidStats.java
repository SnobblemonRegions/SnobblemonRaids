package com.cobbleraids.stats;

import com.cobbleraids.RaidLog;
import com.cobbleraids.config.RaidDefinition;
import com.cobbleraids.config.RaidDefinitionRegistry;
import com.cobbleraids.raid.RaidSession;
import com.cobbleraids.shop.ShopResetPeriod;
import java.time.Instant;
import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * The raid lifecycle's way into the statistics: one method per thing that happens in a raid.
 *
 * <p>Each call is a handful of counter updates on the in-memory book plus marking the store dirty --
 * no I/O, nothing proportional to the number of players, nothing run on a timer. The write to disk is
 * the world autosave's, as it is for every other raid store.
 *
 * <p>Callers wrap these in a fault barrier: a statistic failing to record must never be what stops a
 * raid finishing or a reward being paid.
 */
public final class RaidStats {

    private RaidStats() {}

    /** Seconds until the weekly boards turn over: the next Monday 00:00 UTC. */
    public static long secondsUntilWeekReset() {
        Instant now = Instant.now();
        long window = ShopResetPeriod.WEEKLY.windowOf(now);
        long day = now.getEpochSecond() / 86_400L;
        while (ShopResetPeriod.weekOfDay(day) == window) day++;
        return day * 86_400L - now.getEpochSecond();
    }

    /** The current week, by the same Monday-UTC windows the shop's weekly limits use. */
    public static long window() {
        return ShopResetPeriod.WEEKLY.windowOf(Instant.now());
    }

    /**
     * Whether this raid is a raid for statistics. An ordinary one always is; an owned encounter
     * (another mod's boss fight) counts only if its owner left raid history switched on, the same
     * flag that governs the win record and the trophy room.
     */
    public static boolean counts(RaidSession raid) {
        return !raid.isOwned() || raid.getOwnership().policy().raidHistory();
    }

    // ---------------------------------------------------------------- raid events

    public static void onRaidStarted(MinecraftServer server, Collection<UUID> players) {
        RaidStatsStore.book().start(players, names(server), window());
        RaidStatsStore.touch(server);
    }

    public static void onVictory(MinecraftServer server, RaidSession raid) {
        logRaidEnd(raid, "victory");
        if (!counts(raid)) return;
        RaidDefinition definition = RaidDefinitionRegistry.get(raid.getDefinitionId());
        if (definition == null) return;
        Set<UUID> victors = new HashSet<>(raid.getActiveParticipants());
        int seconds = raid.getElapsedCombatTicks() / 20;
        RaidStatsStore.book().victory(definition.rarityTier(), victors, damageOf(raid), seconds,
                !raid.getRenownTitle().isEmpty(), names(server), window());
        RaidStatsStore.touch(server);
        RaidStatsLog.raidEnded(definition.id(), definition.rarityTier(), true, victors, damageOf(raid), seconds,
                !raid.getRenownTitle().isEmpty(), "party");
    }

    public static void onLoss(MinecraftServer server, RaidSession raid) {
        logRaidEnd(raid, "loss");
        if (!counts(raid)) return;
        Set<UUID> remaining = new HashSet<>(raid.getActiveParticipants());
        RaidStatsStore.book().loss(remaining, damageOf(raid), names(server), window());
        RaidStatsStore.touch(server);
        RaidDefinition definition = RaidDefinitionRegistry.get(raid.getDefinitionId());
        RaidStatsLog.raidEnded(raid.getDefinitionId(), definition == null ? null : definition.rarityTier(), false, remaining,
                damageOf(raid), raid.getElapsedCombatTicks() / 20, !raid.getRenownTitle().isEmpty(), "party");
    }

    /**
     * Balance phase 3: a duel raid's end, from explicit figures (its copies are owned encounters and never counted). Logged in the
     * phase-0 format, marked {@code duel}, so the run-time report reads it like any raid.
     */
    public static void onDuelRaidEnd(MinecraftServer server, ResourceLocation definitionId, boolean won, Set<UUID> players,
                                     Map<UUID, Float> damage, int seconds, boolean renown) {
        try {
            RaidDefinition definition = RaidDefinitionRegistry.get(definitionId);
            String tier = definition == null ? "unknown" : definition.rarityTier().name().toLowerCase(java.util.Locale.ROOT);
            int dealers = (int) damage.values().stream().filter(d -> d != null && d > 0f).count();
            RaidLog.info("Raid {} ({}, duel) ended {} after {} s with {} player(s), {} dealing damage",
                    definitionId, tier, won ? "victory" : "loss", seconds, players.size(), dealers);
            if (won && definition != null) {
                RaidStatsStore.book().victory(definition.rarityTier(), new HashSet<>(players), damage, seconds, renown, names(server), window());
            } else {
                RaidStatsStore.book().loss(new HashSet<>(players), damage, names(server), window());
            }
            RaidStatsStore.touch(server);
            RaidStatsLog.raidEnded(definitionId, definition == null ? null : definition.rarityTier(), won, players, damage, seconds, renown, "duel");
        } catch (RuntimeException ex) {
            RaidLog.error("Recording a duel raid's stats failed", ex);
        }
    }

    /** A player withdrew, disconnected for good, or fled. */
    public static void onLeft(MinecraftServer server, RaidSession raid, UUID player) {
        if (!counts(raid)) return;
        RaidStatsStore.book().fled(player, names(server), window());
        RaidStatsStore.touch(server);
        RaidStatsLog.left(player, raid.getDefinitionId(), "left");
    }

    public static void onCatch(MinecraftServer server, UUID player) {
        RaidStatsStore.book().caught(player, names(server), window());
        RaidStatsStore.touch(server);
    }

    public static void onPointsEarned(MinecraftServer server, UUID player, int points) {
        RaidStatsStore.book().points(player, points, names(server), window());
        RaidStatsStore.touch(server);
        RaidStatsLog.pointsEarned(player, points);
    }

    // ---------------------------------------------------------------- helpers

    /**
     * One log line per finished raid for the balance pass (phase 0): tier, outcome, fight length and how many players
     * dealt damage. Tower boss floors run as owned raids, so they are logged too, marked {@code owned}. Never throws.
     */
    private static void logRaidEnd(RaidSession raid, String outcome) {
        try {
            RaidDefinition definition = RaidDefinitionRegistry.get(raid.getDefinitionId());
            String tier = definition == null ? "unknown" : definition.rarityTier().name().toLowerCase(java.util.Locale.ROOT);
            int seconds = raid.getElapsedCombatTicks() / 20;
            int dealers = (int) damageOf(raid).values().stream().filter(d -> d != null && d > 0f).count();
            RaidLog.info("Raid {} ({}{}) ended {} after {} s with {} player(s), {} dealing damage",
                    raid.getDefinitionId(), tier, raid.isOwned() ? ", owned" : "", outcome, seconds,
                    raid.getActiveParticipants().size(), dealers);
        } catch (RuntimeException ex) {
            // Telemetry only.
        }
    }

    private static Map<UUID, Float> damageOf(RaidSession raid) {
        return raid.getContributionSnapshot();
    }

    /** The name to store for a player: who they are right now, or what the profile cache remembers. */
    public static Function<UUID, String> names(MinecraftServer server) {
        return id -> {
            ServerPlayer online = server.getPlayerList().getPlayer(id);
            if (online != null) return online.getGameProfile().getName();
            return nameOf(server, id);
        };
    }

    /** A name for any player the server has seen, or empty. */
    public static String nameOf(MinecraftServer server, UUID id) {
        if (server.getProfileCache() == null) return "";
        return server.getProfileCache().get(id).map(profile -> profile.getName()).orElse("");
    }
}
