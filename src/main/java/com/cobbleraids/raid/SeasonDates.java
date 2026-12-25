package com.cobbleraids.raid;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Set;

/**
 * The part of the season calendar this mod needs, read from the JSON AscensionLib answers with.
 *
 * @param running        the season is being played now: from its opening to the end of its finale
 * @param over           the season has ended
 * @param startsAtMillis when it opened (epoch millis), or 0 when that is not known
 * @param lastMeteorAtMillis when its last meteor falls (epoch millis), or 0 when that is not known
 * @param finaleAtMillis when the finale begins (epoch millis), or 0 when that is not known
 * @param encoreAtMillis when its second show begins (epoch millis), or 0 when that is not known
 */
public record SeasonDates(boolean running, boolean over, long startsAtMillis, long lastMeteorAtMillis, long finaleAtMillis,
                          long encoreAtMillis) {

    public static final SeasonDates NONE = new SeasonDates(false, false, 0L, 0L, 0L, 0L);
    /** The doors open half an hour before the show. */
    private static final long DOORS_MILLIS = 30 * 60_000L;
    /** For an AscensionLib that does not tell the second show: on the day after the finale at 2 pm in New York. */
    private static final ZoneId SHOW_ZONE = ZoneId.of("America/New_York");
    private static final LocalTime SECOND_SHOW = LocalTime.of(14, 0);
    private static final Set<String> RUNNING = Set.of("running", "quiet", "finale");

    /** Anything that cannot be read is no season. */
    public static SeasonDates parse(boolean enabled, String calendar) {
        if (!enabled || calendar == null || calendar.isBlank()) return NONE;
        try {
            JsonObject root = JsonParser.parseString(calendar).getAsJsonObject();
            String phase = root.has("phase") ? root.get("phase").getAsString() : "";
            long starts = root.has("startsAt") ? root.get("startsAt").getAsLong() : 0L;
            long last = root.has("lastMeteorAt") ? root.get("lastMeteorAt").getAsLong() : 0L;
            long finale = root.has("finaleAt") ? root.get("finaleAt").getAsLong() : 0L;
            long encore = root.has("encoreAt") ? root.get("encoreAt").getAsLong() : 0L;
            return new SeasonDates(RUNNING.contains(phase), "after".equals(phase), Math.max(0L, starts), Math.max(0L, last), Math.max(0L, finale), Math.max(0L, encore));
        } catch (RuntimeException unreadable) {
            return NONE;
        }
    }

    /** Whether something that begins at {@code from} and may last until {@code until} would still be there when the doors of a finale show open. */
    public boolean runsIntoShow(long from, long until) {
        long second = encoreAtMillis > 0L || finaleAtMillis <= 0L ? encoreAtMillis : Instant.ofEpochMilli(finaleAtMillis).atZone(SHOW_ZONE).toLocalDate().plusDays(1).atTime(SECOND_SHOW).atZone(SHOW_ZONE)
                .toInstant().toEpochMilli();
        for (long show : new long[] {finaleAtMillis, second}) {
            if (show <= 0L) continue;
            long doors = show - DOORS_MILLIS;
            if (from < doors && until > doors) return true;
        }
        return false;
    }
}
