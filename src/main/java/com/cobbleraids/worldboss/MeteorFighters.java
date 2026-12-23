package com.cobbleraids.worldboss;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * What is remembered about each player of a meteor's fight: the level cap they joined with, how much they fought, and whether they used their
 * star ride. Saved with the fight, so a restart, a badge earned half way or a player who is offline at the payout changes nothing.
 */
public final class MeteorFighters {

    /** From this cap on a meteor pays and counts as it always has. */
    public static final int FULL_CAP = 85;
    /** The highest cap there is; what a player without any counts as. */
    public static final int TOP_CAP = 100;
    static final int FOUGHT_HITS = 5;
    static final int FOUGHT_SECONDS = 60;

    /** @param cap the cap at the first join, 0 while they have not joined (they may have ridden here only) */
    public record Entry(int cap, int hits, int seconds, boolean rode, boolean returned) {
        static final Entry NEW = new Entry(0, 0, 0, false, false);
    }

    private final Map<UUID, Entry> entries = new LinkedHashMap<>();

    /** Saves the cap of a first join; later joins keep it. Any cap above the top one (no level cap mod) is the top one. */
    public synchronized void join(UUID player, int cap) {
        Entry old = entries.getOrDefault(player, Entry.NEW);
        if (old.cap() == 0) entries.put(player, new Entry(Math.clamp(cap, 1, TOP_CAP), old.hits(), old.seconds(), old.rode(), old.returned()));
    }

    /** The cap this player fights with: the saved one, or {@code current} before they have joined. */
    public synchronized int cap(UUID player, int current) {
        Entry entry = entries.get(player);
        return entry == null || entry.cap() == 0 ? Math.clamp(current, 1, TOP_CAP) : entry.cap();
    }

    public synchronized void hit(UUID player) {
        Entry old = entries.getOrDefault(player, Entry.NEW);
        entries.put(player, new Entry(old.cap(), old.hits() + 1, old.seconds(), old.rode(), old.returned()));
    }

    /** One more second in a duel. */
    public synchronized void second(UUID player) {
        Entry old = entries.getOrDefault(player, Entry.NEW);
        entries.put(player, new Entry(old.cap(), old.hits(), old.seconds() + 1, old.rode(), old.returned()));
    }

    public synchronized void rode(UUID player) {
        Entry old = entries.getOrDefault(player, Entry.NEW);
        entries.put(player, new Entry(old.cap(), old.hits(), old.seconds(), true, old.returned()));
    }

    public synchronized void returned(UUID player) {
        Entry old = entries.getOrDefault(player, Entry.NEW);
        entries.put(player, new Entry(old.cap(), old.hits(), old.seconds(), old.rode(), true));
    }

    public synchronized boolean hasRidden(UUID player) { return entries.getOrDefault(player, Entry.NEW).rode(); }

    /** They came by star ride and have not gone back yet. */
    public synchronized boolean mayGoBack(UUID player) {
        Entry entry = entries.getOrDefault(player, Entry.NEW);
        return entry.rode() && !entry.returned();
    }

    /** One minute in duels or five hits: enough for the smallest part, however strong the others were. */
    public synchronized boolean fought(UUID player) {
        Entry entry = entries.getOrDefault(player, Entry.NEW);
        return entry.hits() >= FOUGHT_HITS || entry.seconds() >= FOUGHT_SECONDS;
    }

    /** The saved caps of {@code players}; one who somehow never joined counts as below every step. */
    public synchronized Map<UUID, Integer> caps(Collection<UUID> players) {
        Map<UUID, Integer> out = new LinkedHashMap<>();
        for (UUID id : players) out.put(id, cap(id, 1));
        return out;
    }

    /** A copy, for saving. */
    public synchronized Map<UUID, Entry> entries() { return new LinkedHashMap<>(entries); }

    public synchronized void restore(UUID player, Entry entry) { entries.put(player, entry); }

    public synchronized void clear() { entries.clear(); }
}
