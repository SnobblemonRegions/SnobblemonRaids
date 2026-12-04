package com.cobbleraids.worldboss;

import static org.junit.jupiter.api.Assertions.*;
import com.cobbleraids.visual.protocol.WardGuidanceRole;
import org.junit.jupiter.api.Test;

class WorldBossWardGuideTest {
 @Test void missingRelayRouteNeverClaimsAnUnperformedFocus() {
  assertEquals(WardGuidanceRole.FOCUS,WorldBossWardGuide.role(new WorldBossWardGuide.Input(false,true,0,false,true,false,true,true,0,45000,null,false,true)));
  assertEquals(WardGuidanceRole.PYLON,WorldBossWardGuide.role(new WorldBossWardGuide.Input(false,true,0,false,true,false,false,true,0,45000,null,false,true)));
  assertEquals(WardGuidanceRole.FOCUSED,WorldBossWardGuide.role(new WorldBossWardGuide.Input(false,true,1,true,true,false,true,true,0,45000,null,false,true)));
 }
 @Test void completedSupportIsAcknowledgedEvenInTheClosingSeconds() {
  assertEquals(WardGuidanceRole.COMPLETE,WorldBossWardGuide.role(new WorldBossWardGuide.Input(false,true,3,true,true,true,true,false,0,3745,null,true,true)));
 }
 @Test void cappedWardChargeDoesNotHideUnclaimedMeritActions() {
  assertEquals(WardGuidanceRole.FOCUS,WorldBossWardGuide.role(new WorldBossWardGuide.Input(false,true,3,false,true,true,true,false,0,45000,null,true,true)));
  assertEquals(WardGuidanceRole.CACHE,WorldBossWardGuide.role(new WorldBossWardGuide.Input(false,true,3,true,true,true,true,false,0,45000,null,false,true)));
  assertEquals(WardGuidanceRole.COMPLETE,WorldBossWardGuide.role(new WorldBossWardGuide.Input(false,true,3,true,true,true,true,false,0,45000,null,true,true)));
 }
 @Test void fightersAreNeverSentAwayToAWorldObjective() {
  assertEquals(WardGuidanceRole.FIGHT,WorldBossWardGuide.role(new WorldBossWardGuide.Input(true,false,0,false,true,true,false,false,0,45000,null,false,false)));
  assertEquals(WardGuidanceRole.FIGHT_DONE,WorldBossWardGuide.role(new WorldBossWardGuide.Input(true,false,3,false,true,true,false,false,0,45000,null,false,false)));
  assertEquals(WardGuidanceRole.WAIT,WorldBossWardGuide.role(new WorldBossWardGuide.Input(false,false,0,false,true,true,true,false,0,45000,null,false,false)));
 }
 @Test void supportGetsOneReachableActionAndDoesNotRepeatASpentFocus() {
  assertEquals(WardGuidanceRole.PYLON,WorldBossWardGuide.role(new WorldBossWardGuide.Input(false,true,0,false,true,true,false,false,0,45000,null,false,false)));
  assertEquals(WardGuidanceRole.FOCUS,WorldBossWardGuide.role(new WorldBossWardGuide.Input(false,true,0,false,true,true,true,false,0,45000,null,false,false)));
  assertEquals(WardGuidanceRole.FOCUSING,WorldBossWardGuide.role(new WorldBossWardGuide.Input(false,true,0,false,true,true,true,false,4000,45000,null,false,false)));
  assertEquals(WardGuidanceRole.CACHE,WorldBossWardGuide.role(new WorldBossWardGuide.Input(false,true,1,true,true,true,true,false,0,45000,null,false,false)));
  assertEquals(WardGuidanceRole.FOCUSED,WorldBossWardGuide.role(new WorldBossWardGuide.Input(false,true,1,true,true,false,true,false,0,45000,null,false,false)));
  assertEquals(WardGuidanceRole.COMPLETE,WorldBossWardGuide.role(new WorldBossWardGuide.Input(false,true,3,true,true,true,true,false,0,45000,null,false,false)));
 }
 @Test void sparkStepsFollowTheirActualRouteAndMissingMarkersAreNotAdvertised() {
  var roles=new WardGuidanceRole[]{WardGuidanceRole.CHECKPOINT,WardGuidanceRole.SPARK_PYLON,WardGuidanceRole.DELIVER,WardGuidanceRole.DELIVERING};
  var stages=new WorldBossRelay.Phase[]{WorldBossRelay.Phase.TO_CHECKPOINT,WorldBossRelay.Phase.TO_PYLON,WorldBossRelay.Phase.READY,WorldBossRelay.Phase.CHANNEL};
  for(int i=0;i<roles.length;i++)assertEquals(roles[i],WorldBossWardGuide.role(new WorldBossWardGuide.Input(false,true,0,false,true,true,false,true,0,45000,stages[i],false,false)));
  assertEquals(WardGuidanceRole.UNAVAILABLE,WorldBossWardGuide.role(new WorldBossWardGuide.Input(false,true,0,false,true,false,false,true,0,45000,WorldBossRelay.Phase.TO_CHECKPOINT,false,false)));
  assertEquals(WardGuidanceRole.UNAVAILABLE,WorldBossWardGuide.role(new WorldBossWardGuide.Input(false,true,0,false,false,true,false,false,0,45000,null,false,false)));
 }
 @Test void lastSecondsDoNotOfferChannelsThatCannotFinish() {
  assertEquals(WardGuidanceRole.ENDING,WorldBossWardGuide.role(new WorldBossWardGuide.Input(false,true,0,false,true,true,true,false,0,6000,null,false,false)));
  assertEquals(WardGuidanceRole.FOCUSING,WorldBossWardGuide.role(new WorldBossWardGuide.Input(false,true,0,false,true,true,true,false,2000,4000,null,false,false)));
  assertThrows(IllegalArgumentException.class,()->new WorldBossWardGuide.Input(false,true,4,false,true,true,true,false,0,45000,null,false,false));
 }
}
