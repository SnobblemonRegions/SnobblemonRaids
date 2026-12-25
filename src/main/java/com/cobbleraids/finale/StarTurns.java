package com.cobbleraids.finale;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Whose turn it is to battle the star. People say once that they want to, and stay in line for the whole show. A round has a fixed number of
 * places. They go to whoever has battled least in this show, then to whoever asked first, and a place that becomes free goes to the next at once.
 *
 * <p>Whoever faints or runs is out until the next round, so with more people than places everybody comes round. Pure: the caller says who can
 * battle now, and opens and closes the battles. Times are millis.
 */
final class StarTurns {

    /** Someone who has a place and does nothing for this long loses it, but only to somebody who has battled less. */
    static final long IDLE_MILLIS = 90_000L;
    static final long RETRY_MILLIS = 5_000L;

    enum End {
        /** The team fainted, or the player ran: out until the next round. */
        OUT,
        /** They logged out or walked away: they may come back in the same round, behind those who have battled less. */
        AWAY,
        /** The battle never opened, or stopped by itself: tried again in a moment. */
        FAILED
    }

    private final int places;
    /** In the order they asked. */
    private final Set<UUID> line = new LinkedHashSet<>();
    private final Map<UUID, Integer> battles = new HashMap<>();
    /** Who has a place in this round, with the time of their last hit (or of getting the place). */
    private final Map<UUID, Long> holders = new HashMap<>();
    private final Set<UUID> out = new HashSet<>();
    private final Map<UUID, Long> notBefore = new HashMap<>();

    StarTurns(int places) { this.places = places; }

    /** @return false when they were in line already */
    boolean join(UUID player) {
        notBefore.remove(player);
        return line.add(player);
    }

    /** Out of the line. A place they have is given up by {@link #ended}, when their battle is closed. */
    boolean quit(UUID player) { return line.remove(player); }

    boolean inLine(UUID player) { return line.contains(player); }
    boolean hasPlace(UUID player) { return holders.containsKey(player); }
    boolean isOut(UUID player) { return out.contains(player); }
    int battles(UUID player) { return battles.getOrDefault(player, 0); }
    int taken() { return holders.size(); }
    int waiting() { return (int) line.stream().filter(this::waits).count(); }

    /** A new round: every place is free and everybody may battle again. */
    void newRound() {
        holders.clear();
        out.clear();
        notBefore.clear();
    }

    /**
     * Gives free places away.
     * @param ready whether somebody could start a battle this moment; who cannot is passed over and stays in line
     * @param most  how many places to give in this call at most
     * @return who has a place now and did not before; the caller opens their battle, or says {@link End#FAILED}
     */
    List<UUID> next(Predicate<UUID> ready, long now, int most) {
        int free = Math.min(most, places - holders.size());
        if (free <= 0 || line.isEmpty()) return List.of();
        List<UUID> chosen = new ArrayList<>();
        for (UUID player : inOrder(now)) {
            if (chosen.size() >= free) break;
            if (ready.test(player)) chosen.add(player);
        }
        for (UUID player : chosen) holders.put(player, now);
        return chosen;
    }

    /** The place holders who do nothing while somebody who has battled less could take over. The caller closes their battles, as {@link End#OUT}. */
    List<UUID> idle(Predicate<UUID> ready, long now) {
        if (holders.size() < places) return List.of();
        List<UUID> idle = new ArrayList<>(holders.keySet());
        idle.removeIf(player -> now - holders.get(player) < IDLE_MILLIS);
        if (idle.isEmpty()) return idle;
        List<UUID> next = inOrder(now).stream().filter(ready).toList();
        List<UUID> gone = new ArrayList<>();
        for (UUID player : idle) {
            if (gone.size() < next.size() && battles(next.get(gone.size())) < battles(player)) gone.add(player);
        }
        return gone;
    }

    private boolean waits(UUID player) { return !holders.containsKey(player) && !out.contains(player); }

    private List<UUID> inOrder(long now) {
        // Stable, so equal ones keep the order they asked in.
        return line.stream().filter(player -> waits(player) && notBefore.getOrDefault(player, Long.MIN_VALUE) <= now)
                .sorted(Comparator.comparingInt(this::battles)).toList();
    }

    /** Their battle is open: this is their turn, however it ends. */
    void opened(UUID player, long now) {
        battles.merge(player, 1, Integer::sum);
        holders.put(player, now);
    }

    void hit(UUID player, long now) { holders.computeIfPresent(player, (id, last) -> now); }

    /** Their battle is over, or never opened: the place is free. */
    void ended(UUID player, End end, long now) {
        if (holders.remove(player) == null) return;
        if (end == End.OUT) out.add(player);
        else if (end == End.FAILED) notBefore.put(player, now + RETRY_MILLIS);
    }

    /** The show is over. */
    void clear() {
        newRound();
        line.clear();
        battles.clear();
    }
}
