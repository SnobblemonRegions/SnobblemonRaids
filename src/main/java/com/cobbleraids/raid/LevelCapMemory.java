package com.cobbleraids.raid;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

/**
 * What a player's level cap is when the level cap mod is installed but may fail to answer. A failed read never opens anything: that player
 * keeps the last cap that was read for them, or the lowest one, and the next question is asked again as if nothing had happened. Nobody
 * else is affected.
 */
final class LevelCapMemory {

    /** The cap everybody starts with: what a player counts as when their cap has never been read. */
    static final int LOWEST = 20;
    static final long LOG_EVERY_MILLIS = 60_000L;

    private final Map<UUID, Integer> lastGood = new ConcurrentHashMap<>();
    private boolean logged;
    private long loggedAt;

    /** @param log told of a failed read, at most once a minute: the failure and the cap used instead */
    int read(UUID player, Callable<Integer> source, long nowMillis, BiConsumer<Throwable, Integer> log) {
        Throwable failure;
        try {
            Integer cap = source.call();
            if (cap != null && cap > 0) {
                lastGood.put(player, cap);
                return cap;
            }
            failure = new IllegalStateException("the cap read as " + cap);
        } catch (Exception | LinkageError ex) {
            failure = ex;
        }
        int used = lastGood.getOrDefault(player, LOWEST);
        if (mayLog(nowMillis)) log.accept(failure, used);
        return used;
    }

    private synchronized boolean mayLog(long nowMillis) {
        if (logged && nowMillis - loggedAt < LOG_EVERY_MILLIS) return false;
        logged = true;
        loggedAt = nowMillis;
        return true;
    }

    void clear() { lastGood.clear(); }
}
