package com.cobbleraids.worldboss;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class WorldBossVoidRulesTest {
    @Test void recoveryBelongsOnlyToTheDedicatedRealmAndBelowItsActualFloor() {
        assertTrue(WorldBossVoidRules.fallen(WorldBossVoidRules.DIMENSION,115,128,true,false));
        assertFalse(WorldBossVoidRules.fallen(WorldBossVoidRules.DIMENSION,116,128,true,false));
        assertFalse(WorldBossVoidRules.fallen("minecraft:overworld",-70,128,true,false));
        assertFalse(WorldBossVoidRules.fallen(WorldBossVoidRules.DIMENSION,115,128,false,false));
        assertFalse(WorldBossVoidRules.fallen(WorldBossVoidRules.DIMENSION,115,128,true,true));
    }
    @Test void invalidPositionsDoNotCreateTravelAndDifferentBuildHeightsRemainRelative() {
        assertFalse(WorldBossVoidRules.fallen(WorldBossVoidRules.DIMENSION,Double.NaN,128,true,false));
        assertFalse(WorldBossVoidRules.fallen(WorldBossVoidRules.DIMENSION,Double.NEGATIVE_INFINITY,128,true,false));
        assertTrue(WorldBossVoidRules.fallen(WorldBossVoidRules.DIMENSION,35,48,true,false));
        assertFalse(WorldBossVoidRules.fallen(WorldBossVoidRules.DIMENSION,128,128,true,false));
    }
}
