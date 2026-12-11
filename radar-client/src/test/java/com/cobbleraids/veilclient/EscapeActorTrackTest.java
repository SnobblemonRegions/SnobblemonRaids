package com.cobbleraids.veilclient;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class EscapeActorTrackTest {
 @Test void escapeBreaksOutRisesAndTauntsBeforeLeavingByChoice() {
  var gather=EscapeActorTrack.at(500);assertTrue(gather.pose().headPitch()>0);
  var dominance=EscapeActorTrack.at(2800);assertTrue(dominance.visible());assertEquals(1,dominance.scale());assertTrue(dominance.height()>2);
  assertTrue(dominance.pose().headPitch()<Math.toRadians(-10));assertTrue(dominance.pose().wingYaw()>Math.toRadians(18));
  var taunt=EscapeActorTrack.at(4600);assertTrue(taunt.pose().mouthPitch()>Math.toRadians(4));assertTrue(taunt.pose().wingYaw()>0);
  var departing=EscapeActorTrack.at(7000);assertTrue(departing.visible());assertTrue(departing.scale()>0 && departing.scale()<.5);assertTrue(departing.height()>5);assertTrue(departing.depth()<-5);
  assertFalse(EscapeActorTrack.at(7700).visible());assertFalse(EscapeActorTrack.at(8000).visible());assertFalse(EscapeActorTrack.at(-1).visible());
 }
 @Test void everyJointAndParentTransformIsSmoothFiniteAndBounded() {
  var previous=EscapeActorTrack.at(0);
  for(int time=1;time<=8000;time++) {
   var frame=EscapeActorTrack.at(time);assertEquals(frame,EscapeActorTrack.at(time));
   double[] a=angles(previous.pose()),b=angles(frame.pose());
   for(int i=0;i<a.length;i++) {assertTrue(Double.isFinite(b[i]));assertTrue(Math.abs(b[i])<=Math.toRadians(25));assertTrue(Math.abs(b[i]-a[i])<.005);}
   assertTrue(frame.scale()>=0 && frame.scale()<=1);assertTrue(frame.height()>=0 && frame.height()<=15);assertTrue(frame.depth()>=-16 && frame.depth()<=0);
   assertTrue(Math.abs(frame.scale()-previous.scale())<.002);assertTrue(Math.abs(frame.height()-previous.height())<.03);assertTrue(Math.abs(frame.depth()-previous.depth())<.03);previous=frame;
  }
  assertEquals(EntranceActorTrack.NATIVE,EscapeActorTrack.at(0).pose());assertEquals(EntranceActorTrack.NATIVE,EscapeActorTrack.at(8000).pose());
 }
 @Test void finaleKindsChooseTheCorrectPerformanceAndRejectUnknownKinds() {
  assertTrue(FinaleActorTrack.at(4600,0).pose().wingYaw()<0);
  assertTrue(FinaleActorTrack.at(4600,1).pose().wingYaw()>0);
  assertThrows(IllegalArgumentException.class,()->FinaleActorTrack.at(2000,2));
 }
 private double[] angles(EntranceActorTrack.Pose p) {return new double[]{p.headPitch(),p.headYaw(),p.neckPitch(),p.chestPitch(),p.wingYaw(),p.wingPitch(),p.shoulderRoll(),p.tipYaw(),p.mouthPitch()};}
}
