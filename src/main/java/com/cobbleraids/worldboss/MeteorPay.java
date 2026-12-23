package com.cobbleraids.worldboss;

/** What one fighter of a meteor gets from this mod while the season is on. Pure. */
public enum MeteorPay {
    /** As every meteor pays: the World Boss's loot, and Raid Points by the boss's tier. */
    FULL,
    /** A starter raid's loot and Raid Points, for a level cap below {@link MeteorFighters#FULL_CAP}. */
    EARLY,
    NONE;

    /**
     * @param answer  what AscensionLib said when it paid the Star Cores, or null when it said nothing (not installed, failed, or too old)
     * @param share   this fighter's part of the damage, 0 to 1
     * @param players how many share the pay
     * @param fought  they fought for long enough ({@link MeteorFighters#fought})
     */
    public static MeteorPay of(String answer, int cap, double share, int players, boolean fought) {
        if (cap >= MeteorFighters.FULL_CAP) return FULL;
        if (answer != null) {
            switch (answer) {
                case "EARLY", "EARLY_FULL", "GRANTED", "CORES_FULL", "ALREADY_GRANTED" -> { return EARLY; }
                case "TOO_SMALL" -> { return NONE; }
                default -> { }   // the cores were not paid (switched off, a conflict): the raid reward does not depend on them
            }
        }
        return fought || fairPart(share, players) ? EARLY : NONE;
    }

    /** At least a quarter of an even part, the least a shared fight pays for. */
    public static boolean fairPart(double share, int players) {
        return share > 0 && (players <= 1 || share * players >= 0.25);
    }

    /** What the player's guide is told: the early answers are the ordinary ones to it, and anything else is nothing to tell. */
    public static String told(String answer) {
        if (answer == null) return null;
        return switch (answer) {
            case "EARLY", "GRANTED", "ALREADY_GRANTED" -> "GRANTED";
            case "EARLY_FULL", "CORES_FULL" -> "CORES_FULL";
            case "TOO_SMALL" -> "TOO_SMALL";
            default -> null;
        };
    }
}
