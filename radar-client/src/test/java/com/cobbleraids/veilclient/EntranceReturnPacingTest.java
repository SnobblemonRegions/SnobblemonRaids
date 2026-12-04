package com.cobbleraids.veilclient;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class EntranceReturnPacingTest {
 @Test void returnTravelStaysWithinTheReviewBudgetWithoutChangingItsDeadline() {
  var nativePose=new EntranceCameraTrack.Pose(0,1.62,68,180,-8);
  var previous=EntranceCameraTrack.sample(8000,0,0,0,nativePose);double maximum=0;
  for(int time=8016;time<=14000;time+=16) {
   var next=EntranceCameraTrack.sample(time,0,0,0,nativePose);
   double dx=next.x()-previous.x(),dy=next.y()-previous.y(),dz=next.z()-previous.z();
   maximum=Math.max(maximum,Math.sqrt(dx*dx+dy*dy+dz*dz)/.016);previous=next;
  }
  assertTrue(maximum<12,"Return speed was "+maximum+" blocks/s");assertEquals(nativePose,EntranceCameraTrack.sample(14000,0,0,0,nativePose));
 }
}
