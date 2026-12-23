package com.cobbleraids.config;

import com.google.gson.JsonObject;

/**
 * The level cap a player needs before they may enter a raid, by the raid's tier, for any World Boss, and, while the season is on, for a
 * meteor by its size ({@code config/cobbleraids/entry_caps.json}). The cap stands for progress: the gym ladder raises it one badge at a time, the
 * Elite Four to 85 and the Champion to 100. Without a level cap mod every player reads as uncapped and nothing is locked; 0
 * opens an entry to everyone.
 */
public record EntryCaps(int starter, int powerhouse, int legendary, int mythical, int worldBoss,
                        int meteorSmall, int meteorMedium, int meteorLarge) {

    /** With the default meteor caps. */
    public EntryCaps(int starter, int powerhouse, int legendary, int mythical, int worldBoss) {
        this(starter, powerhouse, legendary, mythical, worldBoss, METEOR_SMALL, METEOR_MEDIUM, METEOR_LARGE);
    }

    public static final String FILE_NAME = "entry_caps.json";

    /** The cap after each of the eight badges. */
    private static final int[] BADGE_CAPS = {25, 32, 38, 45, 52, 58, 65, 70};
    private static final int ELITE_FOUR_CAP = 85;
    private static final int CHAMPION_CAP = 100;
    private static final int METEOR_SMALL = 25;
    private static final int METEOR_MEDIUM = 45;
    private static final int METEOR_LARGE = ELITE_FOUR_CAP;

    public EntryCaps {
        requireCap("starter", starter);
        requireCap("powerhouse", powerhouse);
        requireCap("legendary", legendary);
        requireCap("mythical", mythical);
        requireCap("world_boss", worldBoss);
        requireCap("meteor_small", meteorSmall);
        requireCap("meteor_medium", meteorMedium);
        requireCap("meteor_large", meteorLarge);
    }

    private static void requireCap(String name, int cap) {
        if (cap < 0 || cap > CHAMPION_CAP) {
            throw new IllegalArgumentException("entry_caps." + name + " must be 0 (open to all) to 100, got " + cap);
        }
    }

    public static EntryCaps defaults() {
        return new EntryCaps(38, 38, ELITE_FOUR_CAP, ELITE_FOUR_CAP, ELITE_FOUR_CAP);
    }

    public int requiredFor(RaidRarityTier tier) {
        return switch (tier) {
            case STARTER -> starter;
            case POWERHOUSE -> powerhouse;
            case LEGENDARY -> legendary;
            case MYTHICAL -> mythical;
        };
    }

    /** For a meteor by its size id; one with no size known asks for the most. */
    public int requiredForMeteor(String size) {
        return switch (size) {
            case "small" -> meteorSmall;
            case "medium" -> meteorMedium;
            default -> meteorLarge;
        };
    }

    /** Null when a player with this cap may enter, else what to tell them. {@code what} is plural: "Legendary raids". */
    public static String refusal(String what, int cap, int required) {
        if (cap >= required) return null;
        String step = stepFor(required);
        return what + " need a level cap of " + required + (step == null ? "" : " (" + step + ")") + ". Yours is " + cap + ".";
    }

    /** What raises a cap to {@code required}: "earn 3 badges". Null for a number that is no step of the ladder. */
    public static String stepFor(int required) {
        if (required == CHAMPION_CAP) return "beat the Champion";
        if (required == ELITE_FOUR_CAP) return "beat the Elite Four";
        for (int badge = 0; badge < BADGE_CAPS.length; badge++) {
            if (BADGE_CAPS[badge] == required) return "earn " + (badge + 1) + (badge == 0 ? " badge" : " badges");
        }
        return null;
    }

    /**
     * The level a boss fights at for a group whose best cap is {@code highestCap}. Only the two lower tiers come down, and only
     * when nobody in the group can reach the boss: one member who can keeps it where it is.
     */
    public static int fittedLevel(RaidRarityTier tier, int level, int highestCap) {
        boolean low = tier == RaidRarityTier.STARTER || tier == RaidRarityTier.POWERHOUSE;
        return low && highestCap < level ? Math.max(1, highestCap) : level;
    }

    /** Health for a boss lowered below its definition's level; any other boss keeps {@code health}. */
    public static long trimmedHealth(long health, int definitionLevel, int bossLevel) {
        if (definitionLevel <= 0 || bossLevel >= definitionLevel) return health;
        return Math.max(1L, Math.round(health * (bossLevel / (double) definitionLevel)));
    }

    public static EntryCaps fromJson(JsonObject root) {
        EntryCaps fallback = defaults();
        return new EntryCaps(read(root, "starter", fallback.starter), read(root, "powerhouse", fallback.powerhouse),
                read(root, "legendary", fallback.legendary), read(root, "mythical", fallback.mythical),
                read(root, "world_boss", fallback.worldBoss), read(root, "meteor_small", fallback.meteorSmall),
                read(root, "meteor_medium", fallback.meteorMedium), read(root, "meteor_large", fallback.meteorLarge));
    }

    private static int read(JsonObject root, String name, int fallback) {
        return root.has(name) ? root.get(name).getAsInt() : fallback;
    }

    public JsonObject toJson() {
        JsonObject root = new JsonObject();
        root.addProperty("starter", starter);
        root.addProperty("powerhouse", powerhouse);
        root.addProperty("legendary", legendary);
        root.addProperty("mythical", mythical);
        root.addProperty("world_boss", worldBoss);
        root.addProperty("meteor_small", meteorSmall);
        root.addProperty("meteor_medium", meteorMedium);
        root.addProperty("meteor_large", meteorLarge);
        return root;
    }
}
