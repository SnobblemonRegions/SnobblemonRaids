package com.cobbleraids.celestialboss;

import com.cobbleraids.worldboss.WorldBossConfig;
import com.cobbleraids.worldboss.WorldBossDaily;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Random;

/**
 * When a meteor falls and how big it is. Pure: every answer comes from the instant, the {@link WorldBossConfig.Meteor} settings, the daily boss's
 * schedule and the random source passed in, so the wait, the draw and the clash with the daily boss are tested without a server.
 */
public final class MeteorSchedule {
    private MeteorSchedule() {}

    /** The instant the next meteor may fall: {@code now} plus a wait drawn evenly between the configured least and most. */
    public static long nextArrival(long nowMillis, WorldBossConfig.Meteor meteor, Random random) {
        int span = meteor.maxMinutes() - meteor.minMinutes();
        long minutes = meteor.minMinutes() + (span == 0 ? 0 : random.nextInt(span + 1));
        return nowMillis + Duration.ofMinutes(minutes).toMillis();
    }

    /** A size drawn by weight. */
    public static WorldBossConfig.Meteor.Size pickSize(WorldBossConfig.Meteor meteor, Random random) {
        int total = meteor.sizes().stream().mapToInt(WorldBossConfig.Meteor.Size::weight).sum();
        int roll = random.nextInt(total);
        for (WorldBossConfig.Meteor.Size one : meteor.sizes()) {
            roll -= one.weight();
            if (roll < 0) return one;
        }
        return meteor.sizes().get(meteor.sizes().size() - 1);   // unreachable while the weights sum above zero
    }

    /**
     * Whether a meteor must wait for the daily boss: from {@code quietBeforeDailyMinutes} before a slot whose day has not run, until the late-start
     * window of that slot closes (the daily boss may still start in it). Yesterday's slot is checked too, so a late start past midnight is covered.
     * With the daily boss off it never clashes.
     */
    public static boolean clashesWithDaily(Instant now, WorldBossConfig.Meteor meteor, WorldBossConfig.Daily daily, boolean dailyOn, String lastDay) {
        if (!dailyOn) return false;
        LocalDate today = now.atZone(daily.zoneId()).toLocalDate();
        for (LocalDate date : List.of(today.minusDays(1), today, today.plusDays(1))) {
            if (date.toString().equals(lastDay)) continue;
            Instant slot = WorldBossDaily.slotOn(date, daily);
            Instant from = slot.minus(Duration.ofMinutes(meteor.quietBeforeDailyMinutes()));
            Instant until = slot.plus(Duration.ofMinutes(daily.lateStartMinutes()));
            if (!now.isBefore(from) && now.isBefore(until)) return true;
        }
        return false;
    }

    /**
     * Whether a meteor should fall now: the system draws its first wait when it first runs ({@code nextAtMillis} 0, answered by {@link #needsDraw}),
     * and a meteor falls once that wait is over, no boss is running and the daily boss is not due.
     */
    public static boolean due(long nowMillis, long nextAtMillis, boolean bossActive, boolean clashes) {
        return nextAtMillis > 0L && nowMillis >= nextAtMillis && !bossActive && !clashes;
    }

    /** What the season's calendar says about meteors at this moment. */
    public enum Calendar {
        /** Meteors fall by their waits. */
        OPEN,
        /** None may fall now: the last one is near, or has fallen, or the season is over. */
        CLOSED,
        /** The last meteor is due now. */
        LAST
    }

    /** The last meteor falls on the first day of the eleventh week, at six in the evening. */
    private static final int LAST_AFTER_DAYS = 70;
    private static final java.time.LocalTime LAST_AT = java.time.LocalTime.of(18, 0);
    /** A last meteor that could not fall on time (the server was down, a boss was up) may still fall this long after. */
    private static final Duration LAST_LATE = Duration.ofHours(6);

    /** When the last meteor of a season that opened at {@code startsAtMillis} falls, or 0 when the opening is not known. */
    public static long lastArrival(long startsAtMillis, java.time.ZoneId zone) {
        if (startsAtMillis <= 0L) return 0L;
        LocalDate opened = Instant.ofEpochMilli(startsAtMillis).atZone(zone).toLocalDate();
        return opened.plusDays(LAST_AFTER_DAYS).atTime(LAST_AT).atZone(zone).toInstant().toEpochMilli();
    }

    /**
     * @param lastArrival {@link #lastArrival}, 0 when not known
     * @param lastFallen  the last arrival whose meteor has fallen, 0 for none
     * @param stopped     the season itself says there are no more meteors; only asked when the last arrival is not known
     */
    public static Calendar calendar(long nowMillis, long lastArrival, long lastFallen, boolean stopped, WorldBossConfig.Meteor meteor) {
        if (lastArrival <= 0L) return stopped ? Calendar.CLOSED : Calendar.OPEN;
        int longest = meteor.sizes().stream().mapToInt(WorldBossConfig.Meteor.Size::lifetimeMinutes).max().orElse(0);
        if (nowMillis < lastArrival - Duration.ofMinutes(longest).toMillis()) return Calendar.OPEN;
        boolean due = nowMillis >= lastArrival && nowMillis < lastArrival + LAST_LATE.toMillis() && lastFallen != lastArrival;
        return due ? Calendar.LAST : Calendar.CLOSED;
    }

    /** The size of the last meteor: small, or the first one there is when no size is called that. */
    public static String lastSize(WorldBossConfig.Meteor meteor) {
        return meteor.size("small") != null ? "small" : meteor.sizes().get(0).id();
    }

    /** Whether the first wait has not been drawn yet (a fresh world, or a state saved before meteors existed). */
    public static boolean needsDraw(long nextAtMillis) { return nextAtMillis <= 0L; }
}
