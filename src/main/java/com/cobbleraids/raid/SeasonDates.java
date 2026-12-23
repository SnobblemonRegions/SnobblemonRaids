package com.cobbleraids.raid;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.Set;

/**
 * The part of the season calendar this mod needs, read from the JSON AscensionLib answers with.
 *
 * @param running        the season is being played now: from its opening to the end of its finale
 * @param startsAtMillis when it opened (epoch millis), or 0 when that is not known
 */
public record SeasonDates(boolean running, long startsAtMillis) {

    public static final SeasonDates NONE = new SeasonDates(false, 0L);
    private static final Set<String> RUNNING = Set.of("running", "quiet", "finale");

    /** Anything that cannot be read is no season. */
    public static SeasonDates parse(boolean enabled, String calendar) {
        if (!enabled || calendar == null || calendar.isBlank()) return NONE;
        try {
            JsonObject root = JsonParser.parseString(calendar).getAsJsonObject();
            String phase = root.has("phase") ? root.get("phase").getAsString() : "";
            long starts = root.has("startsAt") ? root.get("startsAt").getAsLong() : 0L;
            return new SeasonDates(RUNNING.contains(phase), Math.max(0L, starts));
        } catch (RuntimeException unreadable) {
            return NONE;
        }
    }
}
