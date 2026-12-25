package com.cobbleraids.finale;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * The finale show as AscensionLib tells it. That mod owns the beats, the times and the bar; this is only what the battles need to know of them.
 *
 * @param beat  the part of the show that runs now; empty when no show runs
 * @param round 1 to 3 in the beat {@code round}
 * @param size  the whole bar, in weighted damage
 * @param left  what is left of it
 * @param since when this part began, in millis; 0 when it was not told
 */
public record FinaleShow(String beat, int round, double size, double left, long since) {

    public static final FinaleShow NONE = new FinaleShow("", 0, 0, 0, 0L);
    /** The parts in the order they are played. */
    private static final java.util.List<String> ORDER = java.util.List.of("doors", "gather", "keepers", "round", "still", "ending", "party", "done");

    private static final int ROUNDS = 3;
    /** The bar's own formula (CHALLENGES 5), for an AscensionLib that tells only the share that is left. */
    private static final double FIGHTER_A_MINUTE = 1_700, CARRIER_A_MINUTE = 1_050, MINUTES = 4 * 0.6;

    /** Anything that cannot be read is no show. */
    public static FinaleShow parse(String json) {
        if (json == null || json.isBlank()) return NONE;
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            JsonElement beat = root.get("beat");
            if (beat == null || beat.isJsonNull() || beat.getAsString().isEmpty()) return NONE;
            int round = (int) number(root, "round", 0);
            double size = number(root, "size", 0);
            if (size < 1) {
                double people = Math.max(FIGHTER_A_MINUTE,
                        number(root, "fighters", 0) * FIGHTER_A_MINUTE + number(root, "carriers", 0) * CARRIER_A_MINUTE);
                size = Math.max(1, ROUNDS + 1 - round) * MINUTES * people;
            }
            double left = number(root, "left", number(root, "bar", 1) * size);
            return new FinaleShow(beat.getAsString(), round, size, Math.clamp(left, 0, size), (long) number(root, "since", 0));
        } catch (RuntimeException unreadable) {
            return NONE;
        }
    }

    private static double number(JsonObject root, String name, double otherwise) {
        JsonElement value = root.get(name);
        if (value == null || value.isJsonNull()) return otherwise;
        double read = value.getAsDouble();
        return Double.isFinite(read) ? read : otherwise;
    }

    /** From the opening of the doors to the end of the party. */
    public boolean running() { return !beat.isEmpty() && !beat.equals("done"); }

    /** The show itself: nothing else is announced. While the doors open, half an hour before, the server goes on as always. */
    public boolean quiet() { return running() && !beat.equals("doors"); }

    public boolean inRound() { return beat.equals("round") && round > 0; }

    /**
     * Whether this answer can only come from another show than {@code before}, although both run: a show never goes back, and a part of it begins
     * once. Staff may stop a show and open the next in the same moment, so that nobody ever hears of the end of the first.
     */
    boolean isAnotherShowThan(FinaleShow before) {
        if (!running() || !before.running()) return false;
        int now = place(), then = before.place();
        if (now < 0 || then < 0) return false;   // a part this mod does not know says nothing
        return now < then || now == then && since > 0 && before.since > 0 && since != before.since;
    }

    /** Where in the show this is; below 0 for a part that is not known. */
    private int place() {
        int part = ORDER.indexOf(beat);
        return part < 0 ? -1 : part * 10 + (inRound() ? round : 0);
    }

    /** Whether people may say now that they want to battle. */
    public boolean mayJoin() { return beat.equals("gather") || beat.equals("keepers") || inRound(); }
}
