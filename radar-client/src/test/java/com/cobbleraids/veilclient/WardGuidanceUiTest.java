package com.cobbleraids.veilclient;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class WardGuidanceUiTest {
 @Test void compactCardClearsTheNativeTutorialToastAndLeavesTheMovementHintAboveControls() {
  for(int width:new int[]{288,320,426,640}) {
   var panel=WardGuidanceLayout.of(width,240,true);
   assertTrue(panel.y()>=110,"the native tutorial toast ends at GUI y105");
   assertTrue(panel.bottom()+10<=156,"leave the native movement hint above battle controls");
   assertTrue(panel.hintY()+8<=156);
  }
 }
 @Test void compassArrowUsesMinecraftScreenRightRatherThanMirroringTheDestination() {
  double eastFromNorth=WardGuidanceVisual.bearing(180,0,0,10,0);
  assertTrue(WardGuidanceVisual.arrowX(eastFromNorth)>.99,"east is screen-right when facing north");
  double eastFromSouth=WardGuidanceVisual.bearing(0,0,0,10,0);
  assertTrue(WardGuidanceVisual.arrowX(eastFromSouth)<-.99,"east is screen-left when facing south");
  assertTrue(WardGuidanceVisual.arrowY(WardGuidanceVisual.bearing(0,0,0,0,10))<-.99);
 }
 @Test void staleStopsExpiryAndConnectionResetCannotLeaveAnOldObjective() {
  var clock=new WardGuidanceClock();assertTrue(clock.accept(1,true,100));assertEquals(400,clock.age(500));
  assertFalse(clock.accept(0,false,600));assertEquals(500,clock.age(600));
  assertTrue(clock.accept(2,false,700));assertEquals(-1,clock.age(700));assertFalse(clock.accept(1,true,800));
  assertTrue(clock.accept(3,true,900));assertEquals(-1,clock.age(2900));
  assertTrue(clock.accept(4,true,3000));assertEquals(-1,clock.age(2999));
  clock.clear();assertTrue(clock.accept(0,true,0));assertEquals(0,clock.age(0));
 }
 @Test void objectiveAndHintStayBetweenTheCrownAndBattleControls() {
  for(int[] view:new int[][]{{288,240},{320,240},{426,240},{640,240},{640,360},{960,540}}) {
   var p=WardGuidanceLayout.of(view[0],view[1],true);assertNotNull(p);
   assertTrue(p.x()>=64);assertTrue(p.x()+p.width()<=view[0]-64);
   assertTrue(p.y()>=RiftCrownLayout.at(view[0]).reserve(2)+6);
   assertTrue(p.bottom()+15<=view[1]-70);
  }
  assertNull(WardGuidanceLayout.of(287,240,true));assertNull(WardGuidanceLayout.of(640,239,true));
 }
 @Test void destinationBearingUsesThePlayersActualViewAndChannelCompletionAwaitsServerConfirmation() {
  assertEquals(0,WardGuidanceVisual.bearing(0,0,0,0,10),.00001);
  assertEquals(-Math.PI/2,WardGuidanceVisual.bearing(0,0,0,10,0),.00001);
  assertEquals(0,WardGuidanceVisual.bearing(90,0,0,-10,0),.00001);
  assertEquals(0,WardGuidanceVisual.channel(6000),.00001);assertEquals(.5,WardGuidanceVisual.channel(3000),.00001);assertEquals(1,WardGuidanceVisual.channel(0),.00001);
 }
 @Test void promptsRespectReboundControlsAndNeverInventAnAcknowledgedContribution() {
  assertTrue(WardGuidanceVisual.instruction(com.cobbleraids.visual.protocol.WardGuidanceRole.FOCUS,0,0,0,"F").startsWith("[F]"));
  assertEquals("Confirming contribution...",WardGuidanceVisual.instruction(com.cobbleraids.visual.protocol.WardGuidanceRole.FOCUSING,0,0,0,"F"));
  assertEquals("Spark lost. Return to cache",WardGuidanceVisual.instruction(com.cobbleraids.visual.protocol.WardGuidanceRole.CACHE,20,0,2,"F"));
 }
}
