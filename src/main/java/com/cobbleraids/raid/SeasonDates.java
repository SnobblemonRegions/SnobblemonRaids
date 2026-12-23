package com.cobbleraids.raid;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.Set;

/**
 * The part of the season calendar this mod needs, read from the JSON AscensionLib answers with.
 *
 * @param running        the season is being played now: from its opening to the end of its finale
 * @param over           the season has ended
 * @param startsAtMillis when it opened (epoch millis), or 0 when that is not known
 * @param lastMeteorAtMillis when its last meteor falls (epoch millis), or 0 when that is not known
 */
public record SeasonDates(boolean running, boolean over, long startsAtMillis, long lastMeteorAtMillis) {

    public static final SeasonDates NONE = new SeasonDates(false, false, 0L, 0L);
    private static final Set<String> RUNNING = Set.of("running", "quiet", "finale");

    /** Anything that cannot be read is no season. */
    public static SeasonDates parse(boolean enabled, String calendar) {
        if (!enabled || calendar == null || calendar.isBlank()) return NONE;
        try {
            JsonObject root = JsonParser.parseString(calendar).getAsJsonObject();
            String phase = root.has("phase") ? root.get("phase").getAsString() : "";
            long starts = root.has("startsAt") ? root.get("startsAt").getAsLong() : 0L;
            long last = root.has("lastMeteorAt") ? root.get("lastMeteorAt").getAsLong() : 0L;
            return new SeasonDates(RUNNING.contains(phase), "after".equals(phase), Math.max(0L, starts), Math.max(0L, last));
        } catch (RuntimeException unreadable) {
            return NONE;
        }
    }
}
