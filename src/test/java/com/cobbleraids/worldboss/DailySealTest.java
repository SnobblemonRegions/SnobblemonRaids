package com.cobbleraids.worldboss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import org.junit.jupiter.api.Test;

class DailySealTest {

    @Test
    void theDailyRenownedBossKeepsItsGoldSeal() {
        DailySeal.Theme theme = DailySeal.Theme.of(WorldBossKind.DAILY);
        assertEquals("daily_seal_outer_bronze", theme.model("outer", DailySeal.Stage.GATHER));
        assertEquals("daily_seal_outer_gold", theme.model("outer", DailySeal.Stage.OPEN));
        assertEquals("daily_seal_inner_ember", theme.model("inner", DailySeal.Stage.LOW));
    }

    @Test
    void aCelestialBossLiesOnAGalaxyInstead() {
        DailySeal.Theme theme = DailySeal.Theme.of(WorldBossKind.METEOR);
        assertEquals("meteor_floor_outer_gather", theme.model("outer", DailySeal.Stage.GATHER));
        assertEquals("meteor_floor_outer_open", theme.model("outer", DailySeal.Stage.OPEN));
        assertEquals("meteor_floor_inner_low", theme.model("inner", DailySeal.Stage.LOW));
    }

    @Test
    void theGalaxyCoreTurnsWithItsArmsAndTheSealStillTurnsAgainstItself() {
        assertTrue(DailySeal.Theme.of(WorldBossKind.METEOR).innerRate() > 1.0);
        assertEquals(-0.6, DailySeal.Theme.of(WorldBossKind.DAILY).innerRate(), 1e-9);
    }

    @Test
    void everyPanelHasItsArtInTheJar() {
        assertEquals(12, DailySeal.models().size());
        for (String model : DailySeal.models()) {
            assertNotNull(getClass().getResource("/assets/cobbleraids/models/item/" + model + ".json"), model);
            assertNotNull(getClass().getResource("/assets/cobbleraids/textures/item/" + model + ".png"), model);
        }
    }

    @Test
    void theGalaxyIsDrawnFourTimesAsSharpAsTheSeal() throws IOException {
        for (String colour : new String[] {"gather", "open", "low"}) {
            assertEquals(2048, width("meteor_floor_outer_" + colour));
            assertEquals(1024, width("meteor_floor_inner_" + colour));
        }
        assertEquals(512, width("daily_seal_outer_gold"));
    }

    /** A PNG's width, from its header. */
    private int width(String model) throws IOException {
        try (InputStream in = getClass().getResourceAsStream("/assets/cobbleraids/textures/item/" + model + ".png")) {
            assertNotNull(in, model);
            DataInputStream data = new DataInputStream(in);
            data.skipNBytes(16);
            return data.readInt();
        }
    }
}
