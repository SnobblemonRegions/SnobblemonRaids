package com.cobbleraids.raid;

import com.cobbleraids.RaidLog;
import com.google.gson.JsonObject;
import java.lang.reflect.Method;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;

/**
 * What this mod asks and tells the season. Two optional mods are reached by reflection, with nothing but {@code java.*} types and the
 * player: AscensionLib keeps the calendar and the counters, SnobblemonServer listens to facts for the player's guide. When either is
 * missing its half does nothing: there is no season, and everything runs as it always has.
 */
public final class SeasonLink {

    private static final String SEASON = "com.ascensionlib.season.AscensionSeason";
    private static final String FACTS = "net.snobblemon.server.season.SeasonFacts";
    private static final long DATES_MILLIS = 1_000L;

    /** One static method of another mod: looked up once, given up on for good when it is not there, and logged once when it fails. */
    private static final class Call {
        private final String type;
        private final String name;
        private final Class<?>[] parameters;
        private boolean looked;
        private boolean failed;
        private boolean threw;
        private Method method;

        Call(String type, String name, Class<?>... parameters) {
            this.type = type;
            this.name = name;
            this.parameters = parameters;
        }

        /** The answer, or {@code absent} when the method is missing or threw. */
        synchronized Object ask(Object absent, Object... arguments) {
            if (!looked) {
                looked = true;
                method = PartnerMethod.find(type.equals(FACTS) ? "SnobblemonServer" : "AscensionLib", type, name, parameters);
            }
            threw = false;
            if (method == null) return absent;
            try {
                Object answer = method.invoke(null, arguments);
                return answer == null ? absent : answer;
            } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
                threw = true;
                if (!failed) RaidLog.error("The season's " + name + " failed; it is asked again but not logged again", ex);
                failed = true;
                return absent;
            }
        }

        /** For a method that answers whether it worked, or nothing. @return false when it is there and threw, or answered no */
        synchronized boolean tell(Object... arguments) {
            return !Boolean.FALSE.equals(ask(null, arguments)) && !threw;
        }
    }

    private static final Call ENABLED = new Call(SEASON, "enabled");
    private static final Call CALENDAR = new Call(SEASON, "calendar");
    private static final Call FINALE_DAY = new Call(SEASON, "isFinaleDay");
    private static final Call METEORS_STOPPED = new Call(SEASON, "meteorsStopped");
    private static final Call COUNT = new Call(SEASON, "count", String.class, UUID.class, String.class, String.class, int.class);
    private static final Call FINALE_SHOW = new Call(SEASON, "finaleShow");
    private static final Call FINALE_HIT = new Call(SEASON, "finaleHit", UUID.class, double.class);
    private static final Call POST = new Call(FACTS, "post", ServerPlayer.class, String.class, String.class);

    private static SeasonDates dates = SeasonDates.NONE;
    private static boolean enabled;
    private static long datesReadAt;

    private SeasonLink() {}

    /** The season's dates, read again at most once a second. */
    public static synchronized SeasonDates dates() {
        long now = System.currentTimeMillis();
        if (now - datesReadAt >= DATES_MILLIS || now < datesReadAt) {
            datesReadAt = now;
            enabled = Boolean.TRUE.equals(ENABLED.ask(false));
            dates = enabled ? SeasonDates.parse(true, String.valueOf(CALENDAR.ask(""))) : SeasonDates.NONE;
        }
        return dates;
    }

    /** Whether the season is being played now. Everything a player could notice asks this first. */
    public static boolean on() { return dates().running(); }

    /** The one Saturday no daily World Boss runs. Never, without the season. */
    public static boolean isFinaleDay() { return Boolean.TRUE.equals(FINALE_DAY.ask(false)); }

    public static boolean meteorsStopped() { return Boolean.TRUE.equals(METEORS_STOPPED.ask(false)); }

    /** The finale's show as JSON; {@code {}} while none runs. Asked whenever the season is switched on, so that staff can test it in any week. */
    public static synchronized String finaleShow() {
        dates();
        return enabled ? String.valueOf(FINALE_SHOW.ask("{}")) : "{}";
    }

    /** One hit on the finale's star, weighted as an early meteor's is. */
    public static void finaleHit(UUID player, double weighted) { FINALE_HIT.ask(null, player, weighted); }

    /** The dates are read again at the next question, for when AscensionLib may have opened its store only now. */
    public static synchronized void lookAgain() { datesReadAt = 0L; }

    /**
     * Counts something a player did, once for each operation id however often it is sent.
     * @return false when AscensionLib failed to take it; true also when there is no season to count for
     */
    public static boolean count(String operationId, UUID player, String counter, String mark, int amount) {
        return !on() || COUNT.tell(operationId, player, counter, mark, amount);
    }

    /** Tells the guide a fact. It never pays anything, so losing one costs a hint at most. */
    public static void post(ServerPlayer player, String fact, JsonObject fields) {
        if (player != null && on()) POST.ask(null, player, fact, fields == null ? "{}" : fields.toString());
    }

    /** A raid or boss kept out by the player's level cap; {@code gate} is what was closed, and {@code required} the cap that opens it. */
    public static void capRefused(ServerPlayer player, String gate, int required) {
        JsonObject fields = new JsonObject();
        fields.addProperty("gate", gate);
        String step = com.cobbleraids.config.EntryCaps.stepFor(required);
        if (step != null) fields.addProperty("need", step);
        post(player, "cap.refused", fields);
    }

    public static void post(ServerPlayer player, String fact) { post(player, fact, null); }
}
