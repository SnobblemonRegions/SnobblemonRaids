package com.cobbleraids.story;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StorySpotTest {

    /** Flat ground whose top is y 3, seen from the eyes of a player at 0.5, 3, 0.5, with some full blocks on it. */
    private static final class World implements StorySpot.Ground {
        final Set<String> blocks = new HashSet<>();
        /** Solid, but looked through: a window or bars. */
        final Set<String> glass = new HashSet<>();
        double[] somebody;
        double eyeX = 0.5, eyeY = 4.62, eyeZ = 0.5;

        World wall(Set<String> of, int x0, int x1, int y0, int y1, int z0, int z1) {
            for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) of.add(x + "," + y + "," + z);
            return this;
        }

        World wall(int x0, int x1, int y0, int y1, int z0, int z1) { return wall(blocks, x0, x1, y0, y1, z0, z1); }

        /** Four walls and a roof, with this much room inside to each side of the player. */
        World house(int half, int high) {
            return wall(-half - 1, half + 1, 3, 3 + high, -half - 1, -half - 1).wall(-half - 1, half + 1, 3, 3 + high, half + 1, half + 1)
                    .wall(-half - 1, -half - 1, 3, 3 + high, -half, half).wall(half + 1, half + 1, 3, 3 + high, -half, half)
                    .wall(-half, half, 3 + high, 3 + high, -half, half);
        }

        boolean solid(int x, int y, int z) { return y < 3 || blocks.contains(x + "," + y + "," + z); }
        @Override public boolean free(int x, int y, int z) { return !solid(x, y, z) && !glass.contains(x + "," + y + "," + z); }
        @Override public boolean floor(int x, int y, int z) { return solid(x, y, z); }
        @Override public boolean taken(double x, double y, double z) {
            return somebody != null && Math.abs(somebody[0] - x) < 1.2 && Math.abs(somebody[1] - z) < 1.2;
        }
        @Override public boolean seen(double x, double y, double z) {
            for (int i = 0; i <= 400; i++) {
                double t = i / 400.0;
                if (solid((int) Math.floor(eyeX + (x - eyeX) * t), (int) Math.floor(eyeY + (y - eyeY) * t), (int) Math.floor(eyeZ + (z - eyeZ) * t))) return false;
            }
            return true;
        }
    }

    private static double[] find(World world) { return StorySpot.find(0.5, 3, 0.5, 1, 0, 1.0, 1.6, world); }

    private static double away(double[] spot) { return Math.hypot(spot[0] - 0.5, spot[2] - 0.5); }

    @Test
    @DisplayName("on open ground it stands straight ahead, five blocks away")
    void open() { assertArrayEquals(new double[] {5.5, 3, 0.5}, find(new World()), 1e-9); }

    @Test
    @DisplayName("Tamsin's room: never outside the walls, whatever way the player looks")
    void inTheRoom() {
        for (int half = 2; half <= 6; half++) {
            World house = new World().house(half, 4);
            for (int turn = 0; turn < 360; turn += 15) {
                double[] spot = StorySpot.find(0.5, 3, 0.5, Math.cos(Math.toRadians(turn)), Math.sin(Math.toRadians(turn)), 1.0, 1.6, house);
                assertNotNull(spot, "room of " + half + " looking " + turn);
                assertTrue(Math.abs(spot[0] - 0.5) <= half && Math.abs(spot[2] - 0.5) <= half, "inside");
                assertEquals(3, spot[1]);
                assertTrue(away(spot) >= StorySpot.NEAREST);
            }
        }
    }

    @Test
    @DisplayName("nose to the wall: to the side at full distance comes before closer")
    void facingAWall() {
        double[] spot = find(new World().wall(2, 2, 3, 9, -20, 20));
        assertTrue(spot[0] < 2);
        assertTrue(away(spot) >= 3.5, "still a few blocks away: " + away(spot));
    }

    @Test
    @DisplayName("behind a window is in sight, but not in the room")
    void window() {
        World world = new World();
        world.wall(world.glass, 3, 3, 3, 9, -20, 20);
        assertTrue(find(world)[0] < 3);
    }

    @Test
    @DisplayName("not on top of somebody who stands there")
    void somebodyThere() {
        World world = new World();
        world.somebody = new double[] {5.5, 0.5};
        double[] spot = find(world);
        assertTrue(!world.taken(spot[0], spot[1], spot[2]));
        assertTrue(spot[0] > 3, "still ahead");
    }

    @Test
    @DisplayName("a step up or down is fine, a ledge two blocks high or a hole is not")
    void heights() {
        assertEquals(4, find(new World().wall(3, 20, 3, 3, -20, 20))[1]);
        assertTrue(find(new World().wall(3, 20, 3, 4, -20, 20))[0] < 3);
    }

    @Test
    @DisplayName("a ceiling that is too low for it is no room")
    void lowCeiling() {
        World world = new World().wall(3, 20, 4, 4, -20, 20);
        assertTrue(find(world)[0] < 3);
    }

    @Test
    @DisplayName("no room at all: no spot, and none for a player in the air or at no place")
    void nowhere() {
        assertNull(find(new World().house(0, 3)));
        assertNull(StorySpot.find(0.5, 40, 0.5, 1, 0, 1.0, 1.6, new World()));
        assertNull(StorySpot.find(Double.NaN, 3, 0.5, 1, 0, 1.0, 1.6, new World()));
    }

    @Test
    @DisplayName("no spot is ever on the player, also when they look at their feet")
    void neverOnThePlayer() {
        for (double x = 0.05; x < 1; x += 0.15) {
            World closet = new World().house(1, 3);
            closet.eyeX = x;
            double[] spot = StorySpot.find(x, 3, 0.5, 0, 0, 0.44, 0.44, closet);
            if (spot != null) assertTrue(Math.hypot(spot[0] - x, spot[2] - 0.5) >= StorySpot.NEAREST);
        }
    }
}
