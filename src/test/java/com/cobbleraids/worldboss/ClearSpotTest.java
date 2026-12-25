package com.cobbleraids.worldboss;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ClearSpotTest {

    /** Flat ground whose top is y 3, with some full blocks on it. */
    private static final class World implements ClearSpot.Ground {
        final Set<String> blocks = new HashSet<>();
        double eyeX, eyeY, eyeZ;
        int asked;

        World(double x, double y, double z) { eyeX = x; eyeY = y + 1.6; eyeZ = z; }

        void wall(int x0, int x1, int y0, int y1, int z0, int z1) {
            for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) blocks.add(x + "," + y + "," + z);
        }

        boolean solid(int x, int y, int z) { return y < 3 || blocks.contains(x + "," + y + "," + z); }
        @Override public boolean free(int x, int y, int z) { asked++; return !solid(x, y, z); }
        @Override public boolean holds(int x, int y, int z) { asked++; return solid(x, y, z); }
        @Override public boolean seen(double x, double y, double z) {
            for (int i = 0; i <= 200; i++) {
                double t = i / 200.0;
                if (solid((int) Math.floor(eyeX + (x - eyeX) * t), (int) Math.floor(eyeY + (y - eyeY) * t), (int) Math.floor(eyeZ + (z - eyeZ) * t))) {
                    return false;
                }
            }
            return true;
        }
    }

    private static double[] find(World world, double x, double z, double lookX, double lookZ) {
        return ClearSpot.find(x, 3, z, lookX, lookZ, world);
    }

    @Test
    @DisplayName("on open ground it is straight ahead, six blocks away, at the player's height")
    void open() { assertArrayEquals(new double[] {6.5, 3, 0.5}, find(new World(0.5, 3, 0.5), 0.5, 0.5, 1, 0), 1e-9); }

    @Test
    @DisplayName("the hedge from the test in the game: the star stands beside or behind it, free and in view")
    void hedge() {
        double x = -862.5, z = -2412.5, look = Math.sqrt(0.5);
        World world = new World(x, 3, z);
        world.wall(-859, -858, 3, 3, -2409, -2408);   // one block high, where the star was put
        double[] spot = find(world, x, z, look, look);
        assertNotNull(spot);
        assertTrue(world.seen(spot[0], spot[1] + 1.5, spot[2]));
        for (int up = 0; up < 3; up++) assertTrue(!world.solid((int) Math.floor(spot[0]), 3 + up, (int) Math.floor(spot[2])));
        double ahead = ((spot[0] - x) * look + (spot[2] - z) * look) / Math.hypot(spot[0] - x, spot[2] - z);
        assertTrue(ahead > 0.6, "on the screen");
        assertTrue(Math.hypot(spot[0] - x, spot[2] - z) >= WorldBossDuelSpot.NEAREST - 1e-9);
    }

    @Test
    @DisplayName("a high wall in front: a place that is seen, though to the side or behind, comes before one behind the wall")
    void wall() {
        World world = new World(0.5, 3, 0.5);
        world.wall(3, 3, 3, 12, -12, 12);
        double[] spot = find(world, 0.5, 0.5, 1, 0);
        assertTrue(world.seen(spot[0], spot[1] + 1.5, spot[2]));
        assertTrue(spot[0] < 3);
    }

    @Test
    @DisplayName("a low roof is no room for the star, a high one is, and the ground under it counts, not the roof")
    void roofs() {
        World low = new World(0.5, 3, 0.5);
        low.wall(-20, 20, 5, 5, -20, 20);
        assertNull(find(low, 0.5, 0.5, 1, 0));
        World high = new World(0.5, 3, 0.5);
        high.wall(-20, 20, 7, 7, -20, 20);
        assertEquals(3, find(high, 0.5, 0.5, 1, 0)[1]);
    }

    @Test
    @DisplayName("inside solid blocks nothing is found, and the world is asked a bounded number of times")
    void solid() {
        World world = new World(0.5, 3, 0.5);
        world.wall(-14, 14, 3, 12, -14, 14);
        assertNull(find(world, 0.5, 0.5, 1, 0));
        assertTrue(world.asked <= 24 * 5 * (1 + 9 * 3), "asked " + world.asked);
        World buried = new World(0.5, 3, 0.5);
        buried.wall(0, 0, 3, 5, 0, 0);
        assertNotNull(find(buried, 0.5, 0.5, 1, 0), "only the player is in a block: a free place, though it is not seen");
    }

    @Test
    @DisplayName("a bad position gives nothing, a missing look still a place")
    void bad() {
        World world = new World(0.5, 3, 0.5);
        assertNull(ClearSpot.find(Double.NaN, 3, 0, 1, 0, world));
        assertNull(ClearSpot.find(0, Double.NaN, 0, 1, 0, world));
        assertNotNull(ClearSpot.find(0.5, 3, 0.5, 0, 0, world));
    }
}
