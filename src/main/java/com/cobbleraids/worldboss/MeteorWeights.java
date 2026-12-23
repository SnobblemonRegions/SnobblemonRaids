package com.cobbleraids.worldboss;

import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

/**
 * How much a hit in a low level meteor duel counts for. A level 25 Pokemon hits a level 25 boss for far fewer points than a level 100 one
 * hits a level 100 boss, though both take the same slice of it. Multiplied by its weight, each takes the same slice of the shared World
 * Pool; divided by it, the pool is a health bar of the duel's own size.
 */
public final class MeteorWeights {

    private MeteorWeights() {}

    /**
     * Weight by duel level, from the damage formula with a typical move, training and items at each level cap (the season's {@code sim.py}).
     * First values: they are tuned in the config from what the damage logs say.
     */
    public static final Map<Integer, Float> DEFAULTS = Map.ofEntries(Map.entry(20, 11.82f), Map.entry(25, 9.33f), Map.entry(32, 7f),
            Map.entry(38, 5.37f), Map.entry(45, 4.22f), Map.entry(52, 3.26f), Map.entry(58, 2.76f), Map.entry(65, 2.3f), Map.entry(70, 1.98f),
            Map.entry(85, 1.36f), Map.entry(100, 1f));

    /** The weight of a hit in a duel at {@code level}: the table's own, a straight line between two entries, and the nearest one past its ends. */
    public static float weight(Map<Integer, Float> table, int level) {
        NavigableMap<Integer, Float> sorted = new TreeMap<>(table);
        if (sorted.isEmpty()) return 1f;
        Map.Entry<Integer, Float> below = sorted.floorEntry(level);
        Map.Entry<Integer, Float> above = sorted.ceilingEntry(level);
        if (below == null) return above.getValue();
        if (above == null || above.getKey().equals(below.getKey())) return below.getValue();
        float along = (level - below.getKey()) / (float) (above.getKey() - below.getKey());
        return below.getValue() + (above.getValue() - below.getValue()) * along;
    }

    /**
     * Whether what is left of the pool is nothing to a duel of this weight: under half a point on its bar. Dividing and multiplying back
     * leaves such slivers.
     */
    public static boolean nothingLeft(float left, float weight) {
        return left / Math.max(1f, weight) < 0.5f;
    }
}
