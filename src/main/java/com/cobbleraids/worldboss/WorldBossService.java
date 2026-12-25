package com.cobbleraids.worldboss;

import com.cobbleraids.api.encounter.EncounterOutcome;
import com.cobbleraids.celestialboss.CelestialBoss;
import com.cobbleraids.celestialboss.MeteorEffects;
import com.cobbleraids.RaidLog;
import com.cobbleraids.config.EntryCaps;
import com.cobbleraids.config.EntryCapsManager;
import com.cobbleraids.raid.LevelCapHook;
import com.cobbleraids.raid.SeasonLink;
import com.cobbleraids.worldboss.arena.ArenaMarkers;
import com.cobbleraids.worldboss.arena.ArenaSpot;
import com.cobbleraids.api.encounter.EncounterListener;
import com.cobbleraids.api.encounter.EncounterPolicy;
import com.cobbleraids.api.encounter.EncounterRequest;
import com.cobbleraids.api.encounter.EncounterResult;
import com.cobbleraids.api.encounter.EncounterRules;
import com.cobbleraids.api.encounter.StartResult;
import com.cobbleraids.api.points.CobbleRaidsPoints;
import com.cobbleraids.api.worldboss.WorldBossListener;
import com.cobbleraids.config.CobbleRaidsConfigManager;
import com.cobbleraids.config.RaidDefinition;
import com.cobbleraids.config.RaidDefinitionRegistry;
import com.cobbleraids.encounter.EncounterService;
import com.cobbleraids.fault.RaidFaultBarrier;
import com.cobbleraids.finale.FinaleFights;
import com.cobbleraids.catching.RaidCaptureSessionService;
import com.cobbleraids.config.CobbleRaidsConfig;
import com.cobbleraids.config.CobbleRaidsConfigManager;
import com.cobbleraids.lifecycle.RaidOutcome;
import com.cobbleraids.lifecycle.RaidRewardEligibility;
import com.cobbleraids.lifecycle.RaidRewardService;
import com.cobbleraids.renown.RaidRenown;
import com.cobbleraids.renown.RaidRenownMarker;
import com.cobbleraids.renown.RenownAffix;
import com.cobbleraids.renown.RenownAffixData;
import com.cobbleraids.renown.RenownBoon;
import com.cobbleraids.renown.RenownRequest;
import com.cobbleraids.spawn.RaidBossSpawner;
import com.cobbleraids.spawn.RaidSpawnAnnouncementService;
import com.cobbleraids.spawn.claim.LandClaimGuard;
import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * The World Boss event: one shared health pool that every player's solo duel chips away at.
 *
 * <p>This is the only place that knows how the pieces fit. A duel is an ordinary owned encounter
 * (see {@link EncounterService}); the pool, scaling and chain rules are in the pure classes next
 * to this one; the state lives in {@link WorldBossState}. The service gathers facts from the
 * server (where players stand, what their party looks like), hands them to those rules, and acts
 * on the answer.
 *
 * <p>All entry points run on the server thread, as do the encounter callbacks, so the per-player
 * maps are not locked; they are concurrent maps only so a command reading them mid-tick is safe.
 *
 * <p>The ordinary raid system is untouched: nothing here runs unless {@link WorldBossConfig#enabled}
 * is set, and the only edits outside this package are the {@code onDamage} callback on
 * {@link EncounterListener}, the call that reports it, and the registration of this service.
 */
public final class WorldBossService {

    public static final ResourceLocation OWNER = ResourceLocation.fromNamespaceAndPath("cobbleraids", "world_boss");

    /** Marks the standing boss, so a copy left in the world by an earlier session or event can be recognised and removed when it loads. */
    public static final String SHOWPIECE_TAG = "cobbleraids_world_boss_showpiece";

    private static final int BAR_UPDATE_TICKS = 10;
    private static final int SECOND = 20;
    private static final int FLUSH_TICKS = 100;
    /** How often the zone wall is redrawn; each pass sends a few particle packets only to players near the edge. */
    private static final int BORDER_TICKS = 8;
    private static final double BORDER_SPACING = 4.0;

    private static final CopyOnWriteArrayList<WorldBossListener> LISTENERS = new CopyOnWriteArrayList<>();

    /** A running duel: which encounter it is, and how much a point of its damage takes off the World Pool (1, but in a season's meteor). */
    private record Duel(UUID encounterId, float weight) {}

    private static final Map<UUID, Duel> DUELS = new ConcurrentHashMap<>();
    private static final Map<UUID, UUID> DUEL_PLAYER = new ConcurrentHashMap<>();
    /** Chained players waiting out a breather: the game tick their last duel ended. */
    private static final Map<UUID, Long> CHAIN = new ConcurrentHashMap<>();
    /** Wall-clock millis each player last started a duel; sizes the pool. */
    private static final Map<UUID, Long> LAST_DUEL_START = new ConcurrentHashMap<>();
    /** Players who joined during the join countdown; their duels all start when it ends. */
    private static final Map<UUID, Long> GATHERED = new ConcurrentHashMap<>();
    /** Players last seen inside the zone, so crossing the wall can be announced once. Only touched on the server thread. */
    private static final Map<UUID, Boolean> LAST_INSIDE = new HashMap<>();
    /** Daily warnings already broadcast ({@link WorldBossDaily.Warning#key}). In memory: a restart may repeat one warning, never more. */
    private static final Set<String> DAILY_WARNED = ConcurrentHashMap.newKeySet();
    /** When each daily boss player was last seen taking part (online and in the zone, in a duel, or between chained duels). */
    private static final Map<UUID, Long> DAILY_SEEN = new ConcurrentHashMap<>();
    /** A meteor's fighters: who its pool is sized for, and whose place is free again. The daily boss uses {@link #DAILY_SEEN}. */
    private static final FighterPlaces PLACES = new FighterPlaces();
    /** How many were present at the last resize, so a change is logged once. */
    private static int dailyPresentLogged = -1;
    /** The last reason the daily boss could not start, so a retry every second logs it once rather than every time. */
    private static volatile String lastDailyProblem;

    private static volatile MinecraftServer server;
    private static volatile WorldBossState state;
    private static volatile ServerBossEvent bar;
    private static volatile UUID showpieceId;
    private static volatile boolean barDirty;
    /** True while this class is creating its own showpiece, so the load hook does not mistake it for a leftover. */
    private static volatile boolean spawningShowpiece;
    private static volatile boolean stateDirty;
    private static long tickCounter;

    private WorldBossService() {}

    // ---- API for other mods ----

    public static void addListener(WorldBossListener listener) {
        if (listener != null) LISTENERS.addIfAbsent(listener);
    }

    public static void removeListener(WorldBossListener listener) {
        LISTENERS.remove(listener);
    }

    public static boolean isActive() {
        WorldBossState current = state;
        return current != null && current.active();
    }

    public static UUID activeBossId() {
        WorldBossState current = state;
        return current != null && current.active() ? current.bossId() : null;
    }

    /**
     * True when a point is inside the zone of a World Boss that is running and the config asks for no glow there. The raid glow service asks this
     * for every raid boss it tracks, so it must stay cheap: a few field reads and one distance test.
     */
    public static boolean suppressesGlowAt(ResourceLocation dimension, double x, double z) {
        WorldBossState current = state;
        if (current == null || !current.active() || current.pool() == null || current.pool().isDefeated()) return false;
        WorldBossConfig config = WorldBossConfigManager.get();
        if (!config.look().noGlowInZone() || !current.dimension().equals(dimension.toString())) return false;
        return WorldBossBorder.inside(current.x(), current.z(), WorldBossRules.zoneRadius(current, config), x, z);
    }

    public static boolean isShowpiece(Entity entity) {
        UUID id = showpieceId;
        return id != null && entity != null && id.equals(entity.getUUID());
    }

    // ---- lifecycle ----

    /** A boss fell before the restart and its payout is not finished. */
    private static boolean replayDefeat;
    /** A payout that was set aside may be tried. Off while one is being made, so one that breaks is not tried every second. */
    private static boolean tryOwed;

    /** After the stale-boss sweep in RaidSpawnScheduler: resumes an event that survived a restart. */
    public static void onServerStarted(MinecraftServer started) {
        server = started;
        state = WorldBossState.get(started);
        showpieceId = null;
        tryOwed = true;
        WorldBossState current = state;
        if (!current.active() || current.pool() == null) return;
        WorldBossPool pool = current.pool();
        if (pool.isDefeated()) {
            RaidLog.info("World Boss {} was defeated before the restart; finishing its rewards.", current.bossId());
            // From the first tick, not now: unclaimed rewards and players' records are restored after this, and paying before that
            // would write over everything they hold.
            replayDefeat = true;
            return;
        }
        RaidLog.info("Resuming World Boss {} ({}): pool {}/{}", current.bossId(), current.definitionId(),
                Math.round(pool.current()), Math.round(pool.max()));
        // No showpiece is tracked yet, so any boss at the spot is a stale copy of the one about to be recreated (a restart used to duplicate it).
        sweepLeftovers(started);
        spawnShowpiece(started);
        ensureBar(started);
    }

    public static void onServerStopping(MinecraftServer stopping) {
        flush(stopping);
        removeShowpiece(stopping);
        if (bar != null) bar.removeAllPlayers();
    }

    public static void onServerStopped() {
        DUELS.clear();
        DUEL_PLAYER.clear();
        DAILY_SEEN.clear();
        PLACES.clear();
        dailyPresentLogged = -1;
        CHAIN.clear();
        LAST_DUEL_START.clear();
        LAST_INSIDE.clear();
        DAILY_WARNED.clear();
        lastDailyProblem = null;
        WorldBossMusic.clear();
        WorldBossDome.reset();
        WorldBossSeal.reset();
        server = null;
        state = null;
        bar = null;
        showpieceId = null;
        barDirty = false;
        stateDirty = false;
        tickCounter = 0L;
        replayDefeat = false;
        tryOwed = false;
        StarRide.reset();
        CelestialBoss.reset();
    }

    /** Called every server tick; does its real work once a second. */
    public static void tick(MinecraftServer current) {
        if (state == null) return;
        tickCounter++;
        if (tickCounter % FLUSH_TICKS == 0 && stateDirty) flush(current);
        if (tickCounter % BAR_UPDATE_TICKS == 0 && barDirty) refreshBar(current);
        if (tickCounter % BORDER_TICKS == 0) {
            WorldBossState live = state;
            WorldBossConfig visual = WorldBossConfigManager.get();
            boolean running = live.active() && live.pool() != null && !live.pool().isDefeated();
            boolean meteor = live.kind() == WorldBossKind.METEOR;   // no dome: a meteor has a sky of its own (celestialboss)
            if (running && !meteor) WorldBossDome.tick(current, live, visual);
            else WorldBossDome.clear(current);
            if (running && (meteor || visual.borderParticles() || visual.dome().enabled())) drawBorder(current, live, visual);
            else LAST_INSIDE.clear();
        }
        CelestialBoss.tick(current, state);
        WorldBossState sealed = state;
        if (sealed.active() && sealed.kind().pooled() && sealed.pool() != null && !sealed.pool().isDefeated()) {
            WorldBossConfig visual = WorldBossConfigManager.get();
            if (visual.dome().enabled()) {
                RaidFaultBarrier.guard("worldboss:seal", () -> WorldBossSeal.tick(current, sealed, joinSecondsLeft(sealed, visual),
                        visual.joinCountdownSeconds()));
            } else {
                WorldBossSeal.clear(current);
            }
        } else {
            WorldBossSeal.clear(current);   // the boss left or fell: the seal goes with it
        }
        if (tickCounter % SECOND != 0) return;

        WorldBossConfig config = WorldBossConfigManager.get();
        long now = System.currentTimeMillis();
        WorldBossState s = state;
        tickDaily(current, config, s, now);
        CelestialBoss.tickSchedule(current, config, s, now);

        // The fall is noticed inside a battle's damage callback and the state is closed in the same call, so the other players' copies
        // are cleaned up here, a second later and outside any battle: nobody keeps fighting a clone of a boss that is already dead.
        if (!s.active() || (s.pool() != null && s.pool().isDefeated())) {
            if (!DUELS.isEmpty() || !CHAIN.isEmpty()) {
                abortDuels();
                CHAIN.clear();
            }
        }

        if (!s.active()) {
            WorldBossMusic.stopAll(current);
            if (tryOwed) RaidFaultBarrier.guard("worldboss:payout-owed", () -> payOwed(current, s));
            WorldBossRules.Window window = WorldBossRules.window(config, Instant.ofEpochMilli(now));
            if (!SeasonLink.isFinaleDay() && !FinaleFights.showRunning() && !runsIntoShow(config, WorldBossKind.EVENT, now)
                    && WorldBossRules.shouldAutoStart(config, window, false, s.lastEndedAtMillis(), now) && isNightForSpawn(current, config)
                    && hasPlayerToPlaceAround(current, config)) {
                String problem = start(current, null);
                if (problem != null) RaidLog.warn("World Boss could not start by itself: {}", problem);
            }
            return;
        }
        if (s.pool() != null && s.pool().isDefeated()) {
            WorldBossMusic.stopAll(current);
            if (replayDefeat || (s.kind() == WorldBossKind.METEOR && CelestialBoss.payoutWaits())) {
                replayDefeat = false;
                RaidFaultBarrier.guard("worldboss:payout", () -> finishDefeat(current));
            }
            return;
        }
        if (s.endsAtMillis() > 0L && now >= s.endsAtMillis()) {
            end(current, "The World Boss has left.");
            return;
        }
        WorldBossMusic.tick(current, s, config, DUELS.keySet(), CHAIN.keySet());
        openGathered(current, config);
        tickDuels(current, config);
        tickChains(current, config);
        if (s.kind().pooled()) tickDailyPresence(current, config, s, now);
        CelestialBoss.tickSeason(current, s);
        refreshBar(current);
    }

    /**
     * The daily renowned boss: warns ahead of the slot, then starts it once the slot arrives. A boss already running (an event boss) is let finish;
     * the daily one starts after it while the late start lasts. Night-only and the event window do not apply: the daily boss keeps its own clock.
     */
    private static void tickDaily(MinecraftServer current, WorldBossConfig config, WorldBossState s, long now) {
        if (!config.dailyRenown()) return;
        Instant instant = Instant.ofEpochMilli(now);
        if (SeasonLink.isFinaleDay()) {
            Optional<String> skipped = WorldBossDaily.dayToSkip(instant, config.daily(), s.dailyLastDay());
            if (skipped.isPresent()) {
                s.markDailyDay(skipped.get());
                flush(current);
                RaidLog.info("The daily World Boss of {} does not run: it is the season's finale.", skipped.get());
            }
            return;
        }
        if (FinaleFights.showRunning()) return;   // neither announced nor started; its late start may still bring it afterwards
        Optional<WorldBossDaily.Warning> warning = WorldBossDaily.warningDue(instant, config.daily(), s.dailyLastDay(), DAILY_WARNED);
        if (warning.isPresent() && !runsIntoShow(config, WorldBossKind.DAILY, now + warning.get().minutesLeft() * 60_000L)) {
            DAILY_WARNED.add(warning.get().key());
            int minutes = warning.get().minutesLeft();
            String cap = config.daily().maxPlayers() > 0 ? " Up to " + config.daily().maxPlayers() + " players can fight it together." : "";
            broadcast(current, dailyPrefix().append(Component.literal("A renowned boss appears in " + minutes + " minute"
                    + (minutes == 1 ? "" : "s") + "." + cap).withStyle(ChatFormatting.YELLOW)));
        }
        if (s.active()) return;
        Optional<String> day = WorldBossDaily.dueDay(instant, config.daily(), s.dailyLastDay());
        if (day.isEmpty() || runsIntoShow(config, WorldBossKind.DAILY, now)) return;
        String problem = start(current, null, WorldBossKind.DAILY, day.get(), null);
        if (problem == null) {
            lastDailyProblem = null;
        } else if (!problem.equals(lastDailyProblem)) {
            lastDailyProblem = problem;
            RaidLog.warn("The daily World Boss for {} could not start yet (retrying until the late start runs out): {}", day.get(), problem);
        }
    }


    /** Whether a boss that starts by itself at {@code start} could still stand when the doors of a finale show open. Staff may start one all the same. */
    private static boolean runsIntoShow(WorldBossConfig config, WorldBossKind kind, long start) {
        return SeasonLink.dates().runsIntoShow(start, WorldBossRules.endMillis(config, start, kind));
    }

    private static net.minecraft.network.chat.MutableComponent dailyPrefix() {
        return Component.literal("[Daily Boss] ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
    }

    /**
     * Whether the automatic start may happen now: always when night-only is off or the spawn dimension has no day and night, otherwise only
     * while that dimension's clock is in the configured night. The command start does not ask this.
     */
    private static boolean isNightForSpawn(MinecraftServer current, WorldBossConfig config) {
        if (!config.night().only()) return true;
        ResourceLocation dimensionId = ResourceLocation.tryParse(config.spawnDimension());
        ServerLevel level = dimensionId == null ? null : current.getLevel(ResourceKey.create(Registries.DIMENSION, dimensionId));
        if (level == null || level.dimensionType().hasFixedTime()) return true;   // start() reports a missing dimension itself
        return WorldBossRules.isNight(level.getDayTime(), config.night().fromTick(), config.night().toTick());
    }

    /**
     * Whether someone is in the spawn dimension to place the boss around. Without this the automatic start fails every second, all night, with a
     * warning each time; it now waits quietly for the first player instead.
     */
    public static boolean hasPlayerToPlaceAround(MinecraftServer current, WorldBossConfig config) {
        ResourceLocation dimensionId = ResourceLocation.tryParse(config.spawnDimension());
        ServerLevel level = dimensionId == null ? null : current.getLevel(ResourceKey.create(Registries.DIMENSION, dimensionId));
        return level == null || randomPlayerIn(level) != null;   // a missing dimension is start()'s to report
    }

    // ---- starting and ending ----

    /**
     * Starts a World Boss.
     *
     * @param near a player to place the boss around, or null to pick a random online player
     * @return null on success, otherwise why it did not start
     */
    public static String start(MinecraftServer current, ServerPlayer near) {
        return start(current, near, WorldBossKind.EVENT, null, null);
    }

    /**
     * Starts the daily renowned boss now, for an operator's test. It does not use up the day: the scheduled one still comes at its time.
     *
     * @return null on success, otherwise why it did not start
     */
    public static String startDaily(MinecraftServer current, ServerPlayer near) {
        return start(current, near, WorldBossKind.DAILY, null, null);
    }


    /**
     * @param dailyDay the day a scheduled daily boss is for, marked used just before it spawns; null for an event boss or an operator's start
     */
    /** Starts a boss of any kind. {@code meteorSize} is only read for a meteor. @return null on success, otherwise why it did not start */
    public static String start(MinecraftServer current, ServerPlayer near, WorldBossKind kind, String dailyDay, String meteorSize) {
        WorldBossConfig config = WorldBossConfigManager.get();
        if (!config.enabled()) return "the World Boss system is turned off (enabled=false in "
                + WorldBossConfigManager.path().getFileName() + ")";
        if (state == null) return "the World Boss system has not started yet";
        if (state.active()) return "a World Boss is already active";
        if (FinaleFights.showRunning()) return "the season's finale is running; no World Boss starts until it is over";
        boolean season = kind == WorldBossKind.METEOR && SeasonLink.on();
        WorldBossConfig.Meteor.Size meteorSpec = kind == WorldBossKind.METEOR ? config.meteorFor(season).size(meteorSize) : null;
        if (kind == WorldBossKind.METEOR && meteorSpec == null) return CelestialBoss.unknownSize(config, meteorSize);
        List<String> candidates = switch (kind) {
            case DAILY -> dailyDefinitions(config);
            case METEOR -> CelestialBoss.definitions(meteorSpec);
            default -> config.raidDefinitions();
        };
        List<String> loaded = new ArrayList<>();
        for (String id : candidates) {
            ResourceLocation parsed = ResourceLocation.tryParse(id);
            if (parsed != null && RaidDefinitionRegistry.get(parsed) != null) loaded.add(id);
            else RaidLog.warn("World Boss config names raid definition {}, which is not loaded; skipping it.", id);
        }
        String pickedId = WorldBossRules.pickDefinition(loaded, state.definitionId(), ThreadLocalRandom.current());
        if (pickedId == null) return kind == WorldBossKind.DAILY
                ? "no raid definition is loaded for the daily boss (daily.raid_definitions " + config.daily().raidDefinitions()
                        + ", tiers " + config.daily().tiers() + ")"
                : kind == WorldBossKind.METEOR
                ? "no raid definition is loaded for a " + meteorSize + " meteor (tiers " + meteorSpec.tiers() + ")"
                : "none of the configured raid definitions is loaded: " + config.raidDefinitions();
        RaidDefinition definition = RaidDefinitionRegistry.get(ResourceLocation.parse(pickedId));
        // With spawn markers placed in an arena, the boss stands at one of them; otherwise it appears at a random surface spot near a player.
        ArenaPick arenaPick = config.arena().enabled() ? pickArena(current) : null;
        if (arenaPick != null && arenaPick.problem() != null) return arenaPick.problem();
        boolean arenaMode = arenaPick != null;
        ServerLevel level;
        BlockPos spot;
        if (arenaMode) {
            level = arenaPick.level();
            spot = arenaPick.pos();
        } else {
            ResourceLocation dimensionId = ResourceLocation.tryParse(config.spawnDimension());
            level = dimensionId == null ? null : current.getLevel(ResourceKey.create(Registries.DIMENSION, dimensionId));
            if (level == null) return "dimension " + config.spawnDimension() + " does not exist";
            ServerPlayer anchor = near != null && near.level() == level ? near : randomPlayerIn(level);
            if (anchor == null) return "nobody is online in " + config.spawnDimension() + " to place the boss around";
            spot = findLand(level, anchor.blockPosition(), config);
            if (spot == null) return "no suitable surface" + (LandClaimGuard.active() && CobbleRaidsConfigManager.get().landClaims().avoid() ? " outside land claims" : "")
                    + " was found after " + config.spawnAttempts() + " attempts";
        }

        long now = System.currentTimeMillis();
        float pool = WorldBossScaling.poolSize(config.poolBase(), config.damagePerPlayerMinute(), 1,
                config.minutesPerPlayer(), config.maxMinutes(), config.poolMax());
        WorldBossState s = state;
        // Before anything is spawned: a crash during the start must not let the same day run again after the restart.
        if (dailyDay != null) s.markDailyDay(dailyDay);
        s.begin(kind, UUID.randomUUID(), definition.id().toString(), level.dimension().location().toString(),
                spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, now,
                kind == WorldBossKind.METEOR ? now + meteorSpec.lifetimeMinutes() * 60_000L : WorldBossRules.endMillis(config, now, kind),
                new WorldBossPool(pool), arenaMode);
        if (kind == WorldBossKind.METEOR) {
            s.setMeteorSize(meteorSpec.id());
            s.setSeasonRules(season);
        }
        DUELS.clear();
        DUEL_PLAYER.clear();
        DAILY_SEEN.clear();
        PLACES.clear();
        dailyPresentLogged = -1;
        CHAIN.clear();
        GATHERED.clear();
        LAST_DUEL_START.clear();
        flush(current);
        try {
            // A meteor's boss appears when the meteor strikes (CelestialBoss), not while it is still in the sky.
            if (kind == WorldBossKind.METEOR) CelestialBoss.falling();
            else spawnShowpiece(current, true);
        } catch (RuntimeException ex) {
            // The event still runs from its saved position; the boss just has no model until a restart.
            RaidLog.error("World Boss {} started but its showpiece could not be spawned", s.bossId(), ex);
        }
        if (kind == WorldBossKind.DAILY) {
            if (s.renown().isEmpty()) {
                RaidLog.warn("Daily World Boss {} ({}) rolled no renown (no epithet fits it); it fights as an ordinary World Boss.", s.bossId(),
                        definition.id());
            }
            // The renown's share is known only now, from what the standing boss rolled.
            s.pool().growTo(targetPool(config, 1, s));
            pool = s.pool().max();
            flush(current);
        }
        if (kind == WorldBossKind.METEOR) {
            // The pool is sized for the players there are (at least minPlayers), as for the daily boss.
            s.pool().resizeTo(targetPool(config, 1, s));
            pool = s.pool().max();
            flush(current);
        }
        ensureBar(current);
        announceStart(current, definition, level, spot, arenaMode, s);
        RaidLog.info("World Boss {} started{}: {} at {} {} {} in {}, pool {}", s.bossId(), arenaMode ? " at an arena marker" : "", definition.id(),
                spot.getX(), spot.getY(), spot.getZ(), level.dimension().location(), Math.round(pool));
        return null;
    }

    /**
     * The raid definitions the daily boss is drawn from: {@code daily.raid_definitions} when it names any, otherwise every loaded definition of
     * {@code daily.tiers} that spawns in the wild (event-only definitions, which never spawn on their own, are left out).
     */
    /**
     * The Coin Album's species: every species the Daily Boss can field (its pool is the album), id to the boss's tier, in pool order. A
     * species with two definitions keeps the first.
     */
    public static Map<String, String> albumSpecies() {
        Map<String, String> out = new LinkedHashMap<>();
        for (String id : dailyDefinitions(WorldBossConfigManager.get())) {
            ResourceLocation parsed = ResourceLocation.tryParse(id);
            RaidDefinition definition = parsed == null ? null : RaidDefinitionRegistry.get(parsed);
            if (definition != null) out.putIfAbsent(definition.species().toString(), definition.rarityTier().serializedName());
        }
        return out;
    }

    private static List<String> dailyDefinitions(WorldBossConfig config) {
        if (!config.daily().raidDefinitions().isEmpty()) return config.daily().raidDefinitions();
        List<String> ids = new ArrayList<>();
        for (RaidDefinition definition : RaidDefinitionRegistry.all()) {
            if (definition.spawn().enabled() && config.daily().tiers().contains(definition.rarityTier().serializedName())) {
                ids.add(definition.id().toString());
            }
        }
        ids.sort(null);
        return ids;
    }

    /**
     * Fits the daily boss's pool to the players still taking part. Someone who left the zone or disconnected keeps counting for
     * {@code daily.grace_seconds} (a meteor counts by hits instead, see {@link FighterPlaces}); after that the pool shrinks, keeping its percentage, and grows back by their full share when they return.
     */
    private static void tickDailyPresence(MinecraftServer current, WorldBossConfig config, WorldBossState s, long now) {
        if (s.pool() == null || s.pool().isDefeated()) return;
        boolean meteor = s.kind() == WorldBossKind.METEOR;
        for (UUID id : s.participants()) {
            ServerPlayer player = current.getPlayerList().getPlayer(id);
            boolean taking = player != null && (DUELS.containsKey(id) || CHAIN.containsKey(id) || inRange(player, s, config));
            if (meteor) PLACES.seen(id, taking, now);
            else if (taking) DAILY_SEEN.put(id, now);
            else DAILY_SEEN.putIfAbsent(id, now);   // after a restart: everyone gets the grace to come back
        }
        if (meteor) {
            for (UUID gone : PLACES.release(s.participants(), s.pool().contributions().keySet(), DUELS.keySet(), now)) {
                s.removeParticipant(gone);
                stateDirty = true;
            }
        }
        float before = s.pool().max();
        if (seasonRules(s)) {
            sizeMeteor(config, s, now);
            if (Math.abs(s.pool().max() - before) < 0.5f) return;
        } else {
            float target = targetPool(config, 0, s);
            if (Math.abs(target - before) < 0.5f) return;
            s.pool().resizeTo(target);
        }
        stateDirty = true;
        barDirty = true;
        int present = dailyPresent(s, config, now);
        if (present != dailyPresentLogged) {
            dailyPresentLogged = present;
            RaidLog.info("World Boss {}: {} of {} players present, pool {} -> {} (now {})", s.bossId(), present, s.participants().size(),
                    Math.round(before), Math.round(s.pool().max()), Math.round(s.pool().current()));
        }
    }

    /** Fits a season meteor's pool to who fights it now ({@link MeteorFighters#size}). */
    private static void sizeMeteor(WorldBossConfig config, WorldBossState s, long now) {
        WorldBossConfig.Meteor meteor = meteorOf(s, config);
        s.fighters().size(s.pool(), PLACES.who(s.participants(), DUELS.keySet(), now, meteor.graceSeconds() * 1000L),
                players -> CelestialBoss.pool(meteor, s.meteorSize(), players));
    }

    private static int dailyPresent(WorldBossState s, WorldBossConfig config, long now) {
        if (s.kind() == WorldBossKind.METEOR) {
            return PLACES.counting(s.participants(), DUELS.keySet(), now, meteorOf(s, config).graceSeconds() * 1000L);
        }
        return WorldBossRules.present(s.participants(), DAILY_SEEN, now, config.daily().graceSeconds() * 1000L);
    }

    /** The World Pool for {@code active} players, made bigger by the boss's renown (a share of 1 for none). */
    private static float targetPool(WorldBossConfig config, int active, WorldBossState s) {
        if (s.kind() == WorldBossKind.METEOR) {
            return CelestialBoss.pool(meteorOf(s, config), s.meteorSize(), dailyPresent(s, config, System.currentTimeMillis()));
        }
        if (s.kind() == WorldBossKind.DAILY) {
            WorldBossConfig.Daily daily = config.daily();
            return WorldBossScaling.renowned(WorldBossScaling.dailyPool(daily.duelHealth(), daily.winsPerPlayer(),
                    dailyPresent(s, config, System.currentTimeMillis()),
                    daily.minPlayers()), s.poolMultiplier());
        }
        return WorldBossScaling.renowned(WorldBossScaling.poolSize(config.poolBase(), config.damagePerPlayerMinute(), active,
                config.minutesPerPlayer(), config.maxMinutes(), config.poolMax()), s.poolMultiplier());
    }

    /** How much bigger a renown makes the pool: the same shares a renowned raid boss gets on its raid pool. */
    private static float renownMultiplier(RaidRenown renown) {
        CobbleRaidsConfig.Renown config = CobbleRaidsConfigManager.get().renown();
        return WorldBossScaling.renownMultiplier(config.baseHealthBonus(), config.healthBonus(), renown.boon().kind() == RenownBoon.Kind.HP_POOL);
    }

    /** What {@link #stop} did: whether an event was running, and how many leftover bosses it removed at the boss's last spot. */
    public record StopResult(boolean wasActive, int swept) {}

    /**
     * Ends the active World Boss without a defeat, and removes every boss standing at its last spot: not only the showpiece this server is
     * tracking but copies an earlier run left behind (an old build, a crash, a restart that respawned the showpiece). Run it with nothing
     * active to clear leftovers from an event that already ended.
     */
    public static StopResult stop(MinecraftServer current) {
        if (state == null) return new StopResult(false, 0);
        if (state.active()) return new StopResult(true, end(current, "The World Boss has been called off."));
        return new StopResult(false, sweepLeftovers(current));
    }

    /** Ends the event; returns how many leftover bosses it swept up at the boss's spot besides the showpiece. */
    private static int end(MinecraftServer current, String message) {
        WorldBossState s = state;
        WorldBossPool pool = s.pool();
        UUID bossId = s.bossId();
        String definitionId = s.definitionId();
        Map<UUID, Float> damage = pool == null ? Map.of() : pool.contributions();
        float total = pool == null ? 0f : pool.max();
        boolean daily = s.kind() == WorldBossKind.DAILY;
        boolean meteor = s.kind() == WorldBossKind.METEOR;
        if (meteor) CelestialBoss.gone(current);
        String name = daily || meteor ? bossName(s) : null;      // read before finish() clears the boss
        abortDuels();
        s.finish(System.currentTimeMillis());
        flush(current);
        removeShowpiece(current);
        int swept = sweepLeftovers(current);
        Set<UUID> away = new LinkedHashSet<>(RETURN_TO.keySet());
        away.addAll(s.waysBack().keySet());
        for (UUID warped : away) {
            ServerPlayer visitor = current.getPlayerList().getPlayer(warped);
            if (visitor != null) say(visitor, "The fight is over. /cobbleraids worldboss return takes you back.", ChatFormatting.YELLOW);
        }
        clearBar();
        if (daily) {
            // The daily boss speaks as the Daily Boss and names itself, not as the generic event World Boss
            String said = message.replace("The World Boss", name);
            broadcast(current, dailyPrefix().append(Component.literal(said + " A new renowned boss comes tomorrow.")
                    .withStyle(ChatFormatting.YELLOW)));
        } else if (meteor) {
            broadcast(current, CelestialBoss.prefix().append(Component.literal(message.replace("The World Boss", name))
                    .withStyle(ChatFormatting.YELLOW)));
        } else {
            broadcast(current, Component.literal("[World Boss] ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                    .append(Component.literal(message).withStyle(ChatFormatting.YELLOW)));
        }
        for (WorldBossListener listener : LISTENERS) {
            RaidFaultBarrier.guard("worldboss:listener-ended",
                    () -> listener.onEnded(bossId, definitionId, damage, total));
        }
        CHAIN.clear();
        GATHERED.clear();
        RaidLog.info("World Boss {} ended undefeated: {} damage of {}; {} leftover boss(es) swept", bossId,
                Math.round(pool == null ? 0f : pool.totalDamage()), Math.round(total), swept);
        return swept;
    }

    // ---- joining and duelling ----

    /** Starts a duel for the player and begins their chain. Returns null on success, else why not. */
    public static String join(ServerPlayer player) {
        WorldBossConfig config = WorldBossConfigManager.get();
        WorldBossState s = state;
        if (s == null || !s.active() || s.pool() == null) return "There is no World Boss right now.";
        if (s.pool().isDefeated() || s.pool().current() <= 0f) return "The World Boss has already fallen.";
        if (DUELS.containsKey(player.getUUID())) return "You are already in a duel.";
        boolean meteor = s.kind() == WorldBossKind.METEOR;
        if (!WorldBossRules.hasRoom(fighters(s), player.getUUID())) {
            if (meteor) CelestialBoss.refused(player, "full", capOf(player, s));
            return "The World Boss already has " + WorldBossRules.MAX_PLAYERS + " challengers.";
        }
        int cap = maxPlayers(s, config);
        // Counted over everyone who has taken a place, not just those fighting now: players waiting for the opening countdown hold one too,
        // so a 26th is refused when they join rather than told "you are in" and turned away when the fight opens, and a place is kept
        // while its player heals. Participants also size the daily pool, so nobody can be in the pool without a place.
        if (!WorldBossRules.hasRoom(s.participants(), player.getUUID(), cap)) {
            if (meteor) CelestialBoss.refused(player, "full", capOf(player, s));
            return (s.kind() == WorldBossKind.METEOR ? "The meteor boss" : "The daily boss") + " is full: " + cap + " players are already fighting it.";
        }
        String why = cannotDuel(player, s, config);
        if (why != null) return why;
        // The place is taken at the first join and kept, so leaving to heal never costs it (a meteor's is given back after a while without damage).
        if (seasonRules(s)) s.fighters().join(player.getUUID(), LevelCapHook.capFor(player));
        if (s.addParticipant(player.getUUID())) {
            stateDirty = true;
            if (meteor) CelestialBoss.joined(player, capOf(player, s));
            else SeasonLink.post(player, "worldboss.join");
        }
        DAILY_SEEN.put(player.getUUID(), System.currentTimeMillis());
        PLACES.joined(player.getUUID(), System.currentTimeMillis());
        CHAIN.remove(player.getUUID());
        int gatherLeft = joinSecondsLeft(s, config);
        if (gatherLeft > 0) {
            if (GATHERED.putIfAbsent(player.getUUID(), System.currentTimeMillis()) == null) barDirty = true;
            say(player, "You are in. The fight opens in " + gatherLeft + " s, so everyone can join.", ChatFormatting.LIGHT_PURPLE);
            return null;
        }
        return startDuel(player, s, config);
    }

    /** Seconds left before duels open for this boss (0 once open). Counted from when the boss appeared, so a restart does not restart it. */
    private static int fightTicks(WorldBossState s) {
        return WorldBossRules.fightTicks(s.startedAtMillis(), WorldBossConfigManager.get().joinCountdownSeconds(), System.currentTimeMillis());
    }

    private static int joinSecondsLeft(WorldBossState s, WorldBossConfig config) {
        return WorldBossRules.joinSecondsLeft(s.startedAtMillis(), config.joinCountdownSeconds(), System.currentTimeMillis());
    }

    /** When the countdown ends, starts the duel of everyone who joined during it, all in the same second. */
    private static void openGathered(MinecraftServer current, WorldBossConfig config) {
        WorldBossState s = state;
        if (GATHERED.isEmpty() || joinSecondsLeft(s, config) > 0) return;
        List<UUID> waiting = new ArrayList<>(GATHERED.keySet());
        GATHERED.clear();
        broadcast(current, Component.literal("[World Boss] ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal("The fight is open! " + waiting.size() + " fighter(s) go in together.").withStyle(ChatFormatting.YELLOW)));
        for (UUID id : waiting) {
            ServerPlayer player = current.getPlayerList().getPlayer(id);
            if (player == null) continue;
            String problem = join(player);
            if (problem != null) say(player, problem, ChatFormatting.YELLOW);
        }
    }

    /** Everyone taking part: anyone who dealt damage, is dueling, or is waiting for their next duel. */
    private static Set<UUID> fighters(WorldBossState s) {
        Set<UUID> all = new HashSet<>(s.pool().contributions().keySet());
        all.addAll(DUELS.keySet());
        all.addAll(CHAIN.keySet());
        return all;
    }

    /** Leaves the chain: no more automatic duels. Damage already dealt is kept. */
    public static boolean leave(ServerPlayer player) {
        return CHAIN.remove(player.getUUID()) != null;
    }

    private static String cannotDuel(ServerPlayer player, WorldBossState s, WorldBossConfig config) {
        if (!player.isAlive() || player.isSpectator()) return "You cannot duel right now.";
        if (!inRange(player, s, config)) return "You are too far from the World Boss (limit "
                + Math.round(WorldBossRules.zoneRadius(s, config)) + " blocks).";
        if (Cobblemon.INSTANCE.getBattleRegistry().getBattleByParticipatingPlayer(player) != null) {
            return "Finish your current battle first.";
        }
        boolean meteor = s.kind() == WorldBossKind.METEOR;
        String locked = seasonRules(s) ? meteorRefusal(player, s) : EntryCaps.refusal("World Bosses", LevelCapHook.capFor(player),
                EntryCapsManager.get().worldBoss());
        if (locked != null) {
            if (!meteor) SeasonLink.capRefused(player, "world_boss", EntryCapsManager.get().worldBoss());
            return locked;
        }
        int cap = capOf(player, s);
        String capped = LevelCapHook.refusal(player, cap);
        if (capped != null) {
            if (meteor) CelestialBoss.refused(player, "over_cap", cap);
            return capped;
        }
        if (!LevelCapHook.hasFighter(player, cap)) {
            if (meteor) CelestialBoss.refused(player, "fainted", cap);
            return "None of your Pokemon can fight. Heal them first.";
        }
        return null;
    }

    // ---- a meteor by the season's rules ----

    /** Whether this is a meteor that fell while the season was on: everybody fights it at their own level cap. */
    private static boolean seasonRules(WorldBossState s) {
        return s.kind() == WorldBossKind.METEOR && s.seasonRules();
    }

    private static WorldBossConfig.Meteor meteorOf(WorldBossState s, WorldBossConfig config) { return config.meteorFor(s.seasonRules()); }

    /** The most players that may hold a place at this boss, 0 for no cap of its own. */
    private static int maxPlayers(WorldBossState s, WorldBossConfig config) {
        return s.kind() == WorldBossKind.DAILY ? config.daily().maxPlayers() : s.kind() == WorldBossKind.METEOR ? meteorOf(s, config).maxPlayers() : 0;
    }

    /** The level cap this player fights the boss with: at a season's meteor the one they first joined with, otherwise the one they have now. */
    private static int capOf(ServerPlayer player, WorldBossState s) {
        int current = LevelCapHook.capFor(player);
        return seasonRules(s) ? s.fighters().cap(player.getUUID(), current) : current;
    }

    /** Why this player's level cap does not open a meteor of this size, or null when it does. */
    static String meteorRefusal(ServerPlayer player, WorldBossState s) {
        String size = s.meteorSize();
        String what = size.isEmpty() ? "Meteors" : Character.toUpperCase(size.charAt(0)) + size.substring(1) + " meteors";
        return EntryCaps.refusal(what, capOf(player, s), EntryCapsManager.get().requiredForMeteor(size));
    }

    /** Whether a meteor's fight is open to this player's level cap. */
    public static boolean openFor(ServerPlayer player, WorldBossState s) { return meteorRefusal(player, s) == null; }

    /** Whether this player has a place at the boss or could take one. */
    public static boolean hasPlace(UUID player, WorldBossState s) {
        return WorldBossRules.hasRoom(fighters(s), player) && WorldBossRules.hasRoom(s.participants(), player,
                maxPlayers(s, WorldBossConfigManager.get()));
    }

    static boolean atTheBoss(ServerPlayer player, WorldBossState s) { return inRange(player, s, WorldBossConfigManager.get()); }

    /** The season's meteor that is up or falling now, or null. */
    static WorldBossState seasonMeteor() {
        WorldBossState s = state;
        return s != null && s.active() && seasonRules(s) && s.pool() != null && !s.pool().isDefeated() ? s : null;
    }

    /** The season's meteor once it has landed in the open, or null: what a star ride goes to. */
    static WorldBossState standingMeteor() {
        WorldBossState s = seasonMeteor();
        return s != null && !s.arena() && CelestialBoss.landed() ? s : null;
    }

    /**
     * Counts a won World Boss for everyone who did a fair part of it, and for {@code paidEarly}, who were paid for less. Each count has its own id,
     * so a repeat adds nothing. @return false when a count could not be delivered
     */
    public static boolean countWin(WorldBossState s, Map<UUID, Float> damage, Set<UUID> paidEarly) {
        boolean delivered = true;
        int players = 0;
        double total = 0;
        for (float amount : damage.values()) {
            if (!(amount > 0f)) continue;
            players++;
            total += amount;
        }
        String mark = s.bossId().toString();
        for (Map.Entry<UUID, Float> entry : damage.entrySet()) {
            UUID player = entry.getKey();
            if (!paidEarly.contains(player) && !MeteorPay.fairPart(total <= 0 ? 0 : entry.getValue() / total, players)) continue;
            delivered &= SeasonLink.count("shared_boss:" + mark + ":" + player, player, "shared_boss", mark, 1);
            if (s.kind() == WorldBossKind.METEOR) {
                delivered &= SeasonLink.count("meteor_boss:" + mark + ":" + player, player, "meteor_boss", mark, 1);
            }
        }
        return delivered;
    }

    /** A starter raid's Threat, for a meteor duel below {@link MeteorFighters#FULL_CAP}. */
    private static final int EARLY_THREAT = com.cobbleraids.raid.AscensionLibArming.threatFor(com.cobbleraids.config.RaidRarityTier.STARTER);

    private static String startDuel(ServerPlayer player, WorldBossState s, WorldBossConfig config) {
        ResourceLocation definitionId = ResourceLocation.tryParse(s.definitionId());
        if (definitionId == null) return "The World Boss definition is invalid.";
        long nowMillis = System.currentTimeMillis();
        LAST_DUEL_START.put(player.getUUID(), nowMillis);
        int active = WorldBossRules.activePlayers(LAST_DUEL_START, nowMillis, config.activeWindowSeconds() * 1000L);
        if (seasonRules(s)) sizeMeteor(config, s, nowMillis);
        else s.pool().growTo(targetPool(config, active, s));
        s.touch();
        stateDirty = true;
        barDirty = true;

        UUID encounterId = UUID.randomUUID();
        Vec3 position = seasonRules(s) ? clearDuelPosition(player) : duelPosition(player);
        if (position == null) return "The duel cannot start from where you are standing.";
        EncounterPolicy policy = EncounterPolicy.none().withCarryover(true, true).withAscensionEffects(true);
        // The daily boss fights at full strength: the boss's own level (renown adds its bonus on top).
        int duelLevel = config.duelBossLevel();
        float weight = 1f;
        boolean early = false;
        if (s.kind() == WorldBossKind.DAILY) {
            RaidDefinition dailyDefinition = RaidDefinitionRegistry.get(definitionId);
            duelLevel = WorldBossScaling.dailyDuelLevel(config.daily().duelLevel(), dailyDefinition == null ? duelLevel : dailyDefinition.level());
        } else if (s.kind() == WorldBossKind.METEOR) {
            RaidDefinition meteorDefinition = RaidDefinitionRegistry.get(definitionId);
            duelLevel = CelestialBoss.duelLevel(meteorOf(s, config), meteorDefinition == null ? duelLevel : meteorDefinition.level());
            if (seasonRules(s)) {
                // The boss comes down to the player's level cap, and their hits count for as much of the pool as anybody's.
                int cap = capOf(player, s);
                duelLevel = Math.min(duelLevel, cap);
                weight = MeteorWeights.weight(config.meteor().season().hitWeights(), duelLevel);
                early = cap < MeteorFighters.FULL_CAP;
            }
        }
        // One battle for the whole boss: the duel's health is the World Boss's, so it only ends when the boss does or the team faints.
        long duelHealth = (long) Math.ceil(s.pool().max() / weight);
        EncounterRequest request = new EncounterRequest(OWNER, encounterId, List.of(player), definitionId,
                player.serverLevel(), position, duelLevel, OptionalLong.of(duelHealth),
                policy, EncounterRules.none());
        // Threat VII: owned encounters are not armed by the factory, so each duel declares itself to AscensionLib under its own key
        // (the encounter id stands in for the boss Pokemon's UUID) and arms its one player. Nothing happens with Threat off.
        List<UUID> self = List.of(player.getUUID());
        RaidDefinition fought = RaidDefinitionRegistry.get(definitionId);
        boolean armed = fought != null && com.cobbleraids.raid.AscensionLibArming.declare(self, encounterId,
                fought.species().toString(), s.kind() == WorldBossKind.METEOR ? duelLevel : config.duelBossLevel(),
                early ? EARLY_THREAT : com.cobbleraids.raid.AscensionLibArming.WORLD_BOSS_THREAT);
        if (armed) com.cobbleraids.raid.AscensionLibArming.arm(self, encounterId);
        StartResult result;
        // The daily boss's duel copies carry its renown and affix, so every duel fights the boss that was announced.
        RaidRenown renown = s.kind() == WorldBossKind.DAILY ? s.renown().orElse(null) : null;
        RenownAffix affix = s.affix().orElse(null);
        java.util.function.Supplier<StartResult> plain = () -> RaidBossSpawner.withoutMoves(config.bossBannedMoves(),
                () -> EncounterService.start(request, DUEL_LISTENER));
        // The team is picked by the saved cap, and a low level player's boss is declared like a starter raid's (the battle's own start declares it
        // again, at its tier's Threat, so it is told too).
        int threat = early ? EARLY_THREAT : 0;
        java.util.function.Supplier<StartResult> begin = !seasonRules(s) ? plain : () -> LevelCapHook.withCap(player, capOf(player, s),
                () -> com.cobbleraids.raid.AscensionLibArming.withThreat(threat, plain));
        try {
            result = renown == null ? begin.get() : RaidBossSpawner.withRenown(renown, affix, begin);
        } catch (RuntimeException ex) {
            RaidLog.error("World Boss duel for {} could not start", player.getGameProfile().getName(), ex);
            if (armed) com.cobbleraids.raid.AscensionLibArming.endEncounter(encounterId);
            return "The duel could not start. Tell an administrator.";
        } finally {
            if (armed) com.cobbleraids.raid.AscensionLibArming.disarmAll(self);
        }
        if (result instanceof StartResult.Refused refused) {
            if (armed) com.cobbleraids.raid.AscensionLibArming.endEncounter(encounterId);
            return refused.reason();
        }
        DUELS.put(player.getUUID(), new Duel(encounterId, weight));
        PokemonEntity duelBoss = EncounterService.bossOf(encounterId);
        if (duelBoss != null) duelBoss.getPokemon().setScaleModifier(config.duelBossScale());
        if (duelBoss != null) hideDuelBoss(duelBoss);   // the player sees their Pokemon fight the big boss
        // Written for the one case that matters: a duel that is followed by a frozen server leaves this line as the last thing it said.
        RaidLog.info("World Boss duel {}: player {} at ({}, {}, {}), boss asked for ({}, {}, {}) and now at {}, size x{}, party of {}",
                encounterId, player.getGameProfile().getName(), Math.round(player.getX()), Math.round(player.getY()), Math.round(player.getZ()),
                Math.round(position.x), Math.round(position.y), Math.round(position.z),
                duelBoss == null ? "?" : Math.round(duelBoss.getX()) + ", " + Math.round(duelBoss.getY()) + ", " + Math.round(duelBoss.getZ()),
                config.duelBossScale(), partySize(player));
        DUEL_PLAYER.put(encounterId, player.getUUID());
        EncounterService.shareBattle(encounterId, s.pool().max() / weight, s.pool().current() / weight,
                WorldBossRules.VENOM_TICKS, WorldBossRules.VENOM_IMMUNE_TURNS);
        say(player, "A duel against the World Boss begins!", ChatFormatting.LIGHT_PURPLE);
        return null;
    }

    /**
     * Where the duel's private boss stands: the first of {@link WorldBossDuelSpot#candidates} (6 blocks and more round the player, in front first)
     * that has loaded ground within a few blocks of the player's height and nothing solid or watery at its feet. Never the player's own spot: a boss
     * on top of the player makes Cobblemon divide by a zero distance, and the NaN that follows freezes the server thread in a block raycast
     * (found in two thread dumps). With no good ground at all (the player is flying, or in a cave) the nearest candidate at the player's own
     * height is used, which is still at least 6 blocks away.
     */
    public static Vec3 duelPosition(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle();
        var spots = WorldBossDuelSpot.candidates(player.getX(), player.getZ(), look.x, look.z);
        for (double[] spot : spots) {
            BlockPos column = BlockPos.containing(spot[0], player.getY(), spot[1]);
            if (!level.hasChunkAt(column)) continue;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ());
            if (Math.abs(y - player.getY()) > 6.0) continue;   // a cliff or a roof, not somewhere to stand
            BlockPos feet = new BlockPos(column.getX(), y, column.getZ());
            if (!level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()) continue;
            if (!level.getFluidState(feet).isEmpty() || !level.getFluidState(feet.below()).isEmpty()) continue;
            return new Vec3(spot[0], y, spot[1]);
        }
        double[] fallback = spots.isEmpty() ? null : spots.get(0);
        return fallback == null ? null : new Vec3(fallback[0], player.getY(), fallback[1]);
    }

    /**
     * As {@link #duelPosition}, for a boss that is to be seen: the first place with room for a boss of three blocks and nothing between it and the
     * player's eyes ({@link ClearSpot}). A hedge is no such place, though the height map calls it ground. {@link #duelPosition} when there is none.
     */
    public static Vec3 clearDuelPosition(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle();
        Vec3 eyes = player.getEyePosition();
        double[] spot = ClearSpot.find(player.getX(), player.getY(), player.getZ(), look.x, look.z, new ClearSpot.Ground() {
            @Override
            public boolean free(int x, int y, int z) {
                BlockPos at = new BlockPos(x, y, z);
                if (!level.hasChunkAt(at) || !level.getFluidState(at).isEmpty()) return false;
                var shape = level.getBlockState(at).getCollisionShape(level, at);
                return shape.isEmpty() || shape.max(net.minecraft.core.Direction.Axis.Y) <= 0.25;
            }

            @Override
            public boolean holds(int x, int y, int z) {
                BlockPos at = new BlockPos(x, y, z);
                return level.hasChunkAt(at) && !level.getBlockState(at).getCollisionShape(level, at).isEmpty();
            }

            @Override
            public boolean seen(double x, double y, double z) {
                return level.clip(new net.minecraft.world.level.ClipContext(eyes, new Vec3(x, y, z),
                        net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, player))
                        .getType() == net.minecraft.world.phys.HitResult.Type.MISS;
            }
        });
        return spot == null ? duelPosition(player) : new Vec3(spot[0], spot[1], spot[2]);
    }

    private static final EncounterListener DUEL_LISTENER = new EncounterListener() {
        @Override
        public void onDamage(UUID encounterId, UUID playerId, float applied) {
            strike(playerId, applied);
        }

        @Override
        public void onEnded(EncounterResult result) {
            duelEnded(result);
        }
    };

    private static void strike(UUID playerId, float applied) {
        WorldBossState s = state;
        MinecraftServer current = server;
        if (s == null || current == null || !s.active() || s.pool() == null) return;
        Duel duel = DUELS.get(playerId);
        float weight = duel == null ? 1f : duel.weight();
        float dealt = s.pool().strike(playerId, applied * weight);
        if (dealt <= 0f) return;
        if (seasonRules(s)) {
            s.fighters().hit(playerId);
            // A rest too small for this duel's bar to show is no rest: the hit that left it takes it.
            if (s.pool().current() > 0f && MeteorWeights.nothingLeft(s.pool().current(), weight)) dealt += s.pool().strike(playerId, s.pool().current());
        }
        final float taken = dealt;
        PLACES.hit(playerId, System.currentTimeMillis());
        s.touch();
        stateDirty = true;
        barDirty = true;
        // Before any defeat handling, which ends the other duels: the winning hit is shown too.
        RaidFaultBarrier.guard("worldboss:tell-hit", () -> tellOfHit(current, s, playerId, taken));
        if (s.pool().current() <= 0f) handleDefeat(current);
    }

    /** Shows the other fighters who took that much off the shared health, so their bar does not drop for no reason. */
    private static void tellOfHit(MinecraftServer current, WorldBossState s, UUID attacker, float dealt) {
        ServerPlayer by = current.getPlayerList().getPlayer(attacker);
        if (by == null || DUELS.isEmpty()) return;
        Entity boss = showpiece(current, s);
        double hitX = boss == null ? s.x() : boss.getX();
        double hitY = (boss == null ? s.y() : boss.getY()) + WorldBossRules.hitAnchorHeight(boss == null ? 0f : boss.getBbHeight());
        double hitZ = boss == null ? s.z() : boss.getZ();
        for (UUID viewer : WorldBossRules.toldOfHit(DUELS.keySet(), attacker)) {
            ServerPlayer player = current.getPlayerList().getPlayer(viewer);
            Duel watching = DUELS.get(viewer);
            if (player == null || watching == null) continue;
            // In the size of the viewer's own bar, which is what they see drop.
            BossHitNetworking.send(player, new BossHitPayload(by.getGameProfile().getName(), WorldBossRules.shownDamage(dealt / watching.weight()),
                    hitX, hitY, hitZ));
        }
    }

    private static void duelEnded(EncounterResult result) {
        com.cobbleraids.raid.AscensionLibArming.endEncounter(result.encounterId());   // the duel's own Threat declaration; harmless if it had none
        UUID playerId = DUEL_PLAYER.remove(result.encounterId());
        if (playerId == null) return;
        DUELS.remove(playerId);
        WorldBossState s = state;
        MinecraftServer current = server;
        if (s == null || current == null || !s.active()) return;
        ServerPlayer player = current.getPlayerList().getPlayer(playerId);
        if (s.pool() != null && s.pool().isDefeated()) return;
        if (seasonRules(s)) PLACES.duelEnded(playerId, System.currentTimeMillis());
        if (s.kind() == WorldBossKind.METEOR && result.outcome() == EncounterOutcome.DEFEAT) SeasonLink.post(player, "meteor.duel_lost");
        if (player == null || !WorldBossConfigManager.get().chain()) return;
        CHAIN.put(playerId, player.serverLevel().getGameTime());
    }

    /**
     * A duel lasts as long as its player stays: what others deal, and a pool that grows or shrinks, shows in it at once, and walking out of
     * the zone ends it. A player who left the server is dealt with by the raid's own disconnect handling.
     */
    private static void tickDuels(MinecraftServer current, WorldBossConfig config) {
        WorldBossState s = state;
        if (s.pool() == null || s.pool().isDefeated()) return;
        for (Map.Entry<UUID, Duel> entry : DUELS.entrySet()) {
            ServerPlayer player = current.getPlayerList().getPlayer(entry.getKey());
            if (player == null) continue;
            UUID encounterId = entry.getValue().encounterId();
            float weight = entry.getValue().weight();
            if (seasonRules(s)) {
                s.fighters().second(entry.getKey());
                s.touch();
                stateDirty = true;
            }
            if (inRange(player, s, config)) EncounterService.shareHealth(encounterId, s.pool().max() / weight, s.pool().current() / weight);
            else EncounterService.abort(encounterId);
        }
    }

    private static void tickChains(MinecraftServer current, WorldBossConfig config) {
        WorldBossState s = state;
        boolean over = s.pool() == null || s.pool().isDefeated();
        for (Map.Entry<UUID, Long> entry : CHAIN.entrySet()) {
            UUID playerId = entry.getKey();
            ServerPlayer player = current.getPlayerList().getPlayer(playerId);
            boolean online = player != null;
            boolean fainted = online && !LevelCapHook.hasFighter(player, capOf(player, s));
            long now = online ? player.serverLevel().getGameTime() : 0L;
            int breather = WorldBossRules.breatherSeconds(config, fainted);
            long waited = online ? now - entry.getValue() : 0L;
            boolean elapsed = waited >= breather * (long) SECOND;
            WorldBossRules.Step step = WorldBossRules.nextStep(over, false, online,
                    online && inRange(player, s, config),
                    online && Cobblemon.INSTANCE.getBattleRegistry().getBattleByParticipatingPlayer(player) != null,
                    online && !fainted, elapsed);
            switch (step) {
                case WAIT -> {
                    long left = Math.max(0L, breather - waited / SECOND);
                    player.displayClientMessage(Component.literal("Next duel in " + left + "s"
                            + (fainted ? " (heal your Pokemon!)" : "") + "  |  World Boss "
                            + percentLeft(s.pool()) + "% left").withStyle(ChatFormatting.LIGHT_PURPLE), true);
                }
                case START -> {
                    CHAIN.remove(playerId);
                    String problem = startDuel(player, s, config);
                    if (problem != null) say(player, problem, ChatFormatting.RED);
                }
                case FINISHED -> CHAIN.remove(playerId);
                case PAUSE_OFFLINE -> CHAIN.remove(playerId);
                case PAUSE_OUT_OF_RANGE -> pause(playerId, player, "You moved out of range of the World Boss.");
                case PAUSE_BUSY -> pause(playerId, player, "You are in a battle.");
                case PAUSE_NO_POKEMON -> pause(playerId, player, "None of your Pokemon can fight.");
                case PAUSE_OPTED_OUT -> CHAIN.remove(playerId);
            }
        }
    }

    private static void pause(UUID playerId, ServerPlayer player, String reason) {
        CHAIN.remove(playerId);
        if (player != null) say(player, reason + " Use /cr worldboss join to continue.", ChatFormatting.YELLOW);
    }

    // ---- defeat and rewards ----

    private static void handleDefeat(MinecraftServer current) {
        WorldBossState s = state;
        if (s == null || s.pool() == null) return;
        if (!s.pool().claimDefeat()) return;
        s.touch();
        flush(current);
        finishDefeat(current);
    }

    /**
     * Admin test tool: wins the active fight now. The pool's remaining health is dealt in one strike and credited to {@code credit}, then the
     * ordinary defeat path runs, so Raid Points, the announcement and every listener (the Spooky Essence payout among them) behave exactly as
     * after a real win. Damage already dealt by others is kept, so a test with several players still splits as it would have.
     *
     * @return null on success, otherwise why nothing happened
     */
    public static String forceWin(MinecraftServer current, ServerPlayer credit) {
        WorldBossState s = state;
        if (s == null || !s.active() || s.pool() == null) return "no World Boss is active";
        if (s.pool().isDefeated()) return "the World Boss is already defeated";
        float left = s.pool().current();
        // Split the rest across everyone taking part. Crediting it all to one player would make the average huge and push everybody else under
        // the pay threshold (a fraction of the average), so a test with several players would pay only the admin.
        Set<UUID> takingPart = new LinkedHashSet<>(s.pool().contributions().keySet());
        takingPart.add(credit.getUUID());
        takingPart.addAll(GATHERED.keySet());
        WorldBossConfig config = WorldBossConfigManager.get();
        for (ServerPlayer player : current.getPlayerList().getPlayers()) {
            if (inRange(player, s, config)) takingPart.add(player.getUUID());
            if (seasonRules(s) && takingPart.contains(player.getUUID())) s.fighters().join(player.getUUID(), LevelCapHook.capFor(player));
        }
        if (left > 0f) {
            float each = left / takingPart.size();
            for (UUID id : takingPart) s.pool().strike(id, each);
            if (s.pool().current() > 0f) s.pool().strike(credit.getUUID(), s.pool().current());
        }
        RaidLog.warn("World Boss {} was won by admin command, the last {} damage split across {} player(s)", s.bossId(), Math.round(left),
                takingPart.size());
        handleDefeat(current);
        return null;
    }

    /**
     * Pays and announces a defeat. Safe to run again after a restart: Raid Points are guarded by a
     * flag saved first (at most once), and listeners by a flag saved after (at least once, which is
     * why the listener API names the boss id as an idempotency key).
     */
    private static void finishDefeat(MinecraftServer current) {
        WorldBossState s = state;
        WorldBossConfig config = WorldBossConfigManager.get();
        WorldBossPool pool = s.pool();
        Map<UUID, Float> damage = pool.contributions();
        float total = pool.max();

        if (!s.rewardsPaid() && s.kind() == WorldBossKind.DAILY) {
            payDaily(current, s, damage);
        } else if (!s.rewardsPaid() && s.kind() == WorldBossKind.METEOR) {
            if (!CelestialBoss.pay(current, s, damage)) {   // AscensionLib is not ready: tick() asks again, and nothing is marked until then
                removeShowpiece(current);
                clearBar();
                if (!CelestialBoss.payoutSetAside()) return;
                // The payout is kept beside this fight, which ends here, so that the daily boss and the next meteor can come.
                s.owe();
                tryOwed = true;
                RaidLog.warn("Meteor boss {}: its payout is set aside and made once AscensionLib can. Other World Bosses may start.", s.bossId());
            }
        } else if (!s.rewardsPaid()) {
            // Each player is marked paid and saved just before their own payment (at most once for them), and the whole step is marked done only
            // when the loop ends. A crash half way therefore costs the one player in flight, and the rerun after the restart pays the rest.
            int paid = 0;
            Set<UUID> paidPlayers = new LinkedHashSet<>();
            float average = WorldBossRules.averageDamage(damage);
            WorldBossPayoutStore payouts = WorldBossPayoutStore.get(current);
            String day = WorldBossPayoutStore.today();
            for (Map.Entry<UUID, Float> entry : damage.entrySet()) {
                float share = total <= 0f ? 0f : entry.getValue() / total;
                if (!WorldBossRules.qualifies(entry.getValue(), average, config.minOfAverage())) continue;
                final UUID playerId = entry.getKey();
                if (!WorldBossRules.mayBePaid(payouts.paidOn(playerId, day), config.rewardMaxPerDay())) {
                    ServerPlayer capped = current.getPlayerList().getPlayer(playerId);
                    if (capped != null) {
                        say(capped, "You have already earned " + config.rewardMaxPerDay() + " World Boss reward(s) today. This one pays nothing.", ChatFormatting.YELLOW);
                    }
                    continue;
                }
                if (!s.markPlayerPaid(playerId)) continue;   // paid before a restart
                payouts.record(playerId, day);
                flush(current);
                try {
                    payouts.flush(current);
                } catch (java.io.IOException ex) {
                    RaidLog.error("Could not save the World Boss payout count", ex);
                }
                final int amount = config.rewardRaidPoints();
                if (amount > 0) {
                    RaidFaultBarrier.guard("worldboss:award", () -> CobbleRaidsPoints.award(current, playerId, amount));
                }
                paid++;
                paidPlayers.add(playerId);
                ServerPlayer online = current.getPlayerList().getPlayer(playerId);
                if (online != null) {
                    say(online, "You earned " + amount + " Raid Points for " + Math.round(share * 1000f) / 10f
                            + "% of the damage.", ChatFormatting.GREEN);
                }
            }
            s.markRewardsPaid();
            flush(current);
            RaidLog.info("World Boss {} defeated: {} player(s) paid {} Raid Points each", s.bossId(), paid,
                    config.rewardRaidPoints());
            RaidFaultBarrier.guard("worldboss:loot", () -> payWorldBossLoot(current, s, config, damage, paidPlayers));
            // Balance phase 3: the fallen pool pays Cobblemon experience by share (PoolExperienceRules, x5 for a World Boss).
            RaidFaultBarrier.guard("worldboss:experience", () -> {
                RaidDefinition fallen = RaidDefinitionRegistry.get(ResourceLocation.tryParse(s.definitionId()));
                var species = fallen == null ? null : com.cobblemon.mod.common.api.pokemon.PokemonSpecies.getByIdentifier(fallen.species());
                if (species == null) return;
                com.cobbleraids.duel.PoolExperience.grant(current, species.getBaseExperienceYield(), config.duelBossLevel(),
                        com.cobbleraids.duel.PoolExperienceRules.WORLD_BOSS_MULTIPLIER, damage, damage.keySet());
            });
            // Balance phase 3: AscensionLib pays Apex Shards, attunement and dust by damage share (nothing with Threat off or no library).
            final UUID worldBossId = s.bossId();
            RaidFaultBarrier.guard("worldboss:ascensionlib", () -> com.cobbleraids.raid.AscensionLibArming.settleVictory(
                    "worldboss:" + worldBossId, "world_boss", damage, damage.keySet(), () -> {}));
        }
        if (!s.defeatAnnounced()) {
            announceDefeat(current, damage, total);
            if (s.kind() == WorldBossKind.METEOR) CelestialBoss.gone(current);   // counted before it was paid
            else RaidFaultBarrier.guard("worldboss:season-count", () -> {
                if (!countWin(s, damage, Set.of())) RaidLog.error("World Boss {}: the season did not take every count of this win", s.bossId());
            });
            UUID bossId = s.bossId();
            String definitionId = s.definitionId();
            for (WorldBossListener listener : LISTENERS) {
                RaidFaultBarrier.guard("worldboss:listener-defeated",
                        () -> listener.onDefeated(bossId, definitionId, damage, total));
            }
            s.markDefeatAnnounced();
        }
        s.finish(System.currentTimeMillis());
        flush(current);
        removeShowpiece(current);
        sweepLeftovers(current);
        clearBar();
        CHAIN.clear();
    }

    /** Pays the oldest payout that was set aside. Only while no boss is up, because a payout ends every running duel. */
    private static void payOwed(MinecraftServer current, WorldBossState s) {
        tryOwed = false;
        WorldBossState owed = s.owedPayout().orElse(null);
        if (owed == null) return;
        CelestialBoss.pay(current, owed, owed.pool().contributions());
        tryOwed = !owed.rewardsPaid() || s.owedPayout().isPresent();
    }

    /**
     * Pays the daily boss: everyone who dealt damage gets that boss's raid reward (renowned, so the renown payout multiplier applies) and a capture
     * attempt at it, which is the only way its affix reaches a player. The capture choice appears when the reward is claimed, as after a raid,
     * and a catch replaces that reward's Raid Points.
     *
     * <p>At most once: the paid flag is saved before anything is queued. Duels still running are ended first, so no reward screen opens over a
     * battle; their hits could no longer count anyway.
     */
    private static void payDaily(MinecraftServer current, WorldBossState s, Map<UUID, Float> damage) {
        Map<UUID, Float> fighters = new LinkedHashMap<>();
        damage.forEach((id, amount) -> {
            if (amount != null && amount > 0f) fighters.put(id, amount);
        });
        s.markRewardsPaid();
        flush(current);
        abortDuels();
        CHAIN.clear();
        ResourceLocation definitionId = ResourceLocation.tryParse(s.definitionId());
        RaidDefinition definition = definitionId == null ? null : RaidDefinitionRegistry.get(definitionId);
        if (definition == null || fighters.isEmpty()) {
            RaidLog.warn("Daily World Boss {} defeated, but nothing was paid: {}", s.bossId(),
                    definition == null ? "definition " + s.definitionId() + " is not loaded" : "nobody dealt damage");
            return;
        }
        Optional<RaidRenown> renown = s.renown();
        Optional<RenownAffix> affix = s.affix();
        int level = definition.level() + (renown.isPresent() ? CobbleRaidsConfigManager.get().renown().levelBonus() : 0);
        boolean[] capture = { false };
        // Queued before the reward: the capture choice is shown when that reward is claimed, so it has to be waiting by then.
        RaidFaultBarrier.guard("worldboss:daily-capture", () -> capture[0] = RaidCaptureSessionService.offer(current, definition,
                definition.species(), null, Math.min(100, level), false, affix.map(RenownAffix::id).orElse(null), s.bossId(),
                new LinkedHashSet<>(fighters.keySet())));
        Map<UUID, List<com.cobbleraids.reward.RewardExtra>> coins = renownCoins(fighters, definition);
        RaidFaultBarrier.guard("worldboss:daily-reward", () -> RaidRewardService.grant(new RaidRewardEligibility(s.bossId(), definition.id(),
                RaidOutcome.VICTORY, fighters, new LinkedHashSet<>(fighters.keySet()), fightTicks(s),
                renown.map(RaidRenown::title).orElse(""), renown.map(r -> r.boon().encode()).orElse(""),
                DAILY_TABLES, coins, false), current));
        for (UUID playerId : fighters.keySet()) {
            ServerPlayer online = current.getPlayerList().getPlayer(playerId);
            if (online == null) continue;
            String catchLine = !capture[0] ? "" : affix.map(found -> " Claim it for your chance to catch the boss, and its affix "
                    + found.displayName() + ".").orElse(" Claim it for your chance to catch the boss.");
            say(online, "Your reward for the daily boss is ready, with a Renown Coin." + catchLine
                    + " Press coins into your Coin Album (/cobbleraids album) or spend them at the Renown Vendor.", ChatFormatting.GREEN);
        }
        RaidLog.info("Daily World Boss {} defeated: {} player(s) given a {} reward{}", s.bossId(), fighters.size(), definition.id(),
                capture[0] ? " and a capture attempt" + affix.map(found -> " (affix " + found.id() + ")").orElse("") : "");
    }

    /**
     * Pays the ordinary raid reward for a boss every fighter shares (the celestial boss): marks the fight paid first, ends the open duels, then
     * grants. {@code starters} are paid as after a starter raid. @return the definition that was paid, or null when nothing could be (no fighters, or its definition is not loaded)
     */
    public static RaidDefinition grantSharedReward(MinecraftServer current, WorldBossState s, Map<UUID, Float> fighters, Set<UUID> starters) {
        s.markRewardsPaid();
        if (s != state) state.owedPaid();   // one that was set aside: off the list in the same save, before anything is given
        flush(current);
        abortDuels();
        CHAIN.clear();
        ResourceLocation definitionId = ResourceLocation.tryParse(s.definitionId());
        RaidDefinition definition = definitionId == null ? null : RaidDefinitionRegistry.get(definitionId);
        if (definition == null || fighters.isEmpty()) return null;
        RaidFaultBarrier.guard("worldboss:meteor-reward", () -> RaidRewardService.grant(new RaidRewardEligibility(s.bossId(), definition.id(),
                RaidOutcome.VICTORY, fighters, new LinkedHashSet<>(fighters.keySet()), fightTicks(s), "", "", WORLD_BOSS_TABLES,
                new LinkedHashMap<>(), false, starters),
                current));
        return definition;
    }

    /** The loot tier the Daily Boss's claims roll (validation/economy/build_tables.py REWARD_TIERS). */
    static final String DAILY_TABLES = "daily";
    /** The loot tier an event World Boss's claims roll. */
    static final String WORLD_BOSS_TABLES = "world_boss";

    /** Renown Coins for each fighter: everyone gets one of the boss's species, the top three by damage get two (owner, 2026-11-27). */
    static Map<UUID, List<com.cobbleraids.reward.RewardExtra>> renownCoins(Map<UUID, Float> fighters, RaidDefinition definition) {
        Map<UUID, List<com.cobbleraids.reward.RewardExtra>> out = new LinkedHashMap<>();
        Set<UUID> top = WorldBossRules.topDamage(fighters, 3);
        String tier = definition.rarityTier().serializedName();
        for (UUID id : fighters.keySet()) {
            out.put(id, List.of(com.cobbleraids.reward.RewardExtra.coins(definition.species(), tier, top.contains(id) ? 2 : 1)));
        }
        return out;
    }

    /** An event World Boss's loot: its own tier's tables (no Raid Points: it pays those itself) and this event's seasonal rolls. */
    private static void payWorldBossLoot(MinecraftServer current, WorldBossState s, WorldBossConfig config, Map<UUID, Float> damage,
                                         Set<UUID> paid) {
        if (paid.isEmpty()) return;
        ResourceLocation definitionId = ResourceLocation.tryParse(s.definitionId());
        if (definitionId == null || RaidDefinitionRegistry.get(definitionId) == null) return;
        Map<UUID, Float> contribution = new LinkedHashMap<>();
        Map<UUID, List<com.cobbleraids.reward.RewardExtra>> seasonal = new LinkedHashMap<>();
        for (UUID id : paid) {
            contribution.put(id, damage.getOrDefault(id, 0f));
            List<com.cobbleraids.reward.RewardExtra> rolled = WorldBossRules.rollSeasonal(config.seasonal(), ThreadLocalRandom.current());
            if (!rolled.isEmpty()) seasonal.put(id, rolled);
        }
        RaidRewardService.grant(new RaidRewardEligibility(s.bossId(), definitionId, RaidOutcome.VICTORY, contribution,
                new LinkedHashSet<>(paid), fightTicks(s), "", "", WORLD_BOSS_TABLES, seasonal, true), current);
        for (UUID id : paid) {
            ServerPlayer online = current.getPlayerList().getPlayer(id);
            if (online != null) say(online, "Your World Boss reward is ready to claim.", ChatFormatting.GREEN);
        }
    }

    private static void announceDefeat(MinecraftServer current, Map<UUID, Float> damage, float total) {
        List<Map.Entry<UUID, Float>> top = new ArrayList<>(damage.entrySet());
        top.sort(Map.Entry.<UUID, Float>comparingByValue(Comparator.reverseOrder()));
        StringBuilder names = new StringBuilder();
        for (int i = 0; i < Math.min(3, top.size()); i++) {
            ServerPlayer player = current.getPlayerList().getPlayer(top.get(i).getKey());
            if (player == null) continue;
            if (!names.isEmpty()) names.append(", ");
            names.append(player.getGameProfile().getName());
        }
        var message = Component.literal("[World Boss] ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal("The World Boss has fallen! ").withStyle(ChatFormatting.GREEN));
        if (!names.isEmpty()) {
            message.append(Component.literal("Top fighters online: " + names + ".").withStyle(ChatFormatting.YELLOW));
        }
        broadcast(current, message);
    }

    // ---- state, spawning, announcements ----

    private static void flush(MinecraftServer current) {
        WorldBossState s = state;
        if (s == null) return;
        try {
            s.flush(current);
            stateDirty = false;
        } catch (java.io.IOException ex) {
            RaidLog.error("Could not save the World Boss state", ex);
        }
    }

    private static void spawnShowpiece(MinecraftServer current) {
        spawnShowpiece(current, false);
    }

    /** The boss standing in the world, or null while it is not there. */
    public static Entity showpiece(MinecraftServer current, WorldBossState s) {
        ResourceLocation id = ResourceLocation.tryParse(s.dimension());
        ServerLevel level = id == null || showpieceId == null ? null : current.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        return level == null ? null : level.getEntity(showpieceId);
    }

    /** @param first the boss's first spawn, the only one that may draw a renown; a respawn after a restart only rebuilds the saved one */
    public static void spawnShowpiece(MinecraftServer current, boolean first) {
        WorldBossState s = state;
        ResourceLocation definitionId = ResourceLocation.tryParse(s.definitionId());
        RaidDefinition definition = definitionId == null ? null : RaidDefinitionRegistry.get(definitionId);
        ResourceLocation dimensionId = ResourceLocation.tryParse(s.dimension());
        ServerLevel level = dimensionId == null ? null
                : current.getLevel(ResourceKey.create(Registries.DIMENSION, dimensionId));
        if (definition == null || level == null) return;
        // The chunk may not be loaded after a restart; spawning there needs it.
        level.getChunk(SectionPos.blockToSectionCoord((int) s.x()), SectionPos.blockToSectionCoord((int) s.z()),
                ChunkStatus.FULL, true);
        PokemonEntity boss;
        boolean daily = s.kind() == WorldBossKind.DAILY;
        RaidRenown stored = s.renown().orElse(null);
        Vec3 at = new Vec3(s.x(), s.y(), s.z());
        spawningShowpiece = true;
        try {
            // The daily boss draws its renown once, on this first spawn, and a restart rebuilds the same title, boon and affix from the state.
            java.util.function.Supplier<PokemonEntity> spawn = () -> RaidBossSpawner.spawnAt(level, at, definition,
                    daily && first ? RenownRequest.FORCE : RenownRequest.NONE);
            boss = daily && stored != null ? RaidBossSpawner.withRenown(stored, s.affix().orElse(null), spawn) : spawn.get();
        } finally {
            spawningShowpiece = false;
        }
        if (daily && first && stored == null) {
            RaidRenownMarker.read(boss).ifPresent(rolled -> {
                s.setRenown(rolled, RenownAffixData.read(boss.getPokemon()).orElse(null), renownMultiplier(rolled));
                stateDirty = true;
            });
        }
        boss.addTag(SHOWPIECE_TAG);
        boss.getPokemon().setScaleModifier(WorldBossConfigManager.get().bossScale());
        showpieceId = boss.getUUID();
    }

    /**
     * Removes a standing boss this server no longer owns when its chunk loads. The startup sweep in RaidSpawnScheduler only sees entities in chunks
     * that are loaded at that moment, and a boss is saved with its chunk, so one whose event ended (or whose server stopped) while nobody was near it
     * would otherwise reappear later beside the new boss. The live boss keeps its own id and is left alone.
     */
    public static void onEntityLoaded(Entity entity, ServerLevel level) {
        if (spawningShowpiece || !(entity instanceof PokemonEntity pokemon) || !pokemon.getTags().contains(SHOWPIECE_TAG)) return;
        if (isShowpiece(pokemon)) return;
        RaidLog.info("Removed a World Boss left over from an earlier event ({} in {})", pokemon.getUUID(), level.dimension().location());
        com.cobbleraids.spawn.RaidDeferredDiscard.discardSoon(pokemon, level,
                candidate -> candidate instanceof PokemonEntity boss && boss.getTags().contains(SHOWPIECE_TAG)
                        && !isShowpiece(boss) && !boss.isBattling());
    }

    /** Applies the current visual settings (the boss's size) to the standing boss; the wall reads them on every pass anyway. */
    public static void refreshVisuals(MinecraftServer current) {
        UUID id = showpieceId;
        if (id == null) return;
        float scale = WorldBossConfigManager.get().bossScale();
        for (ServerLevel level : current.getAllLevels()) {
            if (level.getEntity(id) instanceof PokemonEntity boss && !boss.isRemoved()) boss.getPokemon().setScaleModifier(scale);
        }
    }

    private static void removeShowpiece(MinecraftServer current) {
        UUID id = showpieceId;
        showpieceId = null;
        if (id == null) return;
        for (ServerLevel level : current.getAllLevels()) {
            Entity entity = level.getEntity(id);
            if (entity != null && !entity.isRemoved()) entity.discard();
        }
    }

    /** How far from the boss's spot (blocks, each way) a raid boss counts as a leftover of it. */
    private static final double LEFTOVER_RADIUS = 6.0;

    /**
     * Removes every raid boss standing within {@link #LEFTOVER_RADIUS} of where the last World Boss stood, loading the chunks there if need be.
     * {@link #removeShowpiece} only knows the one it is tracking; a copy from an earlier build (before the showpiece had a tag), a showpiece a
     * restart duplicated, or one whose chunk was unloaded when the event ended is invisible to it, and would stay through every restart.
     * Bosses elsewhere are not touched, so ordinary raids are safe.
     *
     * @return how many were removed
     */
    private static int sweepLeftovers(MinecraftServer current) {
        WorldBossState s = state;
        if (s == null || s.definitionId().isEmpty()) return 0;   // no World Boss ever started here
        ResourceLocation dimensionId = ResourceLocation.tryParse(s.dimension());
        ServerLevel level = dimensionId == null ? null
                : current.getLevel(ResourceKey.create(Registries.DIMENSION, dimensionId));
        if (level == null) return 0;
        int chunkX = SectionPos.blockToSectionCoord((int) s.x());
        int chunkZ = SectionPos.blockToSectionCoord((int) s.z());
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) level.getChunk(chunkX + dx, chunkZ + dz, ChunkStatus.FULL, true);
        }
        var area = new net.minecraft.world.phys.AABB(s.x() - LEFTOVER_RADIUS, level.getMinBuildHeight(), s.z() - LEFTOVER_RADIUS,
                s.x() + LEFTOVER_RADIUS, level.getMaxBuildHeight(), s.z() + LEFTOVER_RADIUS);
        int removed = 0;
        for (PokemonEntity boss : level.getEntitiesOfClass(PokemonEntity.class, area, com.cobbleraids.spawn.RaidBossEntityMarker::isRaidBoss)) {
            boss.discard();
            removed++;
        }
        if (removed > 0) RaidLog.info("Swept {} leftover boss(es) at the World Boss spot ({}, {}, {})", removed,
                Math.round(s.x()), Math.round(s.y()), Math.round(s.z()));
        return removed;
    }

    /**
     * Hides a duel's private copy so only the showpiece is drawn. It has to be a real Invisibility effect: a living entity with no such effect
     * resets its own invisible flag every tick (LivingEntity.updateInvisibilityStatus), so {@code setInvisible(true)} lasts a single tick. The
     * effect is infinite, with no particles and no icon, and ends with the copy.
     */
    /**
     * Puts the hidden look back on a duel copy after Cobblemon wipes its effects. Called from RaidBossAttributeResetMixin, which runs on the
     * entity's first tick and whenever its level changes, and removeAllEffects() there takes the Invisibility with it.
     */
    public static void restoreDuelLook(PokemonEntity boss) {
        // Duel copies are always hidden, a duel raid's (balance phase 3) and a World Boss's alike: players see only the boss they walked up to.
        // The big boss itself is not owned by either, so it is never hidden here.
        if (com.cobbleraids.spawn.RaidBossEntityMarker.isOwnedBy(boss, com.cobbleraids.duel.RaidDuelService.OWNER)
                || com.cobbleraids.spawn.RaidBossEntityMarker.isOwnedBy(boss, OWNER)) {
            hideDuelBoss(boss);
        }
    }

    public static void hideDuelBoss(PokemonEntity boss) {
        boss.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.INVISIBILITY,
                net.minecraft.world.effect.MobEffectInstance.INFINITE_DURATION, 0, false, false, false));
    }

    private static void abortDuels() {
        for (Duel duel : List.copyOf(DUELS.values())) EncounterService.abort(duel.encounterId());
        DUELS.clear();
        DUEL_PLAYER.clear();
        DAILY_SEEN.clear();
        PLACES.clear();
        dailyPresentLogged = -1;
    }

    private static ServerPlayer randomPlayerIn(ServerLevel level) {
        List<ServerPlayer> players = level.players().stream().filter(p -> !p.isSpectator()).toList();
        return players.isEmpty() ? null : players.get(ThreadLocalRandom.current().nextInt(players.size()));
    }

    private static BlockPos findLand(ServerLevel level, BlockPos center, WorldBossConfig config) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double min = config.spawnMinDistance();
        double max = config.spawnMaxDistance();
        for (int attempt = 0; attempt < config.spawnAttempts(); attempt++) {
            double angle = random.nextDouble(0.0, Math.PI * 2.0);
            double radius = min >= max ? max : Math.sqrt(random.nextDouble(min * min, max * max));
            int x = center.getX() + (int) Math.round(Math.cos(angle) * radius);
            int z = center.getZ() + (int) Math.round(Math.sin(angle) * radius);
            if (!level.getWorldBorder().isWithinBounds(new BlockPos(x, level.getSeaLevel(), z))) continue;
            // Loads (and if needed generates) the chunk: the boss is placed far from every player.
            level.getChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z),
                    ChunkStatus.FULL, true);
            BlockPos candidate = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (!isSimpleSurface(level, candidate)) continue;
            // A boss inside a land claim cannot be fought by players the claim does not trust.
            if (LandClaimGuard.blocks(level, candidate, CobbleRaidsConfigManager.get().landClaims())) continue;
            return candidate;
        }
        return null;
    }

    private static boolean isSimpleSurface(ServerLevel level, BlockPos pos) {
        BlockPos below = pos.below();
        BlockPos above = pos.above();
        var ground = level.getBlockState(below);
        if (ground.isAir() || ground.getCollisionShape(level, below).isEmpty()) return false;
        if (!ground.getFluidState().isEmpty()) return false;
        var feet = level.getBlockState(pos);
        var head = level.getBlockState(above);
        if (!feet.getFluidState().isEmpty() || !head.getFluidState().isEmpty()) return false;
        return feet.getCollisionShape(level, pos).isEmpty() && head.getCollisionShape(level, above).isEmpty();
    }

    private static void announceStart(MinecraftServer current, RaidDefinition definition, ServerLevel level, BlockPos spot, boolean arena,
                                      WorldBossState s) {
        var species = definition.species();
        if (s.kind() == WorldBossKind.METEOR) {
            CelestialBoss.announce(current, definition, level, spot, arena, s);
            return;
        }
        boolean daily = s.kind() == WorldBossKind.DAILY;
        Optional<RaidRenown> renown = daily ? s.renown() : Optional.empty();
        var message = daily ? dailyPrefix() : Component.literal("[World Boss] ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        if (renown.isPresent()) {
            message.append(Component.literal(renown.get().title()).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD))
                    .append(Component.literal(", a renowned ").withStyle(ChatFormatting.YELLOW))
                    .append(Component.literal(speciesName(species)).withStyle(ChatFormatting.LIGHT_PURPLE));
        } else {
            message.append(Component.literal(daily ? "The daily boss, " : "A World Boss, ").withStyle(ChatFormatting.YELLOW))
                    .append(Component.literal(speciesName(species)).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        if (arena) {
            message.append(Component.literal(", has appeared in the arena! Right-click it to duel, together we bring it down.")
                    .withStyle(ChatFormatting.YELLOW));
        } else {
            message.append(Component.literal(", has appeared! Near X " + WorldBossRules.coordinateHint(spot.getX())
                            + ", Z " + WorldBossRules.coordinateHint(spot.getZ()) + " ("
                            + level.dimension().location().getPath() + "). Right-click it to duel, together we bring it down.")
                    .withStyle(ChatFormatting.YELLOW));
        }
        int countdown = WorldBossConfigManager.get().joinCountdownSeconds();
        if (countdown > 0) {
            message.append(Component.literal(" The fight opens in " + countdown + " s: join now and everyone goes in together.")
                    .withStyle(ChatFormatting.GREEN));
        }
        if (daily) {
            int cap = WorldBossConfigManager.get().daily().maxPlayers();
            if (cap > 0) message.append(Component.literal(" Up to " + cap + " players.").withStyle(ChatFormatting.YELLOW));
            s.affix().ifPresent(found -> message
                    .append(Component.literal(" Affix: ").withStyle(ChatFormatting.YELLOW))
                    .append(Component.literal(found.displayName()).withStyle(style -> style
                            .withColor(ChatFormatting.LIGHT_PURPLE)
                            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(found.description()
                                    + "\nEveryone who deals damage gets a chance to catch it, and a caught one keeps its affix."))))));
        }
        if (arena) {
            // The way there on a line of its own, last, so it is the one thing a player cannot miss in a long announcement.
            message.append(Component.literal("\n» ").withStyle(ChatFormatting.DARK_AQUA))
                    .append(Component.literal("[Teleport to the " + (daily ? "daily boss" : "World Boss") + "]")
                            .withStyle(Style.EMPTY.withColor(ChatFormatting.AQUA).withBold(true)
                                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/cobbleraids worldboss warp"))
                                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                                            Component.literal("Teleports you to the arena. /cobbleraids worldboss return takes you back.")))))
                    .append(Component.literal("  or type /cobbleraids worldboss warp").withStyle(ChatFormatting.GRAY));
        }
        broadcast(current, message);
    }

    // ---- the arena: choosing the marker, warping in and back ----

    /** The marker the boss starts at, or why there is none. A null pick means "no markers placed": use the open-world placement. */
    private record ArenaPick(ServerLevel level, BlockPos pos, String problem) {}

    private static ArenaPick pickArena(MinecraftServer current) {
        List<ArenaMarkers.Spot> spots = new ArrayList<>(ArenaMarkers.get(current).list(ArenaMarkers.Kind.SPAWN));
        if (spots.isEmpty()) return null;
        java.util.Collections.shuffle(spots);
        for (ArenaMarkers.Spot spot : spots) {
            ResourceLocation id = ResourceLocation.tryParse(spot.dimension());
            ServerLevel level = id == null ? null : current.getLevel(ResourceKey.create(Registries.DIMENSION, id));
            if (level != null) return new ArenaPick(level, spot.pos(), null);
        }
        return new ArenaPick(null, null, "the arena's spawn markers are in a dimension that is not loaded (" + spots.get(0).dimension() + ")");
    }

    /** Where a player was before warping in, so {@link #returnHome} can send them back. Server thread only; lost on restart, except a star
     * ride's, which {@link WorldBossState#waysBack} keeps too. */
    private record Origin(ResourceKey<net.minecraft.world.level.Level> dimension, double x, double y, double z, float yaw, float pitch, long savedAt) {}

    private static final Map<UUID, Origin> RETURN_TO = new HashMap<>();

    /** Teleports the player into the arena. Returns null on success, else why not. */
    public static String warp(ServerPlayer player) {
        WorldBossConfig config = WorldBossConfigManager.get();
        WorldBossState s = state;
        if (s == null || !s.active() || s.pool() == null) return "There is no World Boss right now.";
        if (!s.arena()) return seasonRules(s) ? StarRide.ride(player) : "This World Boss is not in an arena; walk to it.";
        if (s.pool().isDefeated() || s.pool().current() <= 0f) return "The World Boss has already fallen.";
        if (!player.isAlive() || player.isSpectator()) return "You cannot warp right now.";
        if (DUELS.containsKey(player.getUUID())) return "You are in a duel.";
        if (Cobblemon.INSTANCE.getBattleRegistry().getBattleByParticipatingPlayer(player) != null) return "Finish your current battle first.";
        if (inRange(player, s, config)) return "You are already in the arena.";
        ResourceLocation dimensionId = ResourceLocation.tryParse(s.dimension());
        ServerLevel level = dimensionId == null || server == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, dimensionId));
        if (level == null) return "The arena's dimension is not loaded.";
        BlockPos boss = BlockPos.containing(s.x(), s.y(), s.z());
        BlockPos target = arenaEntrance(level, boss);
        if (target == null) return "No safe place to arrive was found in the arena. Tell an administrator.";
        saveOrigin(player);
        double dx = boss.getX() - target.getX(), dz = boss.getZ() - target.getZ();
        float yaw = (float) (Math.toDegrees(Math.atan2(-dx, dz)));
        player.teleportTo(level, target.getX() + 0.5, target.getY(), target.getZ() + 0.5, yaw, 0f);
        say(player, "You are in the arena. Right-click the boss to duel. /cobbleraids worldboss return takes you back.", ChatFormatting.LIGHT_PURPLE);
        return null;
    }

    /** Remembers where the player is now, for {@link #returnHome}. */
    static void saveOrigin(ServerPlayer player) {
        long now = System.currentTimeMillis();
        RETURN_TO.values().removeIf(old -> WorldBossRules.originExpired(old.savedAt(), now));   // stale origins are forgotten, not kept forever
        RETURN_TO.put(player.getUUID(), new Origin(player.level().dimension(), player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot(), now));
        if (state == null) return;
        state.setWayBack(player.getUUID(), !seasonRules(state) ? null : new WayBack(player.level().dimension().location().toString(),
                player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot(), now), now);
        stateDirty = true;
    }

    /** The way back a star ride saved, for after a restart; null when there is none. */
    private static Origin savedOrigin(UUID player) {
        WayBack way = state == null ? null : state.waysBack().get(player);
        ResourceLocation id = way == null ? null : ResourceLocation.tryParse(way.dimension());
        return id == null ? null : new Origin(ResourceKey.create(Registries.DIMENSION, id), way.x(), way.y(), way.z(), way.yaw(), way.pitch(), way.savedAt());
    }

    /** An entrance marker in the boss's dimension if any is placed, otherwise the nearest standable spot on a ring round the boss. */
    private static BlockPos arenaEntrance(ServerLevel level, BlockPos boss) {
        String dimension = level.dimension().location().toString();
        List<BlockPos> entrances = new ArrayList<>();
        for (ArenaMarkers.Spot spot : ArenaMarkers.get(level.getServer()).list(ArenaMarkers.Kind.ENTRANCE)) {
            if (spot.dimension().equals(dimension)) entrances.add(spot.pos());
        }
        if (!entrances.isEmpty()) return entrances.get(ThreadLocalRandom.current().nextInt(entrances.size()));
        return ArenaSpot.near(boss, new int[] {14, 18, 22, 10}, 6,
                pos -> level.getBlockState(pos).isSolid(), pos -> level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()).orElse(null);
    }

    /** Sends a player who warped in back to where they were (or to the world spawn if that is unknown). Returns null on success. */
    public static String returnHome(ServerPlayer player) {
        if (server == null) return "The server is not ready.";
        if (!player.isAlive() || player.isSpectator()) return "You cannot do that right now.";
        if (DUELS.containsKey(player.getUUID())) return "Finish your duel first.";
        if (Cobblemon.INSTANCE.getBattleRegistry().getBattleByParticipatingPlayer(player) != null
                || com.cobbleraids.duel.RaidDuelService.isInRaid(player.getUUID())) return "Finish your current battle first.";
        // Not a way out of a tower, an island or a dungeon. The way back is kept for afterwards. An arena may stand in such a world.
        if (StarRide.inRun(player) && (state == null || !state.arena()
                || !state.dimension().equals(player.level().dimension().location().toString()))) return "Finish or leave this run first.";
        Origin origin = RETURN_TO.remove(player.getUUID());
        if (origin == null) origin = savedOrigin(player.getUUID());
        if (origin != null && WorldBossRules.originExpired(origin.savedAt(), System.currentTimeMillis())) origin = null;
        // Not a spawn teleport for anyone who asks: with no live origin it only helps a player stranded in the arena (a restart forgets the arena's origins).
        WorldBossState arenaState = state;
        boolean inArenaZone = arenaState != null && arenaState.arena() && inRange(player, arenaState, WorldBossConfigManager.get());
        // A star ride goes back too, once, also when where it started is not known or its world is gone: then it leads to the world spawn.
        boolean rider = arenaState != null && seasonRules(arenaState) && arenaState.fighters().mayGoBack(player.getUUID());
        boolean strandedRider = rider && inRange(player, arenaState, WorldBossConfigManager.get());
        if (!WorldBossRules.mayReturn(origin != null, inArenaZone || strandedRider)) {
            return arenaState != null && seasonRules(arenaState) ? "You have no star ride to take back from here."
                    : "You have not warped to the arena, so there is nowhere to return to.";
        }
        if (arenaState != null && arenaState.waysBack().containsKey(player.getUUID())) {   // used now, so once also across a restart
            arenaState.setWayBack(player.getUUID(), null, System.currentTimeMillis());
            stateDirty = true;
        }
        if (rider) {
            arenaState.fighters().returned(player.getUUID());
            arenaState.touch();
        }
        ServerLevel level = origin == null ? null : server.getLevel(origin.dimension());
        Vec3 spot = level == null ? null : StarRide.wayBackSpot(player, level, new Vec3(origin.x(), origin.y(), origin.z())).orElse(null);
        player.stopRiding();
        if (spot == null) {
            if (level != null) say(player, "The place you came from is not safe any more, so you are at the world spawn.", ChatFormatting.YELLOW);
            ServerLevel overworld = server.overworld();
            BlockPos spawn = overworld.getSharedSpawnPos();
            player.teleportTo(overworld, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, player.getYRot(), 0f);
            player.resetFallDistance();
            return null;
        }
        player.teleportTo(level, spot.x, spot.y, spot.z, origin.yaw(), origin.pitch());
        player.resetFallDistance();
        return null;
    }

    /** The boss as players read it: its species ("Phantump"), not the raid definition id, which for a skin is "worldboss_halloween_phantump". */
    private static String bossName(WorldBossState s) {
        ResourceLocation id = ResourceLocation.parse(s.definitionId());
        RaidDefinition definition = RaidDefinitionRegistry.get(id);
        String species = speciesName(definition != null ? definition.species() : id);
        if (s.kind() == WorldBossKind.METEOR) return CelestialBoss.name(species);
        return s.renown().map(renown -> renown.title() + " (" + species + ")").orElse(species);
    }

    public static String speciesName(ResourceLocation species) {
        String path = species.getPath();
        return path.isEmpty() ? path : Character.toUpperCase(path.charAt(0)) + path.substring(1);
    }

    /** To everybody; during a finale show only to those who take part in this boss, so that one from before the doors does not talk into it. */
    public static void broadcast(MinecraftServer current, Component message) {
        WorldBossState s = state;
        boolean quiet = FinaleFights.quiet();
        for (ServerPlayer player : current.getPlayerList().getPlayers()) {
            if (!WorldBossRules.hears(player.getUUID(), quiet, s == null ? Set.of() : s.participants(),
                    s == null || s.pool() == null ? Set.of() : s.pool().contributions().keySet())) continue;
            if (!RaidSpawnAnnouncementService.isMuted(player)) player.sendSystemMessage(message);
        }
    }

    public static void say(ServerPlayer player, String text, ChatFormatting color) {
        player.sendSystemMessage(Component.literal("[World Boss] ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(text).withStyle(color)));
    }

    // ---- the zone wall ----

    /**
     * Draws the edge of the zone as a wall of soul particles for each player near it, and says once when a player crosses it. The wall is the
     * circle {@link WorldBossConfig#radius} blocks round the boss, the same test a duel needs, so walking through it is walking into range.
     * Particles go only to the player who is near the wall (one packet per column), alternating two kinds so a pass stays cheap.
     */
    private static void drawBorder(MinecraftServer current, WorldBossState s, WorldBossConfig config) {
        ResourceLocation dimensionId = ResourceLocation.tryParse(s.dimension());
        if (dimensionId == null) return;
        boolean flame = (tickCounter / BORDER_TICKS) % 2 == 0;
        Set<UUID> online = new HashSet<>();
        for (ServerPlayer player : current.getPlayerList().getPlayers()) {
            online.add(player.getUUID());
            if (!player.level().dimension().location().equals(dimensionId)) {
                LAST_INSIDE.remove(player.getUUID());
                continue;
            }
            double px = player.getX();
            double pz = player.getZ();
            var columns = WorldBossBorder.columns(s.x(), s.z(), WorldBossRules.zoneRadius(s, config), px, pz, config.borderViewDistance(), BORDER_SPACING);
            boolean inside = WorldBossBorder.inside(s.x(), s.z(), WorldBossRules.zoneRadius(s, config), px, pz);
            Boolean was = LAST_INSIDE.put(player.getUUID(), inside);
            if (was != null && was != inside) {
                if (s.kind() == WorldBossKind.METEOR && inside) SeasonLink.post(player, "meteor.near");
                if (s.kind() == WorldBossKind.METEOR) MeteorEffects.crossing(player, inside);
                else if (config.dome().enabled()) WorldBossDome.ripple(player, inside);
                boolean daily = s.kind().pooled();
                String zone = s.kind() == WorldBossKind.METEOR ? "the meteor crater" : daily ? "the Daily Boss arena" : "the World Boss zone";
                player.displayClientMessage(Component.literal(inside
                        ? "You entered " + zone + ". Right-click the boss, or /cr worldboss join."
                        : "You left " + zone + ".")
                        .withStyle(inside ? (daily ? ChatFormatting.GOLD : ChatFormatting.LIGHT_PURPLE) : ChatFormatting.GRAY), true);
            }
            if (s.kind() == WorldBossKind.METEOR) continue;   // its edge is stars, drawn by the celestial boss
            if (columns.isEmpty() || !config.borderParticles() || config.dome().enabled()) continue;   // the dome replaces the particle wall
            ServerLevel level = player.serverLevel();
            double y = player.getY() + 4.0;
            // The potion swirl takes an ARGB colour whose alpha is honoured, which is what makes a translucent tint possible (dust has no alpha).
            var tint = ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, config.wallColorArgb());
            for (double[] column : columns) {
                level.sendParticles(player, tint, true, column[0], y, column[1], flame ? 4 : 3, 0.25, 7.0, 0.25, 0.0);
            }
        }
        LAST_INSIDE.keySet().retainAll(online);
    }

    // ---- the boss bar ----

    private static void ensureBar(MinecraftServer current) {
        if (bar == null) {
            // PINK with the 20-notch overlay is the slot AscensionLib's resource pack reskins (tools/bossbar_art.py): nothing else uses PINK, so
            // no other bar changes. A client without the pack just sees a vanilla pink bar with a tick every 5 percent.
            bar = new ServerBossEvent(Component.literal("World Boss"), BossEvent.BossBarColor.PINK,
                    BossEvent.BossBarOverlay.NOTCHED_20);
        }
        refreshBar(current);
    }

    private static void clearBar() {
        ServerBossEvent current = bar;
        if (current != null) current.removeAllPlayers();
        bar = null;
    }

    private static void refreshBar(MinecraftServer current) {
        ServerBossEvent event = bar;
        WorldBossState s = state;
        if (event == null || s == null || s.pool() == null) return;
        barDirty = false;
        WorldBossPool pool = s.pool();
        WorldBossConfig config = WorldBossConfigManager.get();
        BossEvent.BossBarColor colour = s.kind() == WorldBossKind.METEOR ? BossEvent.BossBarColor.PURPLE
                : s.kind() == WorldBossKind.DAILY ? BossEvent.BossBarColor.WHITE : BossEvent.BossBarColor.PINK;
        if (event.getColor() != colour) event.setColor(colour);
        event.setProgress(pool.max() <= 0f ? 0f : Math.max(0f, Math.min(1f, pool.current() / pool.max())));
        Set<UUID> fighting = new HashSet<>(DUELS.keySet());
        fighting.addAll(CHAIN.keySet());
        long minutesLeft = s.endsAtMillis() > 0L ? Math.max(0L, (s.endsAtMillis() - System.currentTimeMillis() + 59_999L) / 60_000L) : -1L;
        int gatherLeft = joinSecondsLeft(s, config);
        WorldBossBarText.Palette palette = s.kind() == WorldBossKind.METEOR ? WorldBossBarText.Palette.STARFALL
                : s.kind() == WorldBossKind.DAILY ? WorldBossBarText.Palette.RENOWN : WorldBossBarText.Palette.EVENT;
        if (gatherLeft > 0) {
            event.setName(WorldBossBarText.gathering(bossName(s), gatherLeft, GATHERED.size(), palette));
        } else {
            event.setName(WorldBossBarText.build(bossName(s), pool.current(), pool.max(),
                    percentLeft(pool), fighting.size(), minutesLeft, palette));
        }
        for (ServerPlayer player : current.getPlayerList().getPlayers()) {
            boolean show = !pool.isDefeated() && (DUELS.containsKey(player.getUUID())
                    || CHAIN.containsKey(player.getUUID()) || inRange(player, s, config));
            if (show) event.addPlayer(player);
            else event.removePlayer(player);
        }
    }

    private static int percentLeft(WorldBossPool pool) {
        if (pool == null || pool.max() <= 0f) return 0;
        return Math.round(100f * pool.current() / pool.max());
    }

    // ---- facts about a player ----

    private static boolean inRange(ServerPlayer player, WorldBossState s, WorldBossConfig config) {
        ResourceLocation dimensionId = ResourceLocation.tryParse(s.dimension());
        if (dimensionId == null || !player.level().dimension().location().equals(dimensionId)) return false;
        double dx = player.getX() - s.x();
        double dz = player.getZ() - s.z();
        double radius = WorldBossRules.zoneRadius(s, config);
        return dx * dx + dz * dz <= radius * radius;
    }

    private static int partySize(ServerPlayer player) {
        int size = 0;
        for (Pokemon ignored : Cobblemon.INSTANCE.getStorage().getParty(player)) size++;
        return size;
    }

    // ---- reads for commands ----

    /** One line per fact about the current event, for {@code /cr worldboss status}. */
    public static List<String> status() {
        WorldBossState s = state;
        List<String> lines = new ArrayList<>();
        if (s == null) {
            lines.add("The World Boss system has not started.");
            return lines;
        }
        WorldBossConfig config = WorldBossConfigManager.get();
        lines.add("Enabled: " + config.enabled() + ", window: "
                + WorldBossRules.window(config, Instant.now()).name().toLowerCase());
        lines.add("Daily boss: " + (config.dailyRenown() ? "on, " + config.daily().time() + " " + config.daily().zone()
                + ", last ran " + (s.dailyLastDay().isEmpty() ? "never" : s.dailyLastDay()) : "off"));
        if (config.dailyRenown()) {
            WorldBossConfig.Daily daily = config.daily();
            lines.add("Daily strength: duels at level " + (daily.duelLevel() > 0 ? String.valueOf(daily.duelLevel()) : "of the boss")
                    + " (+ renown); pool " + daily.winsPerPlayer() + " x " + daily.duelHealth() + " HP per player, at least "
                    + daily.minPlayers() + " players");
        }
        if (!s.active() || s.pool() == null) {
            lines.add("No World Boss is active.");
            return lines;
        }
        WorldBossPool pool = s.pool();
        long minutesLeft = Math.max(0L, (s.endsAtMillis() - System.currentTimeMillis()) / 60_000L);
        lines.add("Boss " + s.definitionId() + " (" + s.bossId() + "), " + s.kind().serializedName());
        if (s.kind() == WorldBossKind.DAILY) {
            lines.add("Renown " + s.renown().map(RaidRenown::title).orElse("none") + ", affix "
                    + s.affix().map(RenownAffix::displayName).orElse("none") + ", players " + dailyPresent(s, config, System.currentTimeMillis())
                    + " present of " + s.participants().size()
                    + (config.daily().maxPlayers() > 0 ? " / " + config.daily().maxPlayers() : ""));
        }
        if (s.kind() == WorldBossKind.METEOR) {
            lines.add("Size " + s.meteorSize() + ", players " + dailyPresent(s, config, System.currentTimeMillis()) + " present of "
                    + s.participants().size() + (maxPlayers(s, config) > 0 ? " / " + maxPlayers(s, config) : "")
                    + (seasonRules(s) ? ", season rules (own level cap, weighted hits)" : ""));
        }
        lines.add("Pool " + Math.round(pool.current()) + " / " + Math.round(pool.max()) + " ("
                + percentLeft(pool) + "% left)");
        lines.add("At about X " + Math.round(s.x()) + ", Z " + Math.round(s.z()) + " in " + s.dimension()
                + ", leaves in " + minutesLeft + " min");
        lines.add("Players who hit it: " + pool.contributions().size() + ", duelling now: " + DUELS.size()
                + ", chained: " + CHAIN.size());
        return lines;
    }

    /** A player's own damage and share, or null when there is no event. */
    public static String myShare(UUID playerId) {
        WorldBossState s = state;
        if (s == null || s.pool() == null || !s.active()) return null;
        return Math.round(s.pool().contributionOf(playerId)) + " damage ("
                + Math.round(s.pool().shareOf(playerId) * 1000f) / 10f + "% of the pool so far)";
    }
}
