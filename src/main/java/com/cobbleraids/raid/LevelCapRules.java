package com.cobbleraids.raid;

import java.util.List;
import java.util.function.ToIntFunction;

/**
 * Who is fielded under a player's level cap. Raid battles are started without Cobblemon's pre-start event, so the level cap's
 * own sit-out never sees them and the raid has to apply the rule when it builds the team.
 */
public final class LevelCapRules {

    /** The cap when no level cap mod is installed. */
    public static final int NONE = Integer.MAX_VALUE;

    private LevelCapRules() {}

    /** One party member, as far as the cap cares. */
    public record Member(int level, boolean fainted) {}

    /** The members at or below the cap, in team order. */
    public static <T> List<T> fielded(List<T> team, ToIntFunction<T> level, int cap) {
        return team.stream().filter(member -> level.applyAsInt(member) <= cap).toList();
    }

    /**
     * Why this party cannot field anybody on account of the cap, or null when somebody can fight or the cap is not the reason
     * (an empty or wholly fainted party has its own refusal).
     */
    public static String refusal(List<Member> party, int cap) {
        if (party.isEmpty() || party.stream().anyMatch(member -> canFight(member, cap))) return null;
        if (party.stream().allMatch(member -> member.level() > cap)) return allAboveMessage(cap);
        // Healthy Pokemon are left, but every one of them is above the cap.
        return party.stream().anyMatch(member -> !member.fainted())
                ? "No Pokemon at or below your level cap (" + cap + ") can fight. Heal them first." : null;
    }

    /** Healthy and within the cap. */
    public static boolean canFight(Member member, int cap) {
        return !member.fainted() && member.level() <= cap;
    }

    public static String satOutMessage(int count, int cap) {
        return count + " Pokemon above your level cap (" + cap + ") sit out this battle.";
    }

    public static String allAboveMessage(int cap) {
        return "Every Pokemon in your party is above your level cap (" + cap + ").";
    }
}
