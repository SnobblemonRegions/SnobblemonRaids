package com.cobbleraids.veilclient;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class WardActorTrackTest {
 @Test void brokenWardsGatherThenAnswerWithARaisedHeadAndWingFlare() {
  for(int serial=1;serial<=2;serial++) {
   var gather=WardActorTrack.at(500,serial,2);
   assertTrue(gather.headPitch()>Math.toRadians(3));
   var answer=WardActorTrack.at(1500,serial,2);
   assertTrue(answer.headPitch()<Math.toRadians(-10));
   assertTrue(answer.wingYaw()>Math.toRadians(14));
   assertTrue(answer.mouthPitch()>Math.toRadians(5));
   assertTrue(answer.tipYaw()>Math.toRadians(3));
   assertEquals(EntranceActorTrack.NATIVE,WardActorTrack.at(3000,serial,2));
  }
 }
 @Test void securedWardsFlinchThenYieldIntoTheBinding() {
  for(int serial=1;serial<=2;serial++) {
   var impact=WardActorTrack.at(450,serial,1);
   assertTrue(impact.headPitch()<Math.toRadians(-6),"The binding impact must visibly interrupt the boss");
   var bound=WardActorTrack.at(1400,serial,1);
   assertTrue(bound.headPitch()>Math.toRadians(10));
   assertTrue(bound.wingYaw()<Math.toRadians(-7));
   assertTrue(bound.wingPitch()>Math.toRadians(5));
   assertTrue(bound.tipYaw()<Math.toRadians(-3));
   assertEquals(EntranceActorTrack.NATIVE,WardActorTrack.at(3000,serial,1));
  }
 }
 @Test void secondOpeningCoilsInwardRatherThanRepeatingTheFirstWingThreat() {
  var coil=WardActorTrack.at(1500,2,0);
  assertTrue(coil.wingYaw()<Math.toRadians(-12));
  assertTrue(coil.headPitch()>Math.toRadians(6));
  assertTrue(coil.wingPitch()>Math.toRadians(5));
  assertTrue(coil.tipYaw()<Math.toRadians(-3));
  assertEquals(EntranceActorTrack.NATIVE,WardActorTrack.at(0,2,0));
  assertEquals(EntranceActorTrack.NATIVE,WardActorTrack.at(3000,2,0));
 }
 @Test void firstOpeningRecoilsThenRaisesItsHeadAndWingsBeforeReturningToNative() {
  assertEquals(EntranceActorTrack.NATIVE,WardActorTrack.at(-1,1,0));
  assertEquals(EntranceActorTrack.NATIVE,WardActorTrack.at(0,1,0));
  var recoil=WardActorTrack.at(450,1,0);
  assertTrue(recoil.headPitch()>Math.toRadians(4));
  var threat=WardActorTrack.at(1500,1,0);
  assertTrue(threat.headPitch()<Math.toRadians(-6));
  assertTrue(threat.wingYaw()>Math.toRadians(14));
  assertTrue(threat.mouthPitch()>Math.toRadians(3));
  assertEquals(EntranceActorTrack.NATIVE,WardActorTrack.at(3000,1,0));
  assertEquals(EntranceActorTrack.NATIVE,WardActorTrack.at(Long.MAX_VALUE,1,0));
 }
 @Test void absoluteTimeScoreIsContinuousBoundedAndEasesIntoNativeAnimation() {
  for(int serial=1;serial<=2;serial++)for(int kind=0;kind<=2;kind++) {
  double[] previous=angles(WardActorTrack.at(0,serial,kind));
  for(int time=1;time<=3000;time++) {
   var pose=WardActorTrack.at(time,serial,kind);double[] current=angles(pose);
   assertEquals(pose,WardActorTrack.at(time,serial,kind));
   for(int joint=0;joint<current.length;joint++) {
    assertTrue(Double.isFinite(current[joint]));
    assertTrue(Math.abs(current[joint])<=Math.toRadians(25));
    assertTrue(Math.abs(current[joint]-previous[joint])<.005,"No joint may snap between adjacent milliseconds");
    if(time==1 || time==2999)assertTrue(Math.abs(current[joint])<.000001,"Ease both ends into the native pose");
   }
   previous=current;
  }
  }
  assertThrows(IllegalArgumentException.class,()->WardActorTrack.at(1000,0,0));
  assertThrows(IllegalArgumentException.class,()->WardActorTrack.at(1000,1,3));
 }
 private double[] angles(EntranceActorTrack.Pose p) {
  return new double[]{p.headPitch(),p.headYaw(),p.neckPitch(),p.chestPitch(),p.wingYaw(),p.wingPitch(),p.shoulderRoll(),p.tipYaw(),p.mouthPitch()};
 }
}
