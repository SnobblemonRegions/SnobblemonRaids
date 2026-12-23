package com.cobbleraids.worldboss.arena;

import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.IntPredicate;
import net.minecraft.core.BlockPos;

/** Finds a place for a warping player to stand. Pure: the world is asked through two predicates, so it can be tested without one. */
public final class ArenaSpot {
    private ArenaSpot() {}

    private static final int[][] DIRECTIONS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, -1}, {1, -1}, {-1, 1}};

    /**
     * The first standable spot on a ring round {@code center}: a block the player can stand IN (this and the one above are passable) with a
     * solid block below, looking up to {@code vertical} blocks either way, trying each distance in {@code distances} and the eight directions.
     *
     * @param solid    (x, y, z) packed as a BlockPos: is this block solid to stand on
     * @param passable is this block free to stand in
     */
    public static Optional<BlockPos> near(BlockPos center, int[] distances, int vertical, java.util.function.Predicate<BlockPos> solid,
                                          java.util.function.Predicate<BlockPos> passable) {
        return near(center, distances, vertical, solid, passable, feet -> true);
    }

    /** As above, and only a spot {@code safe} agrees to (asked with the block the feet would be in). */
    public static Optional<BlockPos> near(BlockPos center, int[] distances, int vertical, java.util.function.Predicate<BlockPos> solid,
                                          java.util.function.Predicate<BlockPos> passable, java.util.function.Predicate<BlockPos> safe) {
        for (int distance : distances) {
            for (int[] d : DIRECTIONS) {
                int x = center.getX() + d[0] * distance, z = center.getZ() + d[1] * distance;
                for (int dy = vertical; dy >= -vertical; dy--) {
                    BlockPos feet = new BlockPos(x, center.getY() + dy, z);
                    if (passable.test(feet) && passable.test(feet.above()) && solid.test(feet.below()) && safe.test(feet)) return Optional.of(feet);
                }
            }
        }
        return Optional.empty();
    }

    /**
     * How far somebody comes down from a place before they stand or swim, up to {@code depth} blocks. Empty when the place itself is not
     * free, or when there is nothing to stand on within reach.
     *
     * @param free  whether a player fits that many blocks below the place
     * @param water whether their feet would be in water there
     */
    public static OptionalInt drop(int depth, IntPredicate free, IntPredicate water) {
        if (!free.test(0)) return OptionalInt.empty();
        for (int fall = 0; fall <= depth; fall++) {
            if (water.test(fall) || !free.test(fall + 1)) return OptionalInt.of(fall);
        }
        return OptionalInt.empty();
    }

    /** Whether nothing {@code harmful} is under, at or beside someone standing with their feet in {@code feet}: three blocks each way. */
    public static boolean clear(BlockPos feet, java.util.function.Predicate<BlockPos> harmful) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) if (harmful.test(feet.offset(dx, dy, dz))) return false;
            }
        }
        return true;
    }
}
