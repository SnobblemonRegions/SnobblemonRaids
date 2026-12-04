package com.cobbleraids.veilclient;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class HiddenDuelLeaseTest {
    @Test void animationCannotRevealAnExactOwnedCopy() {
        var lease = new HiddenDuelLease(); var copy = UUID.randomUUID(); var showpiece = UUID.randomUUID();
        lease.accept(1, "arena", Set.of(copy), 100);
        assertTrue(lease.hidden(copy, "arena", 200));
        assertFalse(lease.hidden(showpiece, "arena", 200));
        assertFalse(lease.hidden(copy, "overworld", 200));
        assertFalse(lease.hidden(copy, "arena", 6100));
    }
    @Test void replacementRevokeAndReconnectCannotRetainOldCopies() {
        var lease = new HiddenDuelLease(); var first = UUID.randomUUID(); var second = UUID.randomUUID();
        lease.accept(2, "arena", Set.of(first), 100);
        lease.accept(3, "arena", Set.of(second), 200);
        lease.accept(2, "arena", Set.of(first), 300);
        assertFalse(lease.hidden(first, "arena", 300));
        assertTrue(lease.hidden(second, "arena", 300));
        lease.accept(4, "arena", Set.of(), 400);
        assertFalse(lease.hidden(second, "arena", 400));
        lease.clear(); lease.accept(1, "arena", Set.of(first), 500);
        assertTrue(lease.hidden(first, "arena", 500));
    }
}
