package com.cobbleraids.finale;

import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * Spreads the opening of battles over the server's ticks: one is always opened, and another only while this tick has time left for it. A battle
 * takes 25 to 50 ms to open, nearly all of it inside the battle simulator, so forty of them open one a tick, in two seconds. Pure.
 */
final class OpenPace {

    /** What opening battles may use of one tick before the next has to wait. */
    static final long BUDGET_NANOS = 15_000_000L;

    private OpenPace() {}

    /**
     * @param next  who is next, or null when nobody is; asked again after each opening, so the order is the one of that moment
     * @param clock nanoseconds
     * @return how many were opened
     */
    static <T> int run(Supplier<T> next, Consumer<T> open, LongSupplier clock) {
        long start = clock.getAsLong();
        int opened = 0;
        do {
            T one = next.get();
            if (one == null) return opened;
            open.accept(one);
            opened++;
        } while (clock.getAsLong() - start < BUDGET_NANOS);
        return opened;
    }
}
