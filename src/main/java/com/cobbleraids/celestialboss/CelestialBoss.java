package com.cobbleraids.celestialboss;

import com.cobbleraids.RaidLog;
import com.cobbleraids.config.EntryCaps;
import com.cobbleraids.config.EntryCapsManager;
import com.cobbleraids.config.RaidDefinition;
import com.cobbleraids.config.RaidDefinitionRegistry;
import com.cobbleraids.fault.RaidFaultBarrier;
import com.cobbleraids.raid.AscensionLibArming;
import com.cobbleraids.raid.SeasonDates;
import com.cobbleraids.raid.SeasonLink;
import com.cobbleraids.spawn.RaidSpawnAnnouncementService;
import com.cobbleraids.worldboss.MeteorFighters;
import com.cobbleraids.worldboss.MeteorPay;
import com.cobbleraids.worldboss.StarRide;
import com.cobbleraids.worldboss.WorldBossConfig;
import com.cobbleraids.worldboss.WorldBossConfigManager;
import com.cobbleraids.worldboss.WorldBossKind;
import com.cobbleraids.worldboss.WorldBossRules;
import com.cobbleraids.worldboss.WorldBossScaling;
import com.cobbleraids.worldboss.WorldBossService;
import com.cobbleraids.worldboss.WorldBossState;
import com.google.gson.JsonObject;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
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
    /** Whether the crater was full when the guide was last told, null before the first time. */
    private static Boolean toldFull;
    private static MeteorPayout payout = new MeteorPayout();
    private static UUID toldWaiting;

    public static void reset() {
        fallTicks = 0;
        ticks = 0L;
        lastProblem = null;
        toldFull = null;
        payout = new MeteorPayout();
        toldWaiting = null;
        MeteorEffects.reset();
    }

    /**
     * Meteors: draws the wait the first time the system is idle, then, once it is over, drops a meteor of a size drawn by weight. It holds off for
     * the daily boss (its quiet time and late start), for a running boss, and for an empty server, and counts the next wait from the end of the fight.
     * The season has its own waits and odds, a last meteor on a set date, and none after it.
     */
    public static void tickSchedule(MinecraftServer current, WorldBossConfig config, WorldBossState s, long now) {
        if (!config.meteorsOn() || com.cobbleraids.finale.FinaleFights.showRunning()) return;
        SeasonDates season = SeasonLink.dates();
        if (season.over()) return;
        WorldBossConfig.Meteor meteor = config.meteorFor(season.running());
        long last = !season.running() ? 0L : season.lastMeteorAtMillis() > 0L ? season.lastMeteorAtMillis()
                : MeteorSchedule.lastArrival(season.startsAtMillis(), config.daily().zoneId());
        MeteorSchedule.Calendar calendar = !season.running() ? MeteorSchedule.Calendar.OPEN
                : MeteorSchedule.calendar(now, last, s.lastMeteorFallen(), SeasonLink.meteorsStopped(), meteor);
        if (calendar == MeteorSchedule.Calendar.CLOSED) return;
        boolean isLast = calendar == MeteorSchedule.Calendar.LAST;
        if (!isLast && MeteorSchedule.needsDraw(s.meteorNextAtMillis())) {
            if (!s.active()) s.setMeteorNextAt(MeteorSchedule.nextArrival(now, meteor, ThreadLocalRandom.current()));
            return;
        }
        boolean clash = MeteorSchedule.clashesWithDaily(Instant.ofEpochMilli(now), meteor, config.daily(), config.dailyRenown(), s.dailyLastDay());
        if (!MeteorSchedule.due(now, isLast ? last : s.meteorNextAtMillis(), s.active(), clash)) return;
        if (!WorldBossService.hasPlayerToPlaceAround(current, config)) return;   // waits quietly for the first player
        String size = isLast ? MeteorSchedule.lastSize(meteor) : MeteorSchedule.pickSize(meteor, ThreadLocalRandom.current()).id();
        WorldBossConfig.Meteor.Size spec = meteor.size(size);
        // Not one that could still lie there when the doors of the finale open. Asked again every second, so a smaller one may still fall.
        if (spec != null && season.runsIntoShow(now, now + spec.lifetimeMinutes() * 60_000L)) return;
        String problem = WorldBossService.start(current, null, WorldBossKind.METEOR, null, size);
        if (problem == null) {
            lastProblem = null;
            if (isLast) s.markLastMeteor(last);
            s.setMeteorNextAt(0L);   // drawn again, from the end of this fight
        } else if (!problem.equals(lastProblem)) {
            lastProblem = problem;
            RaidLog.warn("A {} meteor could not fall yet (retrying every second): {}", size, problem);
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
        String id = size != null ? size : MeteorSchedule.pickSize(config.meteorFor(SeasonLink.on()), ThreadLocalRandom.current()).id();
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
        if (!s.seasonRules()) return;
        toldFull = false;
        RaidFaultBarrier.guard("worldboss:meteor-landed", () -> {
            for (ServerPlayer player : current.getPlayerList().getPlayers()) {
                tellLanded(player, s);
                if (!RaidSpawnAnnouncementService.isMuted(player)) StarRide.offer(player).ifPresent(player::sendSystemMessage);
            }
        });
    }

    // ---- what the player's guide is told (nothing without the season) ----

    private static final UUID NOBODY = new UUID(0L, 0L);

    /** Whether no meteor is in the air: the one that is up has struck. */
    public static boolean landed() { return fallTicks == 0; }

    private static void tellLanded(ServerPlayer player, WorldBossState s) {
        JsonObject fields = new JsonObject();
        fields.addProperty("size", s.meteorSize());
        fields.addProperty("open", WorldBossService.openFor(player, s));
        fields.addProperty("full", !WorldBossService.hasPlace(player.getUUID(), s));
        String step = EntryCaps.stepFor(EntryCapsManager.get().requiredForMeteor(s.meteorSize()));
        if (step != null) fields.addProperty("need", step);
        fields.addProperty("world", s.dimension());
        fields.addProperty("x", Math.round(s.x()));
        fields.addProperty("y", Math.round(s.y()));
        fields.addProperty("z", Math.round(s.z()));
        fields.addProperty("endsAt", s.endsAtMillis());
        SeasonLink.post(player, "meteor.landed", fields);
    }

    /** A player who logs in while a meteor stands hears of it too. */
    public static void onLogin(ServerPlayer player) {
        WorldBossState s = WorldBossState.get(player.server);
        if (standing(s) && s.seasonRules() && landed()) tellLanded(player, s);
    }

    /** Once a second while a boss is up: tells the guide when the crater fills up or has room again. */
    public static void tickSeason(MinecraftServer current, WorldBossState s) {
        if (!standing(s) || !s.seasonRules() || !landed()) return;
        boolean full = !WorldBossService.hasPlace(NOBODY, s);
        boolean changed = toldFull == null ? full : toldFull != full;
        toldFull = full;
        if (!changed) return;
        JsonObject fields = new JsonObject();
        fields.addProperty("full", full);
        for (ServerPlayer player : current.getPlayerList().getPlayers()) SeasonLink.post(player, "meteor.full", fields);
    }

    public static void gone(MinecraftServer current) {
        toldFull = null;
        for (ServerPlayer player : current.getPlayerList().getPlayers()) SeasonLink.post(player, "meteor.gone");
    }

    public static void joined(ServerPlayer player, int cap) {
        JsonObject fields = new JsonObject();
        fields.addProperty("cap", Math.min(MeteorFighters.TOP_CAP, cap));
        SeasonLink.post(player, "meteor.join", fields);
    }

    /** @param why {@code fainted}, {@code over_cap} or {@code full} */
    public static void refused(ServerPlayer player, String why, int cap) {
        JsonObject fields = new JsonObject();
        fields.addProperty("why", why);
        fields.addProperty("cap", Math.min(MeteorFighters.TOP_CAP, cap));
        SeasonLink.post(player, "meteor.refused", fields);
    }

    /** The World Pool for {@code present} players, by the meteor's size. */
    public static float pool(WorldBossConfig.Meteor meteor, String sizeId, int present) {
        WorldBossConfig.Meteor.Size size = meteor.size(sizeId);
        return WorldBossScaling.dailyPool(meteor.duelHealth(), size == null ? 3f : size.winsPerPlayer(), present,
                size == null || size.minPlayers() == 0 ? meteor.minPlayers() : size.minPlayers());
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
    public static boolean pay(MinecraftServer current, WorldBossState s, Map<UUID, Float> damage) {
        Map<UUID, Float> fighters = new LinkedHashMap<>();
        damage.forEach((id, amount) -> {
            if (amount != null && amount > 0f) fighters.put(id, amount);
        });
        if (s.seasonRules()) {
            Map<UUID, Integer> caps = s.fighters().caps(fighters.keySet());
            Set<UUID> fought = new LinkedHashSet<>();
            for (UUID id : fighters.keySet()) if (s.fighters().fought(id)) fought.add(id);
            return attempt(current, s, fighters, () -> AscensionLibArming.settleMeteor("meteor:" + s.bossId(), s.meteorSize(), fighters, caps, fought),
                    settled -> {
                        Set<UUID> early = new LinkedHashSet<>();
                        shares(fighters, settled, caps, fought).forEach((id, pay) -> {
                            if (pay == MeteorPay.EARLY) early.add(id);
                        });
                        return WorldBossService.countWin(s, fighters, early);
                    },
                    settled -> payBySeason(current, s, fighters, caps, fought, settled));
        }
        return attempt(current, s, fighters, () -> AscensionLibArming.settleMeteor("meteor:" + s.bossId(), s.meteorSize(), fighters),
                settled -> WorldBossService.countWin(s, fighters, Set.of()), settled -> payAlike(current, s, fighters, settled));
    }

    /** True while a fallen meteor waits for AscensionLib before it is paid. */
    public static boolean payoutWaits() { return payout.waiting(); }

    /** True when that has taken so long that the payout is set aside for later ({@link WorldBossState#owe}). */
    public static boolean payoutSetAside() { return payout.setAside(System.currentTimeMillis()); }

    /** Runs the payout's next step by {@link MeteorPayout}, and says once when it has to wait. */
    private static boolean attempt(MinecraftServer current, WorldBossState s, Map<UUID, Float> fighters, Supplier<Map<UUID, String>> settle,
                                   Predicate<Map<UUID, String>> count, Consumer<Map<UUID, String>> pay) {
        boolean paid = payout.attempt(s.bossId(), System.currentTimeMillis(), new MeteorPayout.Library() {
            @Override public boolean ready() { return AscensionLibArming.storeReady(); }

            @Override public Map<UUID, String> settle() { return settle.get(); }

            @Override public boolean count(Map<UUID, String> settled) {
                SeasonLink.lookAgain();   // the season opens together with the store, maybe only just now
                return count.test(settled);
            }
        }, settled -> {
            if (payout.gaveUp()) {
                RaidLog.error("Meteor boss {}: AscensionLib did not take the payout after several tries, so the loot is paid without it. It answered {}",
                        s.bossId(), settled);
            }
            pay.accept(settled);
        });
        if (paid || s.bossId().equals(toldWaiting)) return paid;
        toldWaiting = s.bossId();
        RaidLog.warn("Meteor boss {} fell, but AscensionLib cannot pay its Star Cores yet. It is paid as soon as it can. Other World Bosses start again in {} minutes at the latest.",
                s.bossId(), MeteorPayout.SET_ASIDE_MILLIS / 60_000L);
        for (UUID id : fighters.keySet()) {
            ServerPlayer online = current.getPlayerList().getPlayer(id);
            if (online != null) WorldBossService.say(online, "The meteor boss has fallen. Your reward comes a little later.", ChatFormatting.YELLOW);
        }
        return false;
    }

    /** By the ordinary rules: everyone who dealt damage is paid alike. */
    private static void payAlike(MinecraftServer current, WorldBossState s, Map<UUID, Float> fighters, Map<UUID, String> settled) {
        String size = s.meteorSize();
        RaidDefinition definition = WorldBossService.grantSharedReward(current, s, fighters, Set.of());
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

    /** What each fighter gets by the season's rules. */
    private static Map<UUID, MeteorPay> shares(Map<UUID, Float> fighters, Map<UUID, String> settled, Map<UUID, Integer> caps, Set<UUID> fought) {
        double total = fighters.values().stream().mapToDouble(Float::doubleValue).sum();
        Map<UUID, MeteorPay> out = new LinkedHashMap<>();
        fighters.forEach((id, dealt) -> out.put(id,
                MeteorPay.of(settled.get(id), caps.get(id), total <= 0 ? 0 : dealt / total, fighters.size(), fought.contains(id))));
        return out;
    }

    /**
     * As {@link #pay} by the season's rules: each fighter is paid by the level cap they joined with ({@link MeteorPay}). The caps and what they
     * fought are read from the saved state, so somebody who is offline now, or a payout finished after a restart, comes out the same.
     */
    private static void payBySeason(MinecraftServer current, WorldBossState s, Map<UUID, Float> fighters, Map<UUID, Integer> caps, Set<UUID> fought,
                                    Map<UUID, String> settled) {
        String size = s.meteorSize();
        Map<UUID, Float> paid = new LinkedHashMap<>();
        Set<UUID> starters = new LinkedHashSet<>();
        shares(fighters, settled, caps, fought).forEach((id, pay) -> {
            if (pay == MeteorPay.NONE) return;
            paid.put(id, fighters.get(id));
            if (pay == MeteorPay.EARLY) starters.add(id);
        });
        RaidDefinition definition = WorldBossService.grantSharedReward(current, s, paid, starters);
        if (definition == null) {
            RaidLog.warn("Meteor boss {} defeated, but no loot was paid: {}", s.bossId(),
                    paid.isEmpty() ? "nobody did enough" : "definition " + s.definitionId() + " is not loaded");
        }
        RaidFaultBarrier.guard("worldboss:meteor-nova", () -> MeteorEffects.nova(current, s));
        for (UUID id : fighters.keySet()) {
            ServerPlayer online = current.getPlayerList().getPlayer(id);
            if (online == null) continue;
            String answer = settled.get(id);
            if (!paid.containsKey(id)) {
                WorldBossService.say(online, "The meteor boss has fallen. Fight for a minute or land 5 hits next time to earn a reward.", ChatFormatting.YELLOW);
            } else if (definition != null) {
                // An early Star Core is announced by AscensionLib, which knows how many it has been.
                String cores = answer == null ? "" : switch (answer) {
                    case "EARLY_FULL" -> " You have all your early Star Cores. Beat the Elite Four to earn more.";
                    case "GRANTED", "ALREADY_GRANTED" -> " Your Star Cores have been delivered.";
                    default -> "";
                };
                WorldBossService.say(online, "Your reward for the " + size + " meteor is ready." + cores, ChatFormatting.GREEN);
            }
            String told = MeteorPay.told(answer);
            if (told == null) continue;
            JsonObject fields = new JsonObject();
            fields.addProperty("result", told);
            SeasonLink.post(online, "meteor.paid", fields);
        }
        RaidLog.info("Meteor boss {} ({}) defeated by the season's rules: {} of {} player(s) paid, {} of them as after a starter raid; caps {}, AscensionLib answered {}",
                s.bossId(), size, paid.size(), fighters.size(), starters.size(), caps.values(),
                settled.isEmpty() ? "nothing (not installed or not paid)" : settled.values());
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
        int cap = config.meteorFor(s.seasonRules()).maxPlayers();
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
