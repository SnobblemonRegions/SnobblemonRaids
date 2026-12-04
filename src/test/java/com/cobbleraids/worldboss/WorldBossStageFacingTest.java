package com.cobbleraids.worldboss;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class WorldBossStageFacingTest {
 @Test void directedActorFacesTheProcessionalEntranceAndNotARandomSpawnHeading() {
  assertEquals(0,WorldBossStageFacing.toward(1024.5,1024.5,1024.5,1092.5),.001);
  assertEquals(-90,WorldBossStageFacing.toward(0,0,10,0),.001);
  assertEquals(90,WorldBossStageFacing.toward(0,0,-10,0),.001);
  assertEquals(-45,WorldBossStageFacing.toward(0,0,10,10),.001);
 }
 @Test void invalidStageAnchorsCannotSilentlyCreateANonFiniteOrientation() {
  assertThrows(IllegalArgumentException.class,()->WorldBossStageFacing.toward(Double.NaN,0,0,1));
  assertThrows(IllegalArgumentException.class,()->WorldBossStageFacing.toward(0,0,0,0));
 }
}
