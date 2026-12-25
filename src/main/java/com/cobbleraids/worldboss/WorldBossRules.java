package com.cobbleraids.worldboss;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * The World Boss decisions that need no server: the event window, who counts as active, who
 * earns the reward, and what a chained player's next step is.
 *
 * <p>Kept apart from {@link WorldBossService} so each rule is a small pure function with a test,
 * and the service only has to gather the facts (is the player in range, is the party fainted) and
 * act on the answer.
 */
public final class WorldBossRules {

    private WorldBossRules() {}

    /** Where "now" sits relative to the configured window. */
    public enum Window {
        /** No window is configured: the event only starts and stops by command. */
        MANUAL,
        BEFORE,
        OPEN,
        AFTER
    }

    public static Window window(WorldBossConfig config, Instant now) {
        if (config.windowStart().isEmpty() && config.windowEnd().isEmpty()) return Window.MANUAL;
        if (config.windowStart().isPresent() && now.isBefore(config.windowStart().get())) return Window.BEFORE;
        if (config.windowEnd().isPresent() && !now.isBefore(config.windowEnd().get())) return Window.AFTER;
        return Window.OPEN;
    }

    /** A duel is one long fight, so Toxic is not allowed to snowball: the boss burns it off after this many hurts... */
    public static final int VENOM_TICKS = 4;

    /** ...and cannot be poisoned again for this many turns. */
    public static final int VENOM_IMMUNE_TURNS = 3;

    /** Seconds to wait between two chained duels. Fainted parties wait longer. */
    public static int breatherSeconds(WorldBossConfig config, boolean everyPokemonFainted) {
        return everyPokemonFainted ? config.allFaintedBreatherSeconds() : config.breatherSeconds();
    }

    /**
     * How many players started a duel recently enough to count towards the pool's size.
     *
     * @param lastDuelStartMillis when each player last started a duel, in the same clock as {@code nowMillis}
     */
    public static int activePlayers(Map<UUID, Long> lastDuelStartMillis, long nowMillis, long windowMillis) {
        int active = 0;
        for (long started : lastDuelStartMillis.values()) {
            if (nowMillis - started <= windowMillis) active++;
        }
        return active;
    }

    /**
     * How many of the daily boss's players are still taking part: those last seen (online and in the zone, in a duel, or between chained
     * duels) no longer than {@code graceMillis} ago. The grace covers a trip to heal and a reconnect.
     */
    public static int present(Set<UUID> participants, Map<UUID, Long> lastSeenMillis, long nowMillis, long graceMillis) {
        int present = 0;
        for (UUID player : participants) {
            Long seen = lastSeenMillis.get(player);
            if (seen != null && nowMillis - seen <= graceMillis) present++;
        }
        return present;
    }

    /**
     * Whether a player may take part in a boss that admits at most {@code max} players: always for someone already counted, otherwise only while a
     * place is free. A place is taken at the first join and kept, so leaving to heal never costs it ({@link FighterPlaces} frees a meteor's). {@code max} of 0 or less
     * means no cap (the event bosses).
     */
    public static boolean hasRoom(java.util.Set<UUID> participants, UUID player, int max) {
        return max <= 0 || participants.contains(player) || participants.size() < max;
    }

    /**
     * True when a player dealt damage and at least {@code minOfAverage} (0 to 1) of the average damage per player who dealt any. Relative to the
     * average, not to the pool: a fixed share of the pool would pay nobody once enough players split it evenly, and the event has no player cap.
     */
    public static boolean qualifies(float damage, float average, float minOfAverage) {
        return damage > 0f && damage >= average * minOfAverage;
    }

    /** Mods whose worlds are runs that a player leaves by their own way out: towers, Charter islands, dungeon dives (Fantasy names temporary worlds itself). */
    private static final java.util.Set<String> RUN_WORLDS = java.util.Set.of("cobbletowers", "ascensionlib", "fantasy");

    /** Whether a world of this namespace is a run, which neither the star ride nor {@code return} leads out of. */
    public static boolean runWorld(String namespace) { return RUN_WORLDS.contains(namespace); }

    /** How long a warp's saved origin stays good: long enough for any fight, short enough that it is not a standing teleport. */
    public static final long ORIGIN_TTL_MILLIS = 6L * 60 * 60 * 1000;

    /** Whether an origin saved at {@code savedAtMillis} has gone stale. */
    public static boolean originExpired(long savedAtMillis, long nowMillis) {
        return nowMillis - savedAtMillis > ORIGIN_TTL_MILLIS;
    }

    /**
     * Whether {@code /worldboss return} may send a player home, and where: back to the origin their warp saved, or, with none (a restart forgets
     * them), to world spawn but only if they are standing in the arena zone. Anywhere else the command is not a way to move at all.
     */
    public static boolean mayReturn(boolean hasLiveOrigin, boolean inArenaZone) {
        return hasLiveOrigin || inArenaZone;
    }

    /** Whether a player already paid {@code paidToday} times today may be paid again; a cap of 0 or less means no cap. */
    public static boolean mayBePaid(int paidToday, int maxPerDay) {
        return maxPerDay <= 0 || paidToday < maxPerDay;
    }

    /** The average damage per player who dealt any; 0 when nobody did. */
    public static float averageDamage(Map<UUID, Float> damage) {
        double total = 0;
        int dealers = 0;
        for (float value : damage.values()) {
            if (value > 0f && Float.isFinite(value)) {
                total += value;
                dealers++;
            }
        }
        return dealers == 0 ? 0f : (float) (total / dealers);
    }

    /** What a chained player's next step is. */
    public enum Step {
        /** Start the next duel now. */
        START,
        /** Keep waiting: the breather is not over. */
        WAIT,
        /** The pool is empty or the event is over: the chain ends for good. */
        FINISHED,
        /** The player cannot fight right now; the chain pauses until they ask to resume. */
        PAUSE_OFFLINE,
        PAUSE_OUT_OF_RANGE,
        PAUSE_BUSY,
        PAUSE_NO_POKEMON,
        PAUSE_OPTED_OUT
    }

    /**
     * Decides a chained player's next step. The order is deliberate: the end of the event beats
     * everything, and a player who has walked away or is busy is told so straight away rather than
     * after the wait. The breather comes before the Pokemon check (see below).
     */
    public static Step nextStep(boolean eventOver, boolean optedOut, boolean online, boolean inRange,
                                boolean busyInBattle, boolean hasFightingPokemon, boolean breatherElapsed) {
        if (eventOver) return Step.FINISHED;
        if (optedOut) return Step.PAUSE_OPTED_OUT;
        if (!online) return Step.PAUSE_OFFLINE;
        if (!inRange) return Step.PAUSE_OUT_OF_RANGE;
        if (busyInBattle) return Step.PAUSE_BUSY;
        // Before the Pokemon check on purpose: a fully fainted party is given its longer breather
        // to heal or revive, and is only told it cannot fight once that time has run out.
        if (!breatherElapsed) return Step.WAIT;
        if (!hasFightingPokemon) return Step.PAUSE_NO_POKEMON;
        return Step.START;
    }

    /**
     * Whether the next World Boss should start by itself: the system is on, the window is open
     * (a window-less config only ever starts by command), {@code spawn.auto_start} is on (off means only a command or another mod's
     * {@code CobbleRaidsWorldBoss.start} call starts one), nothing is active, and the gap since the
     * last one has passed.
     */
    public static boolean shouldAutoStart(WorldBossConfig config, Window window, boolean bossActive,
                                          long lastEndedMillis, long nowMillis) {
        if (!config.enabled() || !config.autoStart() || bossActive || window != Window.OPEN) return false;
        return nowMillis - lastEndedMillis >= config.spawnIntervalMinutes() * 60_000L;
    }

    /** Whole seconds left of the join countdown that began when the boss appeared (rounded up), or 0 when it is over or switched off. */
    public static int joinSecondsLeft(long startedAtMillis, int countdownSeconds, long nowMillis) {
        if (countdownSeconds <= 0) return 0;
        long left = startedAtMillis + countdownSeconds * 1000L - nowMillis;
        return left <= 0L ? 0 : (int) Math.min(countdownSeconds, (left + 999L) / 1000L);
    }

    /** Who is told of a hit: everyone else who is mid-duel. The one who landed it sees it in their own battle. */
    public static java.util.List<java.util.UUID> toldOfHit(java.util.Collection<java.util.UUID> dueling, java.util.UUID attacker) {
        return dueling.stream().filter(id -> !id.equals(attacker)).toList();
    }

    /** The number shown for a hit that landed: whole, and never 0. */
    public static int shownDamage(float dealt) {
        return Math.max(1, Math.round(dealt));
    }

    /** How far over the boss's feet the numbers hang: part way up it, kept between a player's eye line and the top of the screen. */
    public static double hitAnchorHeight(float bossHeight) {
        return Math.max(2.5, Math.min(9.0, bossHeight * 0.6));
    }

    /**
     * How long a World Boss was fought, in ticks, for the reward screen: from the fight opening, which is when the join countdown ended. A duel
     * fight has no combat clock of its own, since the pool is shared by duels that each run on their own. 0 when the start is unknown.
     */
    public static int fightTicks(long startedAtMillis, int countdownSeconds, long nowMillis) {
        if (startedAtMillis <= 0L) return 0;
        long fought = nowMillis - startedAtMillis - Math.max(0, countdownSeconds) * 1000L;
        return (int) Math.max(0L, Math.min(Integer.MAX_VALUE, fought / 50L));
    }

    /**
     * Whether a day time (game ticks, any size) falls in the night that runs from {@code from} to {@code to} in a 24000-tick day. The range may
     * wrap past midnight (22000 to 2000 is a night too); equal ends are rejected by the config, so they cannot mean "always" or "never" here.
     * Vanilla's own night is 13000 to 23000.
     */
    public static boolean isNight(long dayTime, int from, int to) {
        int time = (int) Math.floorMod(dayTime, 24000L);
        return from < to ? time >= from && time < to : time >= from || time < to;
    }

    /** The zone radius in force: the arena's own when the boss stands at an arena marker, otherwise the open-world radius. */
    public static double zoneRadius(WorldBossState state, WorldBossConfig config) {
        return state != null && state.arena() ? config.arena().radius() : config.radius();
    }

    /**
     * When a World Boss that started now should leave if undefeated: its lifetime, but never past
     * the end of the event window, and never sooner than a minute.
     */
    public static long endMillis(WorldBossConfig config, long startMillis) {
        return endMillis(config, startMillis, WorldBossKind.EVENT);
    }

    /**
     * When a boss of {@code kind} leaves undefeated. An event boss never outlasts the event window; the daily boss keeps its own clock, so a
     * window that ended long ago (or ends mid-fight) never cuts it short.
     */
    public static long endMillis(WorldBossConfig config, long startMillis, WorldBossKind kind) {
        long end = startMillis + config.spawnLifetimeMinutes() * 60_000L;
        if (kind != WorldBossKind.DAILY && config.windowEnd().isPresent()) end = Math.min(end, config.windowEnd().get().toEpochMilli());
        return Math.max(end, startMillis + 60_000L);
    }

    /** Whether a player is told the news of the boss: everybody, but while it is {@code quiet} only who joined it or hit it. */
    public static boolean hears(java.util.UUID player, boolean quiet, java.util.Set<java.util.UUID> joined, java.util.Set<java.util.UUID> hit) {
        return !quiet || joined.contains(player) || hit.contains(player);
    }

    /** The {@code places} players who dealt the most damage (all of them when there are fewer); ties keep the earlier entry. */
    public static java.util.Set<java.util.UUID> topDamage(Map<java.util.UUID, Float> damage, int places) {
        java.util.Set<java.util.UUID> out = new java.util.LinkedHashSet<>();
        damage.entrySet().stream()
                .sorted(Map.Entry.<java.util.UUID, Float>comparingByValue().reversed())
                .limit(Math.max(0, places))
                .forEach(entry -> out.add(entry.getKey()));
        return out;
    }

    /** One player's seasonal rolls: each listed item comes with its own chance. Unknown ids are left to the claim, which skips them. */
    public static List<com.cobbleraids.reward.RewardExtra> rollSeasonal(List<WorldBossConfig.Seasonal> seasonal, Random random) {
        List<com.cobbleraids.reward.RewardExtra> out = new ArrayList<>();
        for (WorldBossConfig.Seasonal one : seasonal) {
            if (random.nextFloat() >= one.chance()) continue;
            net.minecraft.resources.ResourceLocation id = net.minecraft.resources.ResourceLocation.tryParse(one.item());
            if (id != null) out.add(new com.cobbleraids.reward.RewardExtra(id, one.count(), "", ""));
        }
        return out;
    }

    /** Rounds a coordinate to the nearest hundred, so an announcement points near the boss and not at it. */
    public static int coordinateHint(int coordinate) {
        return coordinate >= 0 ? (coordinate + 50) / 100 * 100 : (coordinate - 50) / 100 * 100;
    }

    /**
     * Picks the next World Boss from the configured options, avoiding a repeat of the previous one
     * whenever there is another choice.
     *
     * @param options  the candidates, already limited to definitions that are loaded; empty gives null
     * @param previous the last boss's id, or null/empty for none
     */
    public static String pickDefinition(List<String> options, String previous, Random random) {
        if (options.isEmpty()) return null;
        List<String> fresh = new ArrayList<>(options);
        if (fresh.size() > 1 && previous != null) fresh.remove(previous);
        return fresh.get(random.nextInt(fresh.size()));
    }

    /** Balance phase 3: the most players one World Boss takes. */
    public static final int MAX_PLAYERS = 40;

    /** Whether {@code player} may join: already one of {@code fighters}, or there is still room. */
    public static boolean hasRoom(java.util.Set<java.util.UUID> fighters, java.util.UUID player) {
        return fighters.contains(player) || fighters.size() < MAX_PLAYERS;
    }
}
