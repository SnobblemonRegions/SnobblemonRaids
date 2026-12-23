package com.cobbleraids.worldboss;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Who a meteor's shared fight is sized for, and whose place is given to somebody else. Two different questions:
 *
 * <ul>
 *   <li>A fighter <b>counts</b> toward the World Pool while in a duel, and for a while after their last hit (or after joining, if they have
 *       not hit yet). Standing at the crater does not count, so nobody who only watches makes the boss harder.</li>
 *   <li>A fighter <b>keeps their place</b> once they have dealt damage. One who has not, and has been away for {@link #AWAY_MILLIS}, gives it
 *       back.</li>
 * </ul>
 *
 * Pure: the caller says who is where. Times are wall-clock millis.
 */
public final class FighterPlaces {

    public static final long AWAY_MILLIS = 180_000L;

    /** The last hit, or the join when there has been none. */
    private final Map<UUID, Long> active = new ConcurrentHashMap<>();
    /** When each was last at the boss. */
    private final Map<UUID, Long> here = new ConcurrentHashMap<>();

    public void joined(UUID player, long now) {
        active.putIfAbsent(player, now);
        here.put(player, now);
    }

    public void hit(UUID player, long now) {
        active.put(player, now);
        here.put(player, now);
    }

    /** Their duel ended: they count for a while longer, so going in and out does not change the pool's size each time. */
    public void duelEnded(UUID player, long now) { active.put(player, now); }

    /** Called often for each place holder. One never seen before (a restart forgets) starts their time away and their time without a hit now. */
    public void seen(UUID player, boolean atTheBoss, long now) {
        active.putIfAbsent(player, now);
        if (atTheBoss) here.put(player, now);
        else here.putIfAbsent(player, now);
    }

    /** How many of {@code holders} the pool is sized for. */
    public int counting(Set<UUID> holders, Set<UUID> dueling, long now, long graceMillis) {
        return who(holders, dueling, now, graceMillis).size();
    }

    /** The holders the pool is sized for. */
    public Set<UUID> who(Set<UUID> holders, Set<UUID> dueling, long now, long graceMillis) {
        Set<UUID> counting = new LinkedHashSet<>();
        for (UUID player : holders) {
            Long last = active.get(player);
            if (dueling.contains(player) || (last != null && now - last <= graceMillis)) counting.add(player);
        }
        return counting;
    }

    /** The holders whose place is free again. They are forgotten here; the caller takes them off its list. */
    public List<UUID> release(Set<UUID> holders, Set<UUID> dealtDamage, Set<UUID> dueling, long now) {
        List<UUID> gone = new ArrayList<>();
        for (UUID player : holders) {
            if (dealtDamage.contains(player) || dueling.contains(player)) continue;
            Long last = here.get(player);
            if (last != null && now - last >= AWAY_MILLIS) gone.add(player);
        }
        for (UUID player : gone) {
            active.remove(player);
            here.remove(player);
        }
        return gone;
    }

    public void clear() {
        active.clear();
        here.clear();
    }
}
