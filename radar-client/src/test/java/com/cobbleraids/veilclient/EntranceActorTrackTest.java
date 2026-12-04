package com.cobbleraids.veilclient;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class EntranceActorTrackTest {
 @Test void jointMotionIsBoundedAndContinuousAtFrameAndStageBoundaries() {
  var previous=EntranceActorTrack.at(0);
  for(int time=1;time<=14000;time++) {
   var pose=EntranceActorTrack.at(time);
   assertTrue(Double.isFinite(pose.headPitch()) && Math.abs(pose.headPitch())<.35);
   assertTrue(Double.isFinite(pose.wingYaw()) && Math.abs(pose.wingYaw())<.5);
   assertTrue(Math.abs(pose.headPitch()-previous.headPitch())<.002);
   assertTrue(Math.abs(pose.wingYaw()-previous.wingYaw())<.002);previous=pose;
  }
  assertTrue(Math.abs(EntranceActorTrack.at(1).wingYaw())<.000001);
  assertTrue(Math.abs(EntranceActorTrack.at(13999).wingYaw())<.000001);
 }
 @Test void actorMovesFromBowedHeadToAnOpenWingChallengeThenReturnsToNativePose() {
  assertEquals(EntranceActorTrack.NATIVE,EntranceActorTrack.at(-1));assertEquals(EntranceActorTrack.NATIVE,EntranceActorTrack.at(0));
  var bowed=EntranceActorTrack.at(1200);var opened=EntranceActorTrack.at(8000);
  assertTrue(bowed.headPitch()>0);assertTrue(opened.headPitch()<0);assertTrue(bowed.wingYaw()<0);assertTrue(opened.wingYaw()>0);
  assertEquals(EntranceActorTrack.NATIVE,EntranceActorTrack.at(14000));assertEquals(EntranceActorTrack.NATIVE,EntranceActorTrack.at(Long.MAX_VALUE));
 }
}
