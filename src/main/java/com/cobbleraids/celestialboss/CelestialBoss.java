package com.cobbleraids.celestialboss;

import com.cobbleraids.RaidLog;
import com.cobbleraids.config.RaidDefinition;
import com.cobbleraids.config.RaidDefinitionRegistry;
import com.cobbleraids.fault.RaidFaultBarrier;
import com.cobbleraids.raid.AscensionLibArming;
import com.cobbleraids.worldboss.WorldBossConfig;
import com.cobbleraids.worldboss.WorldBossConfigManager;
import com.cobbleraids.worldboss.WorldBossKind;
import com.cobbleraids.worldboss.WorldBossRules;
import com.cobbleraids.worldboss.WorldBossScaling;
import com.cobbleraids.worldboss.WorldBossService;
import com.cobbleraids.worldboss.WorldBossState;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * The Celestial Boss: a meteor falls, its boss stands in the crater, and everyone brings it down for Star Cores. It is a kind of World Boss
 * ({@link WorldBossKind#METEOR}), so the shared pool, the duels, the zone and the save belong to {@code worldboss}; this package holds only what
 * is the celestial boss's own, and calls {@link WorldBossService} for the rest. The service calls back here at its hook points.
 */
public final class CelestialBoss {
    private CelestialBoss() {}

    /** Server ticks until the meteor in the air lands, 0 when there is none. */
    private static int fallTicks;
    private static long ticks;
    private static String lastProblem;

    public static void reset() {
        fallTicks = 0;
        ticks = 0L;
        lastProblem = null;
        MeteorEffects.reset();
    }

    /**
     * Meteors: draws the wait the first time the system is idle, then, once it is over, drops a meteor of a size drawn by weight. It holds off for
     * the daily boss (its quiet time and late start), for a running boss, and for an empty server, and counts the next wait from the end of the fight.
     */
    public static void tickSchedule(MinecraftServer current, WorldBossConfig config, WorldBossState s, long now) {
        if (!config.meteorsOn()) return;
        WorldBossConfig.Meteor meteor = config.meteor();
        if (MeteorSchedule.needsDraw(s.meteorNextAtMillis())) {
            if (!s.active()) s.setMeteorNextAt(MeteorSchedule.nextArrival(now, meteor, ThreadLocalRandom.current()));
            return;
        }
        boolean clash = MeteorSchedule.clashesWithDaily(Instant.ofEpochMilli(now), meteor, config.daily(), config.dailyRenown(), s.dailyLastDay());
        if (!MeteorSchedule.due(now, s.meteorNextAtMillis(), s.active(), clash)) return;
        if (!WorldBossService.hasPlayerToPlaceAround(current, config)) return;   // waits quietly for the first player
        WorldBossConfig.Meteor.Size size = MeteorSchedule.pickSize(meteor, ThreadLocalRandom.current());
        String problem = WorldBossService.start(current, null, WorldBossKind.METEOR, null, size.id());
        if (problem == null) {
            lastProblem = null;
            s.setMeteorNextAt(0L);   // drawn again, from the end of this fight
        } else if (!problem.equals(lastProblem)) {
            lastProblem = problem;
            RaidLog.warn("A {} meteor could not fall yet (retrying every second): {}", size.id(), problem);
        }
    }

    /**
     * Drops a meteor now, for an operator's test. It does not use up the schedule: the next one still falls when its wait is over.
     *
     * @param size {@code small}, {@code medium} or {@code large}; null draws one by weight
     * @return null on success, otherwise why it did not start
     */
    public static String drop(MinecraftServer current, ServerPlayer near, String size) {
        WorldBossConfig config = WorldBossConfigManager.get();
        String id = size != null ? size : MeteorSchedule.pickSize(config.meteor(), ThreadLocalRandom.current()).id();
        return WorldBossService.start(current, near, WorldBossKind.METEOR, null, id);
    }

    public static String unknownSize(WorldBossConfig config, String size) {
        return "no meteor size " + size + " is configured (meteor.sizes has "
                + config.meteor().sizes().stream().map(WorldBossConfig.Meteor.Size::id).toList() + ")";
    }

    /** The raid definitions a meteor of this size may field: every loaded one of its tiers that spawns in the wild. */
    public static List<String> definitions(WorldBossConfig.Meteor.Size size) {
        List<String> ids = new ArrayList<>();
        for (RaidDefinition definition : RaidDefinitionRegistry.all()) {
            if (definition.spawn().enabled() && size.tiers().contains(definition.rarityTier().serializedName())) ids.add(definition.id().toString());
        }
        ids.sort(null);
        return ids;
    }

    /** The meteor is in the air: its boss stands up when it lands, not before. */
    public static void falling() {
        fallTicks = MeteorSky.FALL_TICKS;
    }

    /** Every server tick: the landing, and the sky over a standing or just-beaten boss. */
    public static void tick(MinecraftServer current, WorldBossState state) {
        ticks++;
        if (fallTicks > 0 && --fallTicks == 0) land(current, state);
        if (ticks % MeteorSky.EVERY != 0) return;
        boolean up = standing(state);
        WorldBossConfig config = WorldBossConfigManager.get();
        RaidFaultBarrier.guard("worldboss:meteor-sky", () -> {
            if (up) MeteorEffects.tick(current, state, config, WorldBossService.showpiece(current, state));
            else MeteorEffects.idle(current);
        });
    }

    private static boolean standing(WorldBossState s) {
        return s.active() && s.kind() == WorldBossKind.METEOR && s.pool() != null && !s.pool().isDefeated();
    }

    /** The meteor has struck: stand its boss in the crater, if the fight it belongs to is still on. */
    private static void land(MinecraftServer current, WorldBossState s) {
        if (!standing(s)) return;
        try {
            WorldBossService.spawnShowpiece(current, true);
        } catch (RuntimeException ex) {
            RaidLog.error("World Boss {} landed but its showpiece could not be spawned", s.bossId(), ex);
        }
    }

    /** The World Pool for {@code present} players, by the meteor's size. */
    public static float pool(WorldBossConfig.Meteor meteor, String sizeId, int present) {
        WorldBossConfig.Meteor.Size size = meteor.size(sizeId);
        return WorldBossScaling.dailyPool(meteor.duelHealth(), size == null ? 3f : size.winsPerPlayer(), present, meteor.minPlayers());
    }

    public static int duelLevel(WorldBossConfig.Meteor meteor, int ownLevel) {
        return WorldBossScaling.dailyDuelLevel(meteor.duelLevel(), ownLevel);
    }

    public static String name(String species) {
        return "Celestial " + species;
    }

    public static MutableComponent prefix() {
        return Component.literal("[Meteor] ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
    }

    /** The Star Cores (the celestial boss's part), then the raid reward for everyone who dealt damage (the World Boss's), and the burst. */
    public static void pay(MinecraftServer current, WorldBossState s, Map<UUID, Float> damage) {
        Map<UUID, Float> fighters = new LinkedHashMap<>();
        damage.forEach((id, amount) -> {
            if (amount != null && amount > 0f) fighters.put(id, amount);
        });
        // Before the fight is marked paid: AscensionLib pays once for each boss and player however often it is asked, so a crash in between only asks again.
        String size = s.meteorSize();
        Map<UUID, String> settled = new LinkedHashMap<>();
        RaidFaultBarrier.guard("worldboss:meteor-cores", () -> settled.putAll(
                AscensionLibArming.settleMeteor("meteor:" + s.bossId(), size, fighters)));
        RaidDefinition definition = WorldBossService.grantSharedReward(current, s, fighters);
        if (definition == null) {
            RaidLog.warn("Meteor boss {} defeated, but nothing was paid: {}", s.bossId(),
                    fighters.isEmpty() ? "nobody dealt damage" : "definition " + s.definitionId() + " is not loaded");
            return;
        }
        RaidFaultBarrier.guard("worldboss:meteor-nova", () -> MeteorEffects.nova(current, s));
        for (UUID playerId : fighters.keySet()) {
            ServerPlayer online = current.getPlayerList().getPlayer(playerId);
            if (online == null) continue;
            String status = settled.get(playerId);
            String cores = "GRANTED".equals(status) || "ALREADY_GRANTED".equals(status) ? " Your Star Cores have been delivered." : "";
            WorldBossService.say(online, "Your reward for the " + size + " meteor is ready." + cores, ChatFormatting.GREEN);
        }
        RaidLog.info("Meteor boss {} ({}) defeated: {} player(s) given a {} reward; AscensionLib answered {}", s.bossId(), size, fighters.size(),
                definition.id(), settled.isEmpty() ? "nothing (not installed or not paid)" : settled.values());
    }

    /** The meteor's fall, told to everyone online: its size, where it landed, how many may fight and what it drops. */
    public static void announce(MinecraftServer current, RaidDefinition definition, ServerLevel level, BlockPos spot, boolean arena,
                                       WorldBossState s) {
        WorldBossConfig config = WorldBossConfigManager.get();
        var message = prefix().append(Component.literal("A " + s.meteorSize() + " meteor has fallen! A celestial "
                + WorldBossService.speciesName(definition.species()) + " stands in the crater").withStyle(ChatFormatting.YELLOW));
        if (arena) {
            message.append(Component.literal(" in the arena.").withStyle(ChatFormatting.YELLOW));
        } else {
            message.append(Component.literal(", near X " + WorldBossRules.coordinateHint(spot.getX()) + ", Z " + WorldBossRules.coordinateHint(spot.getZ())
                    + " (" + level.dimension().location().getPath() + ").").withStyle(ChatFormatting.YELLOW));
        }
        message.append(Component.literal(" Right-click it to duel, together we bring it down. It drops Star Cores.").withStyle(ChatFormatting.YELLOW));
        int countdown = config.joinCountdownSeconds();
        if (countdown > 0) {
            message.append(Component.literal(" The fight opens in " + countdown + " s: join now and everyone goes in together.")
                    .withStyle(ChatFormatting.GREEN));
        }
        int cap = config.meteor().maxPlayers();
        if (cap > 0) message.append(Component.literal(" Up to " + cap + " players.").withStyle(ChatFormatting.YELLOW));
        if (arena) {
            message.append(Component.literal("\n» ").withStyle(ChatFormatting.DARK_AQUA))
                    .append(Component.literal("[Teleport to the meteor]")
                            .withStyle(Style.EMPTY.withColor(ChatFormatting.AQUA).withBold(true)
                                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/cobbleraids worldboss warp"))
                                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                                            Component.literal("Teleports you to the arena. /cobbleraids worldboss return takes you back.")))));
        }
        WorldBossService.broadcast(current, message);
    }
}
