package com.cobbleraids.story;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Where a story opponent without a place of its own may stand: on real floor near the player's height, with room for its body, in plain sight
 * of the player and in the same room, which means the player could walk there. First four to seven blocks ahead, then to the sides and behind,
 * then closer. Pure: the world is asked through {@link Ground}. With no such spot there is none, and never one behind a wall.
 *
 * <p>No spot is nearer than {@link #NEAREST}, because Cobblemon divides by the distance between the player and the opponent.
 */
final class StorySpot {

    interface Ground {
        /** Whether a body fits in this block: loaded, no fluid, nothing in it but a carpet. */
        boolean free(int x, int y, int z);
        /** Whether this block has a top to stand on, at its full height. */
        boolean floor(int x, int y, int z);
        /** Whether the player's eyes reach this point. */
        boolean seen(double x, double y, double z);
        /** Whether somebody stands where a body with its feet at this point would be. */
        boolean taken(double x, double y, double z);
    }

    static final double NEAREST = 1.5;
    private static final double[] RINGS = {5, 4, 6, 7};
    private static final double[] CLOSE_RINGS = {3, 2};
    private static final double[] AHEAD = {0, 20, -20, 40, -40};
    private static final double[] ASIDE = {65, -65, 90, -90, 120, -120, 150, -150, 180};
    private static final int[] STEPS = {0, 1, -1};
    /** How far the player is thought to walk round things, in blocks to each side. */
    private static final int ROOM = 9;

    private StorySpot() {}

    /**
     * @param width  of the opponent's body
     * @param height of the opponent's body
     * @return x, y, z of its feet, or null when it can stand nowhere
     */
    static double[] find(double x, double y, double z, double lookX, double lookZ, double width, double height, Ground ground) {
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) return null;
        double length = Math.hypot(lookX, lookZ);
        boolean looks = Double.isFinite(length) && length > 1.0e-6;
        double fx = looks ? lookX / length : 1, fz = looks ? lookZ / length : 0;
        Set<Long> room = room((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z), ground);
        if (room.isEmpty()) return null;

        List<int[]> columns = new ArrayList<>();
        for (double[][] group : new double[][][] {{RINGS, AHEAD}, {RINGS, ASIDE}, {CLOSE_RINGS, AHEAD}, {CLOSE_RINGS, ASIDE}}) {
            for (double ring : group[0]) {
                for (double turn : group[1]) {
                    double cos = Math.cos(Math.toRadians(turn)), sin = Math.sin(Math.toRadians(turn));
                    columns.add(new int[] {(int) Math.floor(x + (fx * cos - fz * sin) * ring), (int) Math.floor(z + (fx * sin + fz * cos) * ring)});
                }
            }
        }
        int feet = (int) Math.floor(y);
        for (int[] column : columns) {
            // The middle of the block, so a body one block wide fits between two walls.
            double sx = column[0] + 0.5, sz = column[1] + 0.5;
            if (Math.hypot(sx - x, sz - z) < NEAREST) continue;
            for (int step : STEPS) {
                int sy = feet + step;
                if (!room.contains(key(column[0], sy, column[1])) || !fits(sx, sy, sz, width, height, ground)) continue;
                if (ground.taken(sx, sy, sz)) continue;
                // Its middle and its head: over a counter is not in plain sight.
                if (ground.seen(sx, sy + height * 0.5, sz) && ground.seen(sx, sy + height * 0.9, sz)) return new double[] {sx, sy, sz};
            }
        }
        return null;
    }

    private static boolean fits(double x, int y, double z, double width, double height, Ground ground) {
        if (!ground.floor((int) Math.floor(x), y - 1, (int) Math.floor(z))) return false;
        double half = Math.max(0.1, width) / 2 - 1.0e-6;
        int tall = Math.max(1, (int) Math.ceil(height - 1.0e-6));
        for (int bx = (int) Math.floor(x - half); bx <= (int) Math.floor(x + half); bx++) {
            for (int bz = (int) Math.floor(z - half); bz <= (int) Math.floor(z + half); bz++) {
                for (int up = 0; up < tall; up++) if (!ground.free(bx, y + up, bz)) return false;
            }
        }
        return true;
    }

    /** Every place for the feet that the player can walk to from here, one step up or down at a time. */
    private static Set<Long> room(int x, int y, int z, Ground ground) {
        Set<Long> reached = new HashSet<>();
        ArrayDeque<int[]> next = new ArrayDeque<>();
        for (int step : STEPS) {   // on a slab or a stair the player's own block is not free
            if (!walkable(x, y + step, z, ground)) continue;
            reached.add(key(x, y + step, z));
            next.add(new int[] {x, y + step, z});
            break;
        }
        while (!next.isEmpty()) {
            int[] from = next.poll();
            for (int[] side : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int nx = from[0] + side[0], nz = from[2] + side[1];
                if (Math.abs(nx - x) > ROOM || Math.abs(nz - z) > ROOM) continue;
                for (int step : STEPS) {
                    int ny = from[1] + step;
                    if (Math.abs(ny - y) > 3 || reached.contains(key(nx, ny, nz)) || !walkable(nx, ny, nz, ground)) continue;
                    if (step == 1 && !ground.free(from[0], from[1] + 2, from[2])) continue;
                    if (step == -1 && !ground.free(nx, from[1] + 1, nz)) continue;
                    reached.add(key(nx, ny, nz));
                    next.add(new int[] {nx, ny, nz});
                }
            }
        }
        return reached;
    }

    private static boolean walkable(int x, int y, int z, Ground ground) {
        return ground.free(x, y, z) && ground.free(x, y + 1, z) && !ground.free(x, y - 1, z);
    }

    private static long key(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF);
    }
}
