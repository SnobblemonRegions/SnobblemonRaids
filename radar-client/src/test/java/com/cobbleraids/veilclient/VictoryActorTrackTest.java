package com.cobbleraids.veilclient;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class VictoryActorTrackTest {
 @Test void victoryStrugglesBowsThenMakesItsVowBeforeWithdrawing() {
  assertTrue(VictoryActorTrack.at(500).pose().headPitch()<Math.toRadians(-5));
  var bound=VictoryActorTrack.at(5500);assertTrue(bound.pose().headPitch()>Math.toRadians(10));assertTrue(bound.pose().wingYaw()<Math.toRadians(-12));
  var vow=VictoryActorTrack.at(8300);assertTrue(vow.visible());assertEquals(1,vow.scale());assertTrue(vow.pose().headPitch()<Math.toRadians(-5));assertTrue(vow.pose().mouthPitch()>Math.toRadians(3));
  var retreat=VictoryActorTrack.at(9600);assertTrue(retreat.visible());assertTrue(retreat.scale()<.8);assertTrue(retreat.height()>2);assertTrue(retreat.depth()<-2);
  assertFalse(VictoryActorTrack.at(10600).visible());assertFalse(VictoryActorTrack.at(11000).visible());assertFalse(VictoryActorTrack.at(-1).visible());
 }
 @Test void absoluteTimeMotionIsFiniteBoundedContinuousAndDoesNotPopAtTheHandoff() {
  double[] previous=values(VictoryActorTrack.at(0));
  for(int time=1;time<=11000;time++) {
   var frame=VictoryActorTrack.at(time);assertEquals(frame,VictoryActorTrack.at(time));double[] current=values(frame);
   for(int i=0;i<9;i++) {assertTrue(Double.isFinite(current[i]));assertTrue(Math.abs(current[i])<=Math.toRadians(25));assertTrue(Math.abs(current[i]-previous[i])<.005);}
   assertTrue(frame.scale()>=0 && frame.scale()<=1);assertTrue(frame.height()>=0 && frame.height()<=12);assertTrue(frame.depth()>=-12 && frame.depth()<=0);
   assertTrue(Math.abs(current[9]-previous[9])<.002);assertTrue(Math.abs(current[10]-previous[10])<.02);assertTrue(Math.abs(current[11]-previous[11])<.02);
   previous=current;
  }
  assertEquals(EntranceActorTrack.NATIVE,VictoryActorTrack.at(0).pose());assertEquals(EntranceActorTrack.NATIVE,VictoryActorTrack.at(11000).pose());
 }
 private double[] values(FinaleActorTrack.Frame f) {var p=f.pose();return new double[]{p.headPitch(),p.headYaw(),p.neckPitch(),p.chestPitch(),p.wingYaw(),p.wingPitch(),p.shoulderRoll(),p.tipYaw(),p.mouthPitch(),f.scale(),f.height(),f.depth()};}
}
