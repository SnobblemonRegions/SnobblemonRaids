package com.cobbleraids.worldboss;

import com.google.gson.JsonObject;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The settings of the World Boss event system, read from {@code config/cobbleraids/world_boss.json}.
 *
 * <p>Pure: parsing takes a {@link JsonObject} and nothing else, so every rule and default can be
 * tested without a server. A missing key takes its default; a present key that is out of range
 * throws {@link IllegalArgumentException} naming the key, so a typo fails loudly at load rather
 * than becoming a boss nobody can beat. The system ships <b>off</b> ({@code enabled=false}): the
 * ordinary raid system is untouched unless an operator turns this one on.
 *
 * @param enabled                  master switch; when false no World Boss starts, by command or by window
 * @param raidDefinitions          ids of the {@code data/cobbleraids/raids} definitions a World Boss may be built
 *                                 from; each new boss picks one, avoiding a repeat of the last
 * @param windowStart              when the event opens by itself, or empty for command-only
 * @param windowEnd                when the event closes by itself, or empty for no automatic end
 * @param poolBase                 smallest World Pool
 * @param damagePerPlayerMinute    what one player is expected to deal per minute, breathers included
 * @param minutesPerPlayer         fight minutes each active player adds
 * @param maxMinutes               ceiling on the intended fight length, whatever the crowd
 * @param activeWindowSeconds      a player counts as active for this long after starting a duel
 * @param duelBossLevel            level of each duel's private boss
 * @param breatherSeconds          pause between chained duels
 * @param allFaintedBreatherSeconds pause when every Pokemon in the player's party has fainted
 * @param chain                    whether the next duel starts by itself after the breather
 * @param radius                   how far from the boss a player may be and still duel
 * @param spawnDimension           dimension id the boss appears in
 * @param spawnMinDistance         nearest the boss appears to a randomly chosen online player
 * @param spawnMaxDistance         farthest
 * @param spawnAttempts            tries to find a surface position before giving up
 * @param spawnIntervalMinutes     gap between one World Boss ending and the next starting by itself in the window
 * @param autoStart                whether a boss may start by itself in the window; false means it only starts by command or from another mod
 *                                 through {@code CobbleRaidsWorldBoss.start} (the Spooky Surge's top tier does this)
 * @param spawnLifetimeMinutes     how long one World Boss stays before it leaves undefeated
 * @param joinCountdownSeconds     how long players have to gather after the boss appears before duels open for everyone at once (0 = no countdown)
 * @param minPercentOfAverage      least damage, as a percent of the average per player who dealt any, that earns the defeat reward
 * @param rewardRaidPoints         Raid Points paid to each qualifying player
 * @param rewardMaxPerDay          the most defeat rewards one player is paid per UTC day (0 = no cap); per account, so it limits farming, not alts
 * @param borderParticles          draw the zone as a wall of soul particles for players near its edge
 * @param borderViewDistance       how far along the wall, in blocks, a player is shown it
 * @param bossScale                size multiplier of the World Boss standing in the world (1 is the species' normal size)
 * @param duelBossScale            size multiplier of each duel's private copy of the boss
 * @param wallColor                the wall's tint as {@code #RRGGBB}
 * @param wallOpacityPercent       how opaque the tint is, 0 to 100
 * @param music                    the background music sent to players in the zone and in a duel
 * @param dome                     the glass dome drawn at the zone's edge
 * @param look                     what players see of the bosses inside the zone
 * @param night                    whether the boss may only start by itself at night
 * @param arena                    the arena: when spawn marker blocks are placed, the boss starts at one of them and players can warp in
 * @param poolMax                  the most health the World Pool may ever have, however many players join (pool.max)
 * @param bossBannedMoves          Showdown move ids a World Boss duel's boss may not know, so it cannot heal itself back up (duel.boss_banned_moves)
 * @param daily                    the daily renowned World Boss: when it appears, who may join, and which bosses it is drawn from
 */
public record WorldBossConfig(
        boolean enabled,
        List<String> raidDefinitions,
        Optional<Instant> windowStart,
        Optional<Instant> windowEnd,
        float poolBase,
        float damagePerPlayerMinute,
        float minutesPerPlayer,
        float maxMinutes,
        int activeWindowSeconds,
        int duelBossLevel,
        int breatherSeconds,
        int allFaintedBreatherSeconds,
        boolean chain,
        double radius,
        String spawnDimension,
        int spawnMinDistance,
        int spawnMaxDistance,
        int spawnAttempts,
        int spawnIntervalMinutes,
        boolean autoStart,
        int spawnLifetimeMinutes,
        int joinCountdownSeconds,
        float minPercentOfAverage,
        int rewardRaidPoints,
        int rewardMaxPerDay,
        boolean borderParticles,
        int borderViewDistance,
        float bossScale,
        float duelBossScale,
        String wallColor,
        int wallOpacityPercent,
        Music music,
        Dome dome,
        Look look,
        Night night,
        Arena arena,
        float poolMax,
        List<String> bossBannedMoves,
        Daily daily,
        List<Seasonal> seasonal,
        Meteor meteor) {

    /**
     * Meteors (docs/STARS-DESIGN.md): at random times a meteor falls and a celestial boss stands in its crater, a shared fight like the daily boss
     * that pays Star Cores. Off by default; it never starts within {@code quietBeforeDailyMinutes} of the daily boss's slot, and the daily boss wins
     * any tie because only one World Boss runs at a time.
     *
     * @param enabled                 let meteors fall (also needs the system's own {@code enabled})
     * @param minMinutes              the least time between one meteor ending and the next falling
     * @param maxMinutes              the most time between them (the wait is drawn between the two)
     * @param quietBeforeDailyMinutes no meteor starts this long before the daily slot, nor while that day's daily boss is still due
     * @param maxPlayers              the most players who may take part; 0 for no cap
     * @param duelLevel               level of each duel copy; 0 means the boss's own raid level (a starter's 25)
     * @param duelHealth              each duel copy's health, and so the most one duel takes off the World Pool
     * @param minPlayers              the pool is never smaller than for this many players
     * @param graceSeconds            how long a player who left the zone still counts toward the pool
     * @param sizes                   the sizes that can fall, with their odds and strength
     * @param season                  what changes while the season is on ({@link #inSeason})
     */
    public record Meteor(boolean enabled, int minMinutes, int maxMinutes, int quietBeforeDailyMinutes, int maxPlayers, int duelLevel,
                         long duelHealth, int minPlayers, int graceSeconds, List<Size> sizes, Season season) {
        /** With the season's own defaults. */
        public Meteor(boolean enabled, int minMinutes, int maxMinutes, int quietBeforeDailyMinutes, int maxPlayers, int duelLevel,
                      long duelHealth, int minPlayers, int graceSeconds, List<Size> sizes) {
            this(enabled, minMinutes, maxMinutes, quietBeforeDailyMinutes, maxPlayers, duelLevel, duelHealth, minPlayers, graceSeconds, sizes,
                    Season.defaults());
        }

        /**
         * One meteor size. {@code id} is {@code small}, {@code medium} or {@code large} (the ids AscensionLib pays by); {@code weight} is its share of
         * the draw; {@code winsPerPlayer} sizes the pool as for the daily boss; {@code tiers} are the rarity tiers its boss is drawn from;
         * {@code minPlayers} is the size's own smallest crowd, 0 for the meteor's.
         */
        public record Size(String id, int weight, float winsPerPlayer, int lifetimeMinutes, List<String> tiers, int minPlayers) {
            public Size(String id, int weight, float winsPerPlayer, int lifetimeMinutes, List<String> tiers) {
                this(id, weight, winsPerPlayer, lifetimeMinutes, tiers, 0);
            }

            public Size {
                require(id != null && List.of("small", "medium", "large").contains(id), "meteor.sizes.id", "must be small, medium or large");
                require(weight >= 0 && weight <= 1000, "meteor.sizes.weight", "must be 0 to 1000");
                require(Float.isFinite(winsPerPlayer) && winsPerPlayer > 0f && winsPerPlayer <= 100f, "meteor.sizes.wins_per_player", "must be above 0, at most 100");
                require(lifetimeMinutes >= 1 && lifetimeMinutes <= 240, "meteor.sizes.lifetime_minutes", "must be 1 to 240");
                require(minPlayers >= 0 && minPlayers <= 200, "meteor.sizes.min_players", "must be 0 to 200");
                require(tiers != null && !tiers.isEmpty(), "meteor.sizes.tiers", "must name at least one tier");
                tiers = tiers.stream().map(t -> t == null ? "" : t.trim().toLowerCase(java.util.Locale.ROOT)).distinct().toList();
                for (String tier : tiers) {
                    require(List.of("starter", "powerhouse", "legendary", "mythical").contains(tier), "meteor.sizes.tiers",
                            "must be starter, powerhouse, legendary or mythical");
                }
            }
        }

        /**
         * What meteors are like while the season is on: more of them, mostly small, open to players far below level 100, who each fight at the
         * level of their own cap.
         *
         * @param weights     each size's share of the draw
         * @param minPlayers  each size's smallest crowd
         * @param hitWeights  how much a hit counts for by the level of its duel ({@link MeteorWeights})
         */
        public record Season(int minMinutes, int maxMinutes, int maxPlayers, java.util.Map<String, Integer> weights,
                             java.util.Map<String, Integer> minPlayers, java.util.Map<Integer, Float> hitWeights) {
            public Season {
                require(minMinutes >= 1 && minMinutes <= 10_080, "meteor.season.min_minutes", "must be 1 to 10080");
                require(maxMinutes >= minMinutes && maxMinutes <= 10_080, "meteor.season.max_minutes", "must be at least min_minutes, at most 10080");
                require(maxPlayers >= 1 && maxPlayers <= WorldBossRules.MAX_PLAYERS, "meteor.season.max_players", "must be 1 to " + WorldBossRules.MAX_PLAYERS);
                weights = java.util.Map.copyOf(weights);
                minPlayers = java.util.Map.copyOf(minPlayers);
                hitWeights = java.util.Map.copyOf(hitWeights);
                weights.forEach((id, weight) -> require(weight >= 0 && weight <= 1000, "meteor.season.weights." + id, "must be 0 to 1000"));
                minPlayers.forEach((id, least) -> require(least >= 1 && least <= 200, "meteor.season.min_players." + id, "must be 1 to 200"));
                require(!hitWeights.isEmpty(), "meteor.season.hit_weights", "must list at least one level");
                hitWeights.forEach((level, weight) -> {
                    require(level >= 1 && level <= 100, "meteor.season.hit_weights", "levels must be 1 to 100");
                    require(Float.isFinite(weight) && weight >= 1f && weight <= 100f, "meteor.season.hit_weights." + level, "must be 1 to 100");
                });
            }

            public static Season defaults() {
                return new Season(60, 150, 40, java.util.Map.of("small", 80, "medium", 15, "large", 5),
                        java.util.Map.of("small", 1, "medium", 2, "large", 3), MeteorWeights.DEFAULTS);
            }
        }

        /** These settings with the season's in place of the ones it changes. */
        public Meteor inSeason() {
            List<Size> changed = sizes.stream().map(one -> new Size(one.id(), season.weights().getOrDefault(one.id(), one.weight()), one.winsPerPlayer(),
                    one.lifetimeMinutes(), one.tiers(), season.minPlayers().getOrDefault(one.id(), one.minPlayers()))).toList();
            // Weights that leave nothing to draw (an operator lists only one size) keep the ordinary odds.
            boolean drawable = changed.stream().mapToInt(Size::weight).sum() > 0;
            return new Meteor(enabled, season.minMinutes(), season.maxMinutes(), quietBeforeDailyMinutes, season.maxPlayers(), duelLevel, duelHealth,
                    minPlayers, graceSeconds, drawable ? changed : sizes, season);
        }

        public Meteor {
            if (season == null) season = Season.defaults();
            require(minMinutes >= 1 && minMinutes <= 10_080, "meteor.min_minutes", "must be 1 to 10080");
            require(maxMinutes >= minMinutes && maxMinutes <= 10_080, "meteor.max_minutes", "must be at least min_minutes, at most 10080");
            require(quietBeforeDailyMinutes >= 0 && quietBeforeDailyMinutes <= 180, "meteor.quiet_before_daily_minutes", "must be 0 to 180");
            require(maxPlayers >= 0 && maxPlayers <= 200, "meteor.max_players", "must be 0 (no cap) to 200");
            require(duelLevel >= 0 && duelLevel <= 100, "meteor.duel_level", "must be 0 (the boss's own level) to 100");
            require(duelHealth >= 100 && duelHealth <= 1_000_000, "meteor.duel_health", "must be 100 to 1000000");
            require(minPlayers >= 1 && minPlayers <= 200, "meteor.min_players", "must be 1 to 200");
            require(graceSeconds >= 0 && graceSeconds <= 1800, "meteor.grace_seconds", "must be 0 to 1800");
            require(sizes != null && !sizes.isEmpty(), "meteor.sizes", "must list at least one size");
            sizes = List.copyOf(sizes);
            require(sizes.stream().map(Size::id).distinct().count() == sizes.size(), "meteor.sizes", "each size may appear once");
            require(sizes.stream().mapToInt(Size::weight).sum() > 0, "meteor.sizes", "at least one size needs a weight above 0");
        }

        public static Meteor defaults() {
            return new Meteor(false, 90, 240, 45, 25, 100, 5_000L, 3, 180, List.of(
                    new Size("small", 60, 3f, 20, List.of("starter", "powerhouse")),
                    new Size("medium", 30, 6f, 30, List.of("powerhouse", "legendary")),
                    new Size("large", 10, 10f, 45, List.of("legendary", "mythical"))));
        }

        /** The size with this id, or null. */
        public Size size(String id) {
            for (Size one : sizes) if (one.id().equals(id)) return one;
            return null;
        }
    }

    /**
     * One seasonal exclusive an event World Boss pays (owner, 2026-11-27): rolled once per qualifying player per defeat, added to their reward
     * claim. Set in {@code reward.seasonal} for each event; empty by default. Any registered item id works, another mod's included.
     */
    public record Seasonal(String item, int count, float chance) {
        public Seasonal {
            require(item != null && item.contains(":"), "reward.seasonal.item", "must be an item id like mod:item");
            require(count >= 1 && count <= 64, "reward.seasonal.count", "must be 1 to 64");
            require(chance > 0f && chance <= 1f, "reward.seasonal.chance", "must be above 0 and at most 1");
        }
    }

    /**
     * The daily renowned World Boss: once a day at a fixed local time, a renowned boss (name, epithet, boon and affix) appears for up to
     * {@code maxPlayers} players. While it is on, ordinary wild raids are never renowned: renown is the daily boss's alone.
     *
     * @param enabled          run the daily boss (also needs the system's own {@code enabled})
     * @param time             local time it appears, {@code HH:mm}
     * @param zone             the time zone of {@code time}, an IANA id such as {@code America/New_York} (daylight saving is followed)
     * @param lateStartMinutes how long after {@code time} it may still start, when the server was down or another boss was running; past it the day is skipped
     * @param warningMinutes   minutes before {@code time} at which everyone online is told it is coming
     * @param maxPlayers       the most players who may take part (a place is kept once taken); 0 for no cap
     * @param raidDefinitions  raid definition ids it is drawn from; empty means every loaded definition of {@code tiers} that spawns in the wild
     * @param tiers            rarity tiers used when {@code raidDefinitions} is empty
     * @param duelLevel        level of each duel copy before renown's level bonus; 0 means the boss's own raid level (a legendary's 100)
     * @param duelHealth       each duel copy's health, and so the most one duel takes off the World Pool
     * @param winsPerPlayer    how many duel wins' worth of health each player adds to the World Pool, so the fight lasts about as long at any size
     * @param minPlayers       the pool is never smaller than for this many players, so one or two players still have a real fight
     * @param graceSeconds     how long a player who left the zone or disconnected still counts toward the pool; after it the pool shrinks
     *                         (keeping its percentage) and grows back when they return
     */
    public record Daily(boolean enabled, String time, String zone, int lateStartMinutes, List<Integer> warningMinutes,
                        int maxPlayers, List<String> raidDefinitions, List<String> tiers,
                        int duelLevel, long duelHealth, float winsPerPlayer, int minPlayers, int graceSeconds) {
        /** Schedule and roster only, with the default strength. */
        public Daily(boolean enabled, String time, String zone, int lateStartMinutes, List<Integer> warningMinutes,
                     int maxPlayers, List<String> raidDefinitions, List<String> tiers) {
            this(enabled, time, zone, lateStartMinutes, warningMinutes, maxPlayers, raidDefinitions, tiers,
                    DEFAULT_DUEL_LEVEL, DEFAULT_DUEL_HEALTH, DEFAULT_WINS_PER_PLAYER, DEFAULT_MIN_PLAYERS, DEFAULT_GRACE_SECONDS);
        }

        public static final int DEFAULT_DUEL_LEVEL = 0;
        public static final long DEFAULT_DUEL_HEALTH = 5_000L;
        public static final float DEFAULT_WINS_PER_PLAYER = 6f;
        public static final int DEFAULT_MIN_PLAYERS = 3;
        public static final int DEFAULT_GRACE_SECONDS = 180;

        public Daily {
            require(duelLevel >= 0 && duelLevel <= 100, "daily.duel_level", "must be 0 (the boss's own level) to 100");
            require(duelHealth >= 100 && duelHealth <= 1_000_000, "daily.duel_health", "must be 100 to 1000000");
            require(Float.isFinite(winsPerPlayer) && winsPerPlayer > 0f && winsPerPlayer <= 100f, "daily.wins_per_player", "must be above 0, at most 100");
            require(minPlayers >= 1 && minPlayers <= 200, "daily.min_players", "must be 1 to 200");
            require(graceSeconds >= 0 && graceSeconds <= 1800, "daily.grace_seconds", "must be 0 to 1800");
            require(time != null && time.matches("([01][0-9]|2[0-3]):[0-5][0-9]"), "daily.time", "must be HH:mm, such as 19:00");
            require(zone != null && validZone(zone), "daily.zone", "must be a time zone id such as America/New_York");
            require(lateStartMinutes >= 1 && lateStartMinutes <= 720, "daily.late_start_minutes", "must be 1 to 720");
            require(warningMinutes != null, "daily.warning_minutes", "must be a list");
            for (Integer minutes : warningMinutes) {
                require(minutes != null && minutes >= 1 && minutes <= 180, "daily.warning_minutes", "each must be 1 to 180");
            }
            warningMinutes = warningMinutes.stream().distinct().sorted(java.util.Comparator.reverseOrder()).toList();
            require(maxPlayers >= 0 && maxPlayers <= 200, "daily.max_players", "must be 0 (no cap) to 200");
            require(raidDefinitions != null, "daily.raid_definitions", "must be a list");
            raidDefinitions = raidDefinitions.stream().filter(id -> id != null && !id.isBlank()).map(String::trim).toList();
            require(tiers != null && !tiers.isEmpty(), "daily.tiers", "must name at least one tier");
            tiers = tiers.stream().map(t -> t == null ? "" : t.trim().toLowerCase(java.util.Locale.ROOT)).distinct().toList();
            for (String tier : tiers) {
                require(List.of("starter", "powerhouse", "legendary", "mythical").contains(tier), "daily.tiers",
                        "must be starter, powerhouse, legendary or mythical");
            }
        }

        public static Daily defaults() {
            return new Daily(true, "19:00", "America/New_York", 60, List.of(15, 5), 25, List.of(), List.of("legendary"));
        }

        public java.time.LocalTime localTime() { return java.time.LocalTime.parse(time); }

        public java.time.ZoneId zoneId() { return java.time.ZoneId.of(zone); }

        private static boolean validZone(String zone) {
            try {
                java.time.ZoneId.of(zone);
                return true;
            } catch (java.time.DateTimeException ex) {
                return false;
            }
        }
    }

    /**
     * When the boss may start by itself: only at night when {@code only} is set. A command start ignores this. A dimension with a fixed time
     * (the Nether, the End) has no night, so it is never held back.
     *
     * @param only     start by itself only at night
     * @param fromTick the tick of the day the night begins (vanilla's dusk is 13000)
     * @param toTick   the tick it ends (vanilla's dawn is 23000); may be smaller than {@code fromTick} to run past midnight
     */
    public record Night(boolean only, int fromTick, int toTick) {
        public Night {
            require(fromTick >= 0 && fromTick < 24000, "spawn.night_from_tick", "must be 0 to 23999");
            require(toTick >= 0 && toTick < 24000, "spawn.night_to_tick", "must be 0 to 23999");
            require(fromTick != toTick, "spawn.night_to_tick", "must differ from night_from_tick");
        }

        public static Night defaults() {
            return new Night(true, 13000, 23000);
        }
    }

    /**
     * The arena (a built area, such as a pasted schematic, with World Boss spawn marker blocks placed in it).
     *
     * @param enabled whether placed spawn markers are used: with one or more placed, a boss starts at a random marker instead of a random
     *                surface spot, and {@code /cobbleraids worldboss warp} takes players to the arena
     * @param radius  the zone radius used for a boss that stands at a marker, in place of {@code radius}: set it to cover the arena, no more
     */
    public record Arena(boolean enabled, double radius) {
        public Arena {
            require(radius >= 16.0 && radius <= 512.0, "arena.radius", "must be 16 to 512");
        }

        public static Arena defaults() {
            return new Arena(true, 96.0);
        }
    }

    /**
     * What players see of the bosses in the zone, so the fight feels like one against the big boss on the mountain.
     *
     * <p>Each duel's private copy of the boss is always hidden and is deliberately not a setting: players fight the big boss.
     *
     * @param noGlowInZone no glowing outline on any raid boss standing inside an active World Boss zone, which would otherwise draw the showpiece
     *                     through terrain
     */
    public record Look(boolean noGlowInZone) {
        public static Look defaults() {
            return new Look(true);
        }
    }

    /**
     * The glass dome at the zone's edge (see {@link DomeGeometry}). It needs AscensionLib's resource pack, and while it is on it replaces the particle wall
     * ({@code visual.border_particles}); turn it off to get the particles back for servers without the pack.
     *
     * @param enabled draw the dome
     * @param height  how far it rises above the boss, in blocks (and sinks below it when full); it is as wide as the zone's radius
     * @param detail  how finely the dome is cut: 1 is 80 triangles, 2 is 320, 3 is 1280 for the whole sphere (half that for a hemisphere)
     * @param full    the whole sphere, centred on the boss, so a boss on a peak is not under a dome hanging in the air; false is a hemisphere
     *                standing on the ground
     */
    public record Dome(boolean enabled, int height, int detail, boolean full) {
        public Dome {
            require(height >= 10 && height <= 128, "dome.height", "must be 10 to 128");
            require(detail >= 1 && detail <= 3, "dome.detail", "must be 1 to 3");
        }

        public static Dome defaults() {
            return new Dome(true, 60, 2, true);
        }
    }

    /**
     * Zone and duel music. The server sends a sound id the client's resource pack must define (AscensionLib's pack ships two); a client without
     * the pack simply hears nothing. A sound cannot be asked how long it is, so the length is configured and the server restarts the track when it ends.
     *
     * @param enabled     send music at all
     * @param bossSound   sound event played to a player in a duel or its breather
     * @param bossSeconds length of that track
     * @param zoneSound   sound event played to a player inside the zone but not in a duel
     * @param zoneSeconds length of that track
     * @param volume      0 to 1; players still control it with their Music slider
     */
    public record Music(boolean enabled, String bossSound, int bossSeconds, String zoneSound, int zoneSeconds, float volume) {
        public Music {
            require(bossSound != null && net.minecraft.resources.ResourceLocation.tryParse(bossSound) != null, "music.boss_sound", "must be a sound id such as ascensionlib:world_event.boss");
            require(zoneSound != null && net.minecraft.resources.ResourceLocation.tryParse(zoneSound) != null, "music.zone_sound", "must be a sound id such as ascensionlib:world_event.zone");
            require(bossSeconds >= 5 && bossSeconds <= 3600, "music.boss_seconds", "must be 5 to 3600");
            require(zoneSeconds >= 5 && zoneSeconds <= 3600, "music.zone_seconds", "must be 5 to 3600");
            require(volume >= 0f && volume <= 1f, "music.volume", "must be 0 to 1");
        }

        public static Music defaults() {
            return new Music(true, "ascensionlib:world_event.boss", 180, "ascensionlib:world_event.zone", 148, 1.0f);
        }
    }

    public static final String FILE_NAME = "world_boss.json";

    public WorldBossConfig {
        require(raidDefinitions != null && !raidDefinitions.isEmpty(), "raid_definitions", "must name at least one raid definition");
        for (String id : raidDefinitions) {
            require(id != null && !id.isBlank(), "raid_definitions", "must not contain a blank id");
        }
        raidDefinitions = List.copyOf(raidDefinitions);
        require(poolBase > 0f, "pool.base", "must be positive");
        require(damagePerPlayerMinute > 0f, "pool.damage_per_player_minute", "must be positive");
        require(minutesPerPlayer > 0f, "pool.minutes_per_player", "must be positive");
        require(maxMinutes > 0f, "pool.max_minutes", "must be positive");
        require(activeWindowSeconds >= 10, "pool.active_window_seconds", "must be at least 10");
        require(poolMax >= poolBase && Float.isFinite(poolMax), "pool.max", "must be at least pool.base");
        require(bossBannedMoves != null, "duel.boss_banned_moves", "must be a list");
        bossBannedMoves = bossBannedMoves.stream().map(m -> m == null ? "" : m.trim().toLowerCase(java.util.Locale.ROOT)).filter(m -> !m.isEmpty()).distinct().toList();
        require(duelBossLevel >= 1 && duelBossLevel <= 100, "duel.boss_level", "must be 1 to 100");
        require(breatherSeconds >= 0 && breatherSeconds <= 600, "duel.breather_seconds", "must be 0 to 600");
        require(allFaintedBreatherSeconds >= breatherSeconds && allFaintedBreatherSeconds <= 600,
                "duel.all_fainted_breather_seconds", "must be at least the breather, and at most 600");
        require(radius >= 8.0 && radius <= 1024.0, "radius", "must be 8 to 1024");
        require(spawnDimension != null && !spawnDimension.isBlank(), "spawn.dimension", "must name a dimension");
        require(spawnMinDistance >= 0, "spawn.min_distance", "must not be negative");
        require(spawnMaxDistance >= spawnMinDistance && spawnMaxDistance > 0, "spawn.max_distance",
                "must be positive and at least min_distance");
        require(spawnAttempts >= 1, "spawn.attempts", "must be at least 1");
        require(spawnIntervalMinutes >= 0, "spawn.interval_minutes", "must not be negative");
        require(spawnLifetimeMinutes >= 1, "spawn.lifetime_minutes", "must be at least 1");
        require(joinCountdownSeconds >= 0 && joinCountdownSeconds <= 600, "spawn.join_countdown_seconds", "must be 0 to 600");
        require(minPercentOfAverage >= 0f && minPercentOfAverage <= 100f, "reward.min_percent_of_average", "must be 0 to 100");
        require(rewardRaidPoints >= 0, "reward.raid_points", "must not be negative");
        require(rewardMaxPerDay >= 0, "reward.max_per_player_per_day", "must not be negative (0 = no cap)");
        require(borderViewDistance >= 16 && borderViewDistance <= 96, "visual.view_distance", "must be 16 to 96");
        require(bossScale >= 0.1f && bossScale <= 30f, "visual.boss_scale", "must be 0.1 to 30");
        require(duelBossScale >= 0.1f && duelBossScale <= 30f, "visual.duel_boss_scale", "must be 0.1 to 30");
        require(wallColor != null && wallColor.matches("#[0-9a-fA-F]{6}"), "visual.wall_color", "must look like #9A5CC6");
        require(wallOpacityPercent >= 0 && wallOpacityPercent <= 100, "visual.wall_opacity_percent", "must be 0 to 100");
        if (daily == null) daily = Daily.defaults();
        if (meteor == null) meteor = Meteor.defaults();
        if (windowStart.isPresent() && windowEnd.isPresent()) {
            require(windowEnd.get().isAfter(windowStart.get()), "window.end", "must be after window.start");
        }
    }

    /**
     * Moves that restore the user's own health, which a World Boss must not use: the pool is the whole event's health, and a boss that heals
     * itself back up turns a long fight into one nobody can finish. Recovery moves, draining moves, and the passive regeneration setups.
     */
    public static final List<String> HEALING_MOVES = List.of(
            "recover", "roost", "softboiled", "slackoff", "milkdrink", "moonlight", "morningsun", "synthesis", "shoreup", "healorder",
            "wish", "rest", "strengthsap", "junglehealing", "lifedew", "healpulse", "floralhealing", "lunarblessing", "painsplit", "purify",
            "absorb", "megadrain", "gigadrain", "drainpunch", "leechlife", "hornleech", "drainingkiss", "paraboliccharge", "oblivionwing",
            "dreameater", "bitterblade", "matchagotcha", "leechseed", "ingrain", "aquaring", "swallow");

    /**
     * About two raids. It shipped at 200, five and a half raids a kill, and live data from 27 Oct to
     * 8 Nov 2026 had 93 kills paying 35% of every Raid Point earned.
     */
    public static final int DEFAULT_REWARD_RAID_POINTS = 75;

    /** What shipped before the cut. A file still holding exactly this was never tuned. */
    static final int SUPERSEDED_REWARD_RAID_POINTS = 200;

    /** Moves an untouched shipped reward to the current one; any other value is an operator's and stays. */
    static int migratedRewardRaidPoints(int stored) {
        return stored == SUPERSEDED_REWARD_RAID_POINTS ? DEFAULT_REWARD_RAID_POINTS : stored;
    }

    /** What a fresh install gets: disabled, with numbers that are a starting point for a bot test. */
    public static WorldBossConfig defaults() {
        return new WorldBossConfig(false, List.of("cobbleraids:marshadow", "cobbleraids:gengar",
                "cobbleraids:chandelure", "cobbleraids:giratina", "cobbleraids:darkrai"), Optional.empty(), Optional.empty(),
                20_000f, 6_000f, 1f, 20f, 900,
                70, 30, 45, true, 128.0,
                "minecraft:overworld", 300, 1500, 30, 30, true, 40, 60,
                5f, DEFAULT_REWARD_RAID_POINTS, 0, true, 40, 8f, 3f, "#9A5CC6", 50, Music.defaults(), Dome.defaults(), Look.defaults(), Night.defaults(), Arena.defaults(),
                150_000f, HEALING_MOVES, Daily.defaults(), List.of(), Meteor.defaults());
    }

    /** The wall's tint as an ARGB int: {@link #wallColor} with the alpha of {@link #wallOpacityPercent}. */
    public int wallColorArgb() {
        int rgb = Integer.parseInt(wallColor.substring(1), 16);
        int alpha = Math.round(wallOpacityPercent * 255f / 100f);
        return (alpha << 24) | rgb;
    }

    /** Whether the daily renowned World Boss runs, and so owns renown: while true, wild raids are never renowned. */
    public boolean dailyRenown() { return enabled && daily.enabled(); }

    /** The meteor settings in force: the season's while it is on. */
    public Meteor meteorFor(boolean season) { return season ? meteor.inSeason() : meteor; }

    /** Whether meteors fall. */
    public boolean meteorsOn() { return enabled && meteor.enabled(); }

    /** The least a player may deal, as a fraction of the average per player who dealt any, to earn the defeat reward. */
    public float minOfAverage() { return minPercentOfAverage / 100f; }

    public static WorldBossConfig fromJson(JsonObject root) {
        WorldBossConfig d = defaults();
        JsonObject window = obj(root, "window");
        JsonObject pool = obj(root, "pool");
        JsonObject duel = obj(root, "duel");
        JsonObject spawn = obj(root, "spawn");
        JsonObject arenaJson = obj(root, "arena");
        JsonObject reward = obj(root, "reward");
        JsonObject visual = obj(root, "visual");
        JsonObject music = obj(root, "music");
        Music dm = d.music;
        JsonObject domeJson = obj(root, "dome");
        Dome dd = d.dome;
        Look dl = d.look;
        Night dn = d.night;
        JsonObject dailyJson = obj(root, "daily");
        Daily dy = d.daily;
        JsonObject meteorJson = obj(root, "meteor");
        Meteor dm2 = d.meteor;
        return new WorldBossConfig(
                bool(root, "enabled", d.enabled),
                definitions(root, d.raidDefinitions),
                instant(window, "window.start"),
                instant(window, "window.end"),
                num(pool, "pool.base", d.poolBase),
                num(pool, "pool.damage_per_player_minute", d.damagePerPlayerMinute),
                num(pool, "pool.minutes_per_player", d.minutesPerPlayer),
                num(pool, "pool.max_minutes", d.maxMinutes),
                (int) num(pool, "pool.active_window_seconds", d.activeWindowSeconds),
                (int) num(duel, "duel.boss_level", d.duelBossLevel),
                (int) num(duel, "duel.breather_seconds", d.breatherSeconds),
                (int) num(duel, "duel.all_fainted_breather_seconds", d.allFaintedBreatherSeconds),
                bool(duel, "duel.chain", d.chain),
                num(root, "radius", (float) d.radius),
                str(spawn, "spawn.dimension", d.spawnDimension),
                (int) num(spawn, "spawn.min_distance", d.spawnMinDistance),
                (int) num(spawn, "spawn.max_distance", d.spawnMaxDistance),
                (int) num(spawn, "spawn.attempts", d.spawnAttempts),
                (int) num(spawn, "spawn.interval_minutes", d.spawnIntervalMinutes),
                bool(spawn, "spawn.auto_start", d.autoStart),
                (int) num(spawn, "spawn.lifetime_minutes", d.spawnLifetimeMinutes),
                (int) num(spawn, "spawn.join_countdown_seconds", d.joinCountdownSeconds),
                num(reward, "reward.min_percent_of_average", d.minPercentOfAverage),
                migratedRewardRaidPoints((int) num(reward, "reward.raid_points", d.rewardRaidPoints)),
                (int) num(reward, "reward.max_per_player_per_day", d.rewardMaxPerDay),
                bool(visual, "visual.border_particles", d.borderParticles),
                (int) num(visual, "visual.view_distance", d.borderViewDistance),
                num(visual, "visual.boss_scale", d.bossScale),
                num(visual, "visual.duel_boss_scale", d.duelBossScale),
                str(visual, "visual.wall_color", d.wallColor),
                (int) num(visual, "visual.wall_opacity_percent", d.wallOpacityPercent),
                new Music(bool(music, "music.enabled", dm.enabled),
                        str(music, "music.boss_sound", dm.bossSound),
                        (int) num(music, "music.boss_seconds", dm.bossSeconds),
                        str(music, "music.zone_sound", dm.zoneSound),
                        (int) num(music, "music.zone_seconds", dm.zoneSeconds),
                        num(music, "music.volume", dm.volume)),
                new Dome(bool(domeJson, "dome.enabled", dd.enabled),
                        (int) num(domeJson, "dome.height", dd.height),
                        (int) num(domeJson, "dome.detail", dd.detail),
                        bool(domeJson, "dome.full", dd.full)),
                new Look(bool(visual, "visual.no_glow_in_zone", dl.noGlowInZone)),
                new Night(bool(spawn, "spawn.night_only", dn.only),
                        (int) num(spawn, "spawn.night_from_tick", dn.fromTick),
                        (int) num(spawn, "spawn.night_to_tick", dn.toTick)),
                new Arena(bool(arenaJson, "arena.enabled", d.arena.enabled()), num(arenaJson, "arena.radius", (float) d.arena.radius())),
                num(pool, "pool.max", d.poolMax),
                idList(duel, "duel.boss_banned_moves", d.bossBannedMoves),
                new Daily(bool(dailyJson, "daily.enabled", dy.enabled()),
                        str(dailyJson, "daily.time", dy.time()),
                        str(dailyJson, "daily.zone", dy.zone()),
                        (int) num(dailyJson, "daily.late_start_minutes", dy.lateStartMinutes()),
                        intList(dailyJson, "daily.warning_minutes", dy.warningMinutes()),
                        (int) num(dailyJson, "daily.max_players", dy.maxPlayers()),
                        idList(dailyJson, "daily.raid_definitions", dy.raidDefinitions()),
                        idList(dailyJson, "daily.tiers", dy.tiers()),
                        (int) num(dailyJson, "daily.duel_level", dy.duelLevel()),
                        (long) num(dailyJson, "daily.duel_health", dy.duelHealth()),
                        num(dailyJson, "daily.wins_per_player", dy.winsPerPlayer()),
                        (int) num(dailyJson, "daily.min_players", dy.minPlayers()),
                        (int) num(dailyJson, "daily.grace_seconds", dy.graceSeconds())),
                seasonal(reward),
                new Meteor(bool(meteorJson, "meteor.enabled", dm2.enabled()),
                        (int) num(meteorJson, "meteor.min_minutes", dm2.minMinutes()),
                        (int) num(meteorJson, "meteor.max_minutes", dm2.maxMinutes()),
                        (int) num(meteorJson, "meteor.quiet_before_daily_minutes", dm2.quietBeforeDailyMinutes()),
                        (int) num(meteorJson, "meteor.max_players", dm2.maxPlayers()),
                        (int) num(meteorJson, "meteor.duel_level", dm2.duelLevel()),
                        (long) num(meteorJson, "meteor.duel_health", dm2.duelHealth()),
                        (int) num(meteorJson, "meteor.min_players", dm2.minPlayers()),
                        (int) num(meteorJson, "meteor.grace_seconds", dm2.graceSeconds()),
                        meteorSizes(meteorJson, dm2.sizes()), meteorSeason(obj(meteorJson, "season"))));
    }

    private static List<Meteor.Size> meteorSizes(JsonObject meteorJson, List<Meteor.Size> fallback) {
        if (meteorJson == null || !meteorJson.has("sizes") || meteorJson.get("sizes").isJsonNull()) return fallback;
        if (!meteorJson.get("sizes").isJsonArray()) throw new IllegalArgumentException("meteor.sizes must be a list");
        List<Meteor.Size> out = new ArrayList<>();
        for (var element : meteorJson.getAsJsonArray("sizes")) {
            if (!element.isJsonObject()) throw new IllegalArgumentException("meteor.sizes entries must be objects");
            JsonObject one = element.getAsJsonObject();
            String id = str(one, "meteor.sizes.id", null);
            Meteor.Size base = id == null ? null : Meteor.defaults().size(id);
            Meteor.Size seed = base != null ? base : new Meteor.Size("small", 1, 1f, 20, List.of("starter"));
            out.add(new Meteor.Size(id, (int) num(one, "meteor.sizes.weight", seed.weight()),
                    num(one, "meteor.sizes.wins_per_player", seed.winsPerPlayer()),
                    (int) num(one, "meteor.sizes.lifetime_minutes", seed.lifetimeMinutes()),
                    idList(one, "meteor.sizes.tiers", seed.tiers()), (int) num(one, "meteor.sizes.min_players", seed.minPlayers())));
        }
        return out;
    }

    /** A key that is missing keeps its default, one size or level at a time for the odds and crowds; a hit weight table replaces the whole one. */
    private static Meteor.Season meteorSeason(JsonObject json) {
        Meteor.Season d = Meteor.Season.defaults();
        java.util.Map<Integer, Float> hits = new java.util.TreeMap<>();
        JsonObject table = obj(json, "hit_weights");
        for (String level : table.keySet()) {
            if (!level.matches("[0-9]{1,3}")) throw new IllegalArgumentException("meteor.season.hit_weights must have levels as keys, not " + level);
            hits.put(Integer.parseInt(level), num(table, "meteor.season.hit_weights." + level, 1f));
        }
        return new Meteor.Season((int) num(json, "meteor.season.min_minutes", d.minMinutes()), (int) num(json, "meteor.season.max_minutes", d.maxMinutes()),
                (int) num(json, "meteor.season.max_players", d.maxPlayers()), bySize(obj(json, "weights"), "meteor.season.weights.", d.weights()),
                bySize(obj(json, "min_players"), "meteor.season.min_players.", d.minPlayers()), hits.isEmpty() ? d.hitWeights() : hits);
    }

    private static java.util.Map<String, Integer> bySize(JsonObject json, String path, java.util.Map<String, Integer> fallback) {
        java.util.Map<String, Integer> out = new java.util.LinkedHashMap<>();
        fallback.forEach((id, value) -> out.put(id, (int) num(json, path + id, value)));
        return out;
    }

    private static List<Seasonal> seasonal(JsonObject reward) {
        if (reward == null || !reward.has("seasonal")) return List.of();
        if (!reward.get("seasonal").isJsonArray()) throw new IllegalArgumentException("reward.seasonal must be a list");
        List<Seasonal> out = new ArrayList<>();
        for (var element : reward.getAsJsonArray("seasonal")) {
            if (!element.isJsonObject()) throw new IllegalArgumentException("reward.seasonal entries must be objects");
            JsonObject one = element.getAsJsonObject();
            out.add(new Seasonal(one.has("item") ? one.get("item").getAsString() : null,
                    one.has("count") ? one.get("count").getAsInt() : 1,
                    one.has("chance") ? one.get("chance").getAsFloat() : 1f));
        }
        return List.copyOf(out);
    }

    /** The defaults written back as JSON, with the keys in the same grouping the parser reads. */
    public JsonObject toJson() {
        JsonObject root = new JsonObject();
        root.addProperty("enabled", enabled);
        com.google.gson.JsonArray ids = new com.google.gson.JsonArray();
        raidDefinitions.forEach(ids::add);
        root.add("raid_definitions", ids);
        root.addProperty("radius", radius);
        JsonObject window = new JsonObject();
        windowStart.ifPresent(value -> window.addProperty("start", value.toString()));
        windowEnd.ifPresent(value -> window.addProperty("end", value.toString()));
        root.add("window", window);
        JsonObject pool = new JsonObject();
        pool.addProperty("base", poolBase);
        pool.addProperty("damage_per_player_minute", damagePerPlayerMinute);
        pool.addProperty("minutes_per_player", minutesPerPlayer);
        pool.addProperty("max_minutes", maxMinutes);
        pool.addProperty("active_window_seconds", activeWindowSeconds);
        pool.addProperty("max", poolMax);
        root.add("pool", pool);
        JsonObject duel = new JsonObject();
        duel.addProperty("boss_level", duelBossLevel);
        duel.addProperty("breather_seconds", breatherSeconds);
        duel.addProperty("all_fainted_breather_seconds", allFaintedBreatherSeconds);
        duel.addProperty("chain", chain);
        com.google.gson.JsonArray bannedOut = new com.google.gson.JsonArray();
        bossBannedMoves.forEach(bannedOut::add);
        duel.add("boss_banned_moves", bannedOut);
        root.add("duel", duel);
        JsonObject spawn = new JsonObject();
        spawn.addProperty("dimension", spawnDimension);
        spawn.addProperty("min_distance", spawnMinDistance);
        spawn.addProperty("max_distance", spawnMaxDistance);
        spawn.addProperty("attempts", spawnAttempts);
        spawn.addProperty("interval_minutes", spawnIntervalMinutes);
        spawn.addProperty("auto_start", autoStart);
        spawn.addProperty("lifetime_minutes", spawnLifetimeMinutes);
        spawn.addProperty("join_countdown_seconds", joinCountdownSeconds);
        spawn.addProperty("night_only", night.only());
        spawn.addProperty("night_from_tick", night.fromTick());
        spawn.addProperty("night_to_tick", night.toTick());
        root.add("spawn", spawn);
        JsonObject reward = new JsonObject();
        reward.addProperty("min_percent_of_average", minPercentOfAverage);
        reward.addProperty("raid_points", rewardRaidPoints);
        reward.addProperty("max_per_player_per_day", rewardMaxPerDay);
        com.google.gson.JsonArray seasonalOut = new com.google.gson.JsonArray();
        for (Seasonal one : seasonal) {
            JsonObject entry = new JsonObject();
            entry.addProperty("item", one.item());
            entry.addProperty("count", one.count());
            entry.addProperty("chance", one.chance());
            seasonalOut.add(entry);
        }
        reward.add("seasonal", seasonalOut);
        root.add("reward", reward);
        JsonObject visual = new JsonObject();
        visual.addProperty("border_particles", borderParticles);
        visual.addProperty("view_distance", borderViewDistance);
        visual.addProperty("boss_scale", bossScale);
        visual.addProperty("duel_boss_scale", duelBossScale);
        visual.addProperty("wall_color", wallColor);
        visual.addProperty("wall_opacity_percent", wallOpacityPercent);
        visual.addProperty("no_glow_in_zone", look.noGlowInZone());
        root.add("visual", visual);
        JsonObject musicJson = new JsonObject();
        musicJson.addProperty("enabled", music.enabled());
        musicJson.addProperty("boss_sound", music.bossSound());
        musicJson.addProperty("boss_seconds", music.bossSeconds());
        musicJson.addProperty("zone_sound", music.zoneSound());
        musicJson.addProperty("zone_seconds", music.zoneSeconds());
        musicJson.addProperty("volume", music.volume());
        root.add("music", musicJson);
        JsonObject domeJson = new JsonObject();
        domeJson.addProperty("enabled", dome.enabled());
        domeJson.addProperty("height", dome.height());
        domeJson.addProperty("detail", dome.detail());
        domeJson.addProperty("full", dome.full());
        root.add("dome", domeJson);
        JsonObject arenaOut = new JsonObject();
        arenaOut.addProperty("enabled", arena.enabled());
        arenaOut.addProperty("radius", arena.radius());
        root.add("arena", arenaOut);
        JsonObject dailyOut = new JsonObject();
        dailyOut.addProperty("enabled", daily.enabled());
        dailyOut.addProperty("time", daily.time());
        dailyOut.addProperty("zone", daily.zone());
        dailyOut.addProperty("late_start_minutes", daily.lateStartMinutes());
        com.google.gson.JsonArray warningsOut = new com.google.gson.JsonArray();
        daily.warningMinutes().forEach(warningsOut::add);
        dailyOut.add("warning_minutes", warningsOut);
        dailyOut.addProperty("max_players", daily.maxPlayers());
        com.google.gson.JsonArray dailyIds = new com.google.gson.JsonArray();
        daily.raidDefinitions().forEach(dailyIds::add);
        dailyOut.add("raid_definitions", dailyIds);
        com.google.gson.JsonArray tiersOut = new com.google.gson.JsonArray();
        daily.tiers().forEach(tiersOut::add);
        dailyOut.add("tiers", tiersOut);
        dailyOut.addProperty("duel_level", daily.duelLevel());
        dailyOut.addProperty("duel_health", daily.duelHealth());
        dailyOut.addProperty("wins_per_player", daily.winsPerPlayer());
        dailyOut.addProperty("min_players", daily.minPlayers());
        dailyOut.addProperty("grace_seconds", daily.graceSeconds());
        root.add("daily", dailyOut);
        JsonObject meteorOut = new JsonObject();
        meteorOut.addProperty("enabled", meteor.enabled());
        meteorOut.addProperty("min_minutes", meteor.minMinutes());
        meteorOut.addProperty("max_minutes", meteor.maxMinutes());
        meteorOut.addProperty("quiet_before_daily_minutes", meteor.quietBeforeDailyMinutes());
        meteorOut.addProperty("max_players", meteor.maxPlayers());
        meteorOut.addProperty("duel_level", meteor.duelLevel());
        meteorOut.addProperty("duel_health", meteor.duelHealth());
        meteorOut.addProperty("min_players", meteor.minPlayers());
        meteorOut.addProperty("grace_seconds", meteor.graceSeconds());
        com.google.gson.JsonArray sizesOut = new com.google.gson.JsonArray();
        for (Meteor.Size one : meteor.sizes()) {
            JsonObject entry = new JsonObject();
            entry.addProperty("id", one.id());
            entry.addProperty("weight", one.weight());
            entry.addProperty("wins_per_player", one.winsPerPlayer());
            entry.addProperty("lifetime_minutes", one.lifetimeMinutes());
            com.google.gson.JsonArray sizeTiers = new com.google.gson.JsonArray();
            one.tiers().forEach(sizeTiers::add);
            entry.add("tiers", sizeTiers);
            if (one.minPlayers() > 0) entry.addProperty("min_players", one.minPlayers());
            sizesOut.add(entry);
        }
        meteorOut.add("sizes", sizesOut);
        JsonObject seasonOut = new JsonObject();
        seasonOut.addProperty("min_minutes", meteor.season().minMinutes());
        seasonOut.addProperty("max_minutes", meteor.season().maxMinutes());
        seasonOut.addProperty("max_players", meteor.season().maxPlayers());
        JsonObject oddsOut = new JsonObject();
        JsonObject crowdsOut = new JsonObject();
        for (String id : List.of("small", "medium", "large")) {
            oddsOut.addProperty(id, meteor.season().weights().get(id));
            crowdsOut.addProperty(id, meteor.season().minPlayers().get(id));
        }
        seasonOut.add("weights", oddsOut);
        seasonOut.add("min_players", crowdsOut);
        JsonObject hitsOut = new JsonObject();
        new java.util.TreeMap<>(meteor.season().hitWeights()).forEach((level, weight) -> hitsOut.addProperty(String.valueOf(level), weight));
        seasonOut.add("hit_weights", hitsOut);
        meteorOut.add("season", seasonOut);
        root.add("meteor", meteorOut);
        return root;
    }

    /** {@code raid_definitions} as a list; the older single {@code raid_definition} string is still read. */
    private static List<String> definitions(JsonObject root, List<String> fallback) {
        if (root.has("raid_definitions") && !root.get("raid_definitions").isJsonNull()) {
            if (!root.get("raid_definitions").isJsonArray()) {
                throw new IllegalArgumentException("raid_definitions must be a list of ids");
            }
            List<String> ids = new ArrayList<>();
            for (var element : root.getAsJsonArray("raid_definitions")) {
                try {
                    ids.add(element.getAsString());
                } catch (RuntimeException ex) {
                    throw new IllegalArgumentException("raid_definitions must be a list of text ids");
                }
            }
            return ids;
        }
        if (root.has("raid_definition") && !root.get("raid_definition").isJsonNull()) {
            return List.of(str(root, "raid_definition", fallback.get(0)));
        }
        return fallback;
    }

    /** A list of whole numbers under {@code path}'s leaf key, or {@code fallback} when it is not there. */
    private static List<Integer> intList(JsonObject parent, String path, List<Integer> fallback) {
        String key = leaf(path);
        if (parent == null || !parent.has(key) || parent.get(key).isJsonNull()) return fallback;
        if (!parent.get(key).isJsonArray()) throw new IllegalArgumentException(path + " must be a list of numbers");
        List<Integer> values = new ArrayList<>();
        for (var element : parent.getAsJsonArray(key)) {
            try {
                values.add(element.getAsInt());
            } catch (RuntimeException ex) {
                throw new IllegalArgumentException(path + " must be a list of numbers");
            }
        }
        return values;
    }

    /** A list of text ids under {@code path}'s leaf key, or {@code fallback} when it is not there. */
    private static List<String> idList(JsonObject parent, String path, List<String> fallback) {
        String key = leaf(path);
        if (!parent.has(key) || parent.get(key).isJsonNull()) return fallback;
        if (!parent.get(key).isJsonArray()) throw new IllegalArgumentException(path + " must be a list of ids");
        List<String> out = new ArrayList<>();
        for (var element : parent.getAsJsonArray(key)) {
            try {
                out.add(element.getAsString());
            } catch (RuntimeException ex) {
                throw new IllegalArgumentException(path + " must be a list of text ids");
            }
        }
        return out;
    }

    private static JsonObject obj(JsonObject parent, String key) {
        if (!parent.has(key) || parent.get(key).isJsonNull()) return new JsonObject();
        if (!parent.get(key).isJsonObject()) throw new IllegalArgumentException(key + " must be an object");
        return parent.getAsJsonObject(key);
    }

    private static String leaf(String path) {
        int dot = path.lastIndexOf('.');
        return dot < 0 ? path : path.substring(dot + 1);
    }

    private static boolean bool(JsonObject parent, String path, boolean fallback) {
        String key = leaf(path);
        if (!parent.has(key) || parent.get(key).isJsonNull()) return fallback;
        try {
            return parent.get(key).getAsBoolean();
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException(path + " must be true or false");
        }
    }

    private static String str(JsonObject parent, String path, String fallback) {
        String key = leaf(path);
        if (!parent.has(key) || parent.get(key).isJsonNull()) return fallback;
        try {
            return parent.get(key).getAsString();
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException(path + " must be text");
        }
    }

    private static float num(JsonObject parent, String path, float fallback) {
        String key = leaf(path);
        if (!parent.has(key) || parent.get(key).isJsonNull()) return fallback;
        try {
            float value = parent.get(key).getAsFloat();
            if (!Float.isFinite(value)) throw new IllegalArgumentException(path + " must be a finite number");
            return value;
        } catch (NumberFormatException | ClassCastException | IllegalStateException ex) {
            throw new IllegalArgumentException(path + " must be a number");
        }
    }

    private static Optional<Instant> instant(JsonObject parent, String path) {
        String key = leaf(path);
        if (!parent.has(key) || parent.get(key).isJsonNull()) return Optional.empty();
        try {
            return Optional.of(Instant.parse(parent.get(key).getAsString()));
        } catch (DateTimeParseException | ClassCastException | IllegalStateException ex) {
            throw new IllegalArgumentException(path + " must be an ISO-8601 instant such as 2026-10-31T00:00:00Z");
        }
    }

    private static void require(boolean ok, String key, String rule) {
        if (!ok) throw new IllegalArgumentException(key + " " + rule);
    }
}
