package com.cobbleraids.celestialboss;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class MeteorSkyTest {

    @Test
    void theMeteorStartsHighUpAndLandsOnTheBossFeet() {
        assertArrayEquals(new double[] {MeteorSky.FALL_X, MeteorSky.FALL_Y, MeteorSky.FALL_Z}, MeteorSky.meteorAt(0), 1e-9);
        assertArrayEquals(new double[] {0, 0, 0}, MeteorSky.meteorAt(MeteorSky.FALL_TICKS), 1e-9);
        double previous = MeteorSky.FALL_Y + 1;
        for (int age = 0; age <= MeteorSky.FALL_TICKS; age++) {
            double y = MeteorSky.meteorAt(age)[1];
            assertTrue(y < previous, "it only ever falls, at " + age);
            previous = y;
        }
    }

    @Test
    void theArrivalEndsAndABossThatWasAlreadyStandingDoesNotReplayIt() {
        assertTrue(MeteorSky.arriving(0));
        assertFalse(MeteorSky.arriving(MeteorSky.FALL_TICKS + MeteorSky.IMPACT_TICKS));
        assertFalse(MeteorSky.arriving(-1), "a clock set back does not restart the fall");
        assertTrue(MeteorSky.arrival(20 * 60).isEmpty());
        assertFalse(MeteorSky.arrival(MeteorSky.FALL_TICKS).isEmpty());
    }

    @Test
    void everyFrameStaysWithinItsPacketBudget() {
        for (long age = 0; age < 4000; age += MeteorSky.EVERY) {
            assertTrue(MeteorSky.arrival(age).size() <= 70, "arrival at " + age);
            assertTrue(MeteorSky.standing(age, false).size() <= 8, "standing at " + age);
            assertTrue(MeteorSky.sprites(age, 11, 1, false).size() <= 48, "sprites at " + age);
        }
        assertTrue(MeteorSky.nova().size() <= 130);
        assertTrue(MeteorSky.crossing().size() <= 12);
    }

    @Test
    void theRockFallsThenStrikesThenTheConstellationStays() {
        assertEquals(1, count(MeteorSky.sprites(0, 11, 1, false), MeteorSky.Look.ROCK));
        assertEquals(0, count(MeteorSky.sprites(0, 11, 1, false), MeteorSky.Look.RING));
        List<MeteorSky.Sprite> strike = MeteorSky.sprites(MeteorSky.FALL_TICKS, 11, 1, false);
        assertEquals(0, count(strike, MeteorSky.Look.ROCK));
        assertEquals(1, count(strike, MeteorSky.Look.RING));
        List<MeteorSky.Sprite> later = MeteorSky.sprites(20 * 60, 11, 1, false);
        assertEquals(0, count(later, MeteorSky.Look.RING));
        assertEquals(7 + 3, count(later, MeteorSky.Look.STAR_GOLD) + count(later, MeteorSky.Look.STAR_BLUE), "seven stars and three comets");
    }

    @Test
    void aSpriteKeepsItsIdSoItCanGlide() {
        for (long age = 0; age < 600; age += MeteorSky.EVERY) {
            List<MeteorSky.Sprite> frame = MeteorSky.sprites(age, 11, 1, false);
            assertEquals(frame.size(), frame.stream().map(MeteorSky.Sprite::id).distinct().count(), "unique at " + age);
        }
        assertEquals(MeteorSky.sprites(600, 11, 1, false).stream().map(MeteorSky.Sprite::id).toList(),
                MeteorSky.sprites(602, 11, 1, false).stream().map(MeteorSky.Sprite::id).toList());
    }

    @Test
    void theStandingSkyStaysAroundTheCraterAndAWideBossPushesItOut() {
        for (long age = 200; age < 2000; age += 14) {
            for (MeteorSky.Sprite sprite : MeteorSky.sprites(age, 11, 1, false)) {
                assertTrue(Math.hypot(sprite.x(), sprite.z()) <= 9.0, sprite.toString());
                assertTrue(sprite.y() >= 0 && sprite.y() <= 13.0, sprite.toString());
            }
            assertEquals(MeteorSky.sprites(age, 11, 1, false), MeteorSky.sprites(age, 11, 1, false));
        }
        double near = Math.hypot(MeteorSky.sprites(500, 11, 1, false).get(0).x(), MeteorSky.sprites(500, 11, 1, false).get(0).z());
        double wide = Math.hypot(MeteorSky.sprites(500, 11, 2, false).get(0).x(), MeteorSky.sprites(500, 11, 2, false).get(0).z());
        assertEquals(near * 2, wide, 1e-9);
    }

    @Test
    void theBurstFadesOut() {
        assertEquals(2, MeteorSky.novaSprites(0).size());
        assertTrue(MeteorSky.novaSprites(MeteorSky.NOVA_TICKS).isEmpty());
    }

    @Test
    void anAgitatedMeteorShedsFire() {
        assertTrue(MeteorSky.standing(100, false).stream().noneMatch(m -> m.kind() == MeteorSky.Kind.FIRE));
        assertTrue(MeteorSky.standing(100, true).stream().anyMatch(m -> m.kind() == MeteorSky.Kind.FIRE));
    }

    private static long count(List<MeteorSky.Sprite> frame, MeteorSky.Look look) {
        return frame.stream().filter(sprite -> sprite.look() == look).count();
    }

    @Test
    void theEdgeShimmersAThirdAtATimeAndEveryColumnGetsItsTurn() {
        List<double[]> columns = new ArrayList<>();
        for (int i = 0; i < 30; i++) columns.add(new double[] {i * 10.0, 0});
        java.util.Set<Long> lit = new java.util.HashSet<>();
        for (long age = 0; age < 24; age += 8) {
            List<MeteorSky.Mote> frame = MeteorSky.edge(age, columns);
            assertEquals(10, frame.size());
            frame.forEach(m -> lit.add(Math.round(m.x() / 10.0)));
        }
        assertEquals(30, lit.size());
        assertTrue(MeteorSky.edge(0, List.of()).isEmpty());
    }
}
