package com.cobbleraids.worldboss;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class WorldBossFinalePolicyTest {
 @Test void onlyClosedSecuredTestOutcomesCanStartAFinale() {
  assertEquals(WorldBossFinalePolicy.Outcome.VICTORY,WorldBossFinalePolicy.select(true,false,true,true,null,WorldBossClock.Phase.ACTIVE));
  assertEquals(WorldBossFinalePolicy.Outcome.ESCAPE,WorldBossFinalePolicy.select(true,false,true,false,"TIMEOUT",WorldBossClock.Phase.EXPIRED));
 }
 @Test void pendingSettlementAndActiveEventsRemainSilent() {
  assertEquals(WorldBossFinalePolicy.Outcome.NONE,WorldBossFinalePolicy.select(true,false,false,true,null,WorldBossClock.Phase.ACTIVE));
  assertEquals(WorldBossFinalePolicy.Outcome.NONE,WorldBossFinalePolicy.select(true,true,true,true,null,WorldBossClock.Phase.ACTIVE));
 }
 @Test void staffCancellationAndTechnicalHoldsAreNotDefeats() {
  for(var phase:WorldBossClock.Phase.values())assertEquals(WorldBossFinalePolicy.Outcome.NONE,WorldBossFinalePolicy.select(true,false,true,false,"CANCELLED",phase));
  assertEquals(WorldBossFinalePolicy.Outcome.NONE,WorldBossFinalePolicy.select(true,false,true,false,"TIMEOUT",WorldBossClock.Phase.HELD));
 }
 @Test void liveDispatchRemainsDisabled() {
  assertEquals(WorldBossFinalePolicy.Outcome.NONE,WorldBossFinalePolicy.select(false,false,true,true,null,WorldBossClock.Phase.ACTIVE));
 }
}
