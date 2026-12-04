package com.cobbleraids.veilclient;

import java.util.Set;
import java.util.UUID;

/** Wall-clock lease remains independent of native send-out animation visibility. */
public final class HiddenDuelLease {
    private long sequence = -1, received;
    private String dimension = "";
    private Set<UUID> copies = Set.of();
    public void accept(long next, String level, Set<UUID> ids, long now) {
        if (next <= sequence) return;
        sequence = next; dimension = level; copies = Set.copyOf(ids); received = now;
    }
    public boolean hidden(UUID id, String level, long now) {
        return now >= received && now - received < 6000 && dimension.equals(level) && copies.contains(id);
    }
    public void clear() { sequence = -1; copies = Set.of(); dimension = ""; }
}
