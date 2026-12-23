package com.cobbleraids.celestialboss;

import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * The order in which a fallen meteor is paid, so a crash or a library that is not ready costs nobody anything and pays nobody twice. Pure.
 *
 * <p>First AscensionLib settles the Star Cores, then the season counts the win, and only then is the fight marked paid and its loot handed out.
 * The first two know each meteor and player and do nothing the second time, so everything up to the mark may be run again. While AscensionLib is
 * installed but has no store open, nothing is paid and it is asked again: without a limit, because its store stays shut until an operator
 * repairs it, and paying without it would lose the cores for good.
 */
public final class MeteorPayout {

    /** What the payout needs of AscensionLib. None of these throw. */
    public interface Library {
        /** Not installed counts as ready: there is nothing to wait for. */
        boolean ready();
        /** What it answered for each player; empty when it is not installed, null when asking it failed. */
        Map<UUID, String> settle();
        /** @return false when a count could not be delivered */
        boolean count(Map<UUID, String> settled);
    }

    static final long WAIT_MILLIS = 1_000L;
    /** A library that is ready but fails is asked this often before the loot is paid without it, so one broken payment does not hold up everybody's. */
    static final int TRIES = 5;
    static final long RETRY_MILLIS = 10_000L;
    static final long SET_ASIDE_MILLIS = 600_000L;

    private UUID meteor;
    private boolean waiting;
    private long waitingSince;
    private long nextTryAt;
    private int failures;

    /** True while a payout waits for its next try. */
    public boolean waiting() { return waiting; }

    /** True when it has waited long enough: it is set aside, still owed, so that other bosses can come. */
    public boolean setAside(long now) { return waiting && now - waitingSince >= SET_ASIDE_MILLIS; }

    /** True when the last tries failed so often that this payout went on without a good answer. */
    public boolean gaveUp() { return failures >= TRIES; }

    /**
     * Pays, or puts it off.
     *
     * @param pay marks the fight paid and hands out its loot, given what AscensionLib answered
     * @return true when it was paid; false to call again later
     */
    public boolean attempt(UUID bossId, long now, Library library, Consumer<Map<UUID, String>> pay) {
        if (!bossId.equals(meteor)) {
            meteor = bossId;
            waitingSince = now;
            waiting = false;
            failures = 0;
        }
        if (waiting && now < nextTryAt && nextTryAt - now <= RETRY_MILLIS) return false;
        waiting = false;   // before anything that may throw: a payout that broke is not tried every second
        if (!library.ready()) return later(now + WAIT_MILLIS);
        Map<UUID, String> settled = library.settle();
        if (settled != null && settled.containsValue("DISABLED")) return later(now + WAIT_MILLIS);
        boolean accepted = settled != null && !settled.containsValue("REFUSED");
        if ((!accepted || !library.count(settled)) && ++failures < TRIES) return later(now + RETRY_MILLIS);
        Map<UUID, String> answers = settled == null ? Map.of() : settled;
        if (!accepted) library.count(answers);   // the last try: the win still counts
        pay.accept(answers);
        return true;
    }

    private boolean later(long at) {
        waiting = true;
        nextTryAt = at;
        return false;
    }
}
