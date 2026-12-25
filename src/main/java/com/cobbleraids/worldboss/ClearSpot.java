package com.cobbleraids.worldboss;

import java.util.ArrayList;
import java.util.List;

/**
 * Where a boss that its player should see may stand: free ground {@link #TALL} blocks high and as wide as the boss, with nothing between it and
 * the player's eyes. It looks at the same places as {@link WorldBossDuelSpot} (never nearer than its {@code NEAREST}), those in front of the
 * player first, and at the heights nearest to the player's own, so a roof above does not matter. Pure: the world is asked through
 * {@link Ground}.
 */
final class ClearSpot {

    interface Ground {
        /** Whether a body fits here: the block is loaded, no fluid, and nothing stands in it but a carpet. */
        boolean free(int x, int y, int z);
        /** Whether something can stand on top of this block. */
        boolean holds(int x, int y, int z);
        /** Whether the player sees this point. */
        boolean seen(double x, double y, double z);
    }

    static final int TALL = 3;
    private static final double HALF_WIDTH = 0.9;
    private static final int[] STEPS = {0, 1, -1, 2, -2};
    /** cos 50 degrees: what is on the player's screen. */
    private static final double IN_FRONT = 0.64;

    private ClearSpot() {}

    /** @return x, y, z, or null when no place is free. One that is seen comes before one that is only free. */
    static double[] find(double x, double y, double z, double lookX, double lookZ, Ground ground) {
        if (!Double.isFinite(y)) return null;
        double length = Math.hypot(lookX, lookZ);
        List<double[]> front = new ArrayList<>(), rest = new ArrayList<>();
        for (double[] at : WorldBossDuelSpot.candidates(x, z, lookX, lookZ)) {
            double ahead = ((at[0] - x) * lookX + (at[1] - z) * lookZ) / (length * Math.hypot(at[0] - x, at[1] - z));
            (ahead >= IN_FRONT ? front : rest).add(at);   // no look at all is NaN, and nothing is in front
        }
        double[] unseen = null;
        int feet = (int) Math.floor(y);
        for (List<double[]> places : List.of(front, rest)) {
            // The player's own height everywhere first: beside a hedge comes before on top of it.
            for (int step : STEPS) {
                for (double[] place : places) {
                    int at = feet + step;
                    if (!stands(place[0], at, place[1], ground)) continue;
                    double[] spot = {place[0], at, place[1]};
                    if (ground.seen(place[0], at + TALL / 2.0, place[1])) return spot;
                    if (unseen == null) unseen = spot;
                }
            }
        }
        return unseen;
    }

    private static boolean stands(double x, int y, double z, Ground ground) {
        if (!ground.holds((int) Math.floor(x), y - 1, (int) Math.floor(z))) return false;
        for (int bx = (int) Math.floor(x - HALF_WIDTH); bx <= (int) Math.floor(x + HALF_WIDTH); bx++) {
            for (int bz = (int) Math.floor(z - HALF_WIDTH); bz <= (int) Math.floor(z + HALF_WIDTH); bz++) {
                for (int up = 0; up < TALL; up++) if (!ground.free(bx, y + up, bz)) return false;
            }
        }
        return true;
    }
}
