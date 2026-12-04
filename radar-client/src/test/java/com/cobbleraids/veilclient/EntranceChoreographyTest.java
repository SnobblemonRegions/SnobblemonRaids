package com.cobbleraids.veilclient;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class EntranceChoreographyTest {
 @Test void startsAndEndsInTheUnmodifiedStablePresentation() {
  for(long time:new long[]{-1,0,14000,20000}) {
   var frame=EntranceChoreography.at(time);
   assertEquals(1,frame.veilOpacity(),1e-8);assertEquals(1,frame.mantleOpacity(),1e-8);
   assertEquals(0,frame.sealEnergy(),1e-8);assertEquals(0,frame.roseEnergy(),1e-8);
  }
 }
 @Test void processionAndRibsLeadIntoTheReveal() {
  assertTrue(EntranceChoreography.at(2000).sealEnergy()>.5);
  assertTrue(EntranceChoreography.at(2000).veilOpacity()<.6);
  assertTrue(EntranceChoreography.ribEnergy(4500,0,14)>EntranceChoreography.ribEnergy(4500,5,30));
  assertTrue(EntranceChoreography.at(10000).veilOpacity()>.95);
  assertTrue(EntranceChoreography.at(10000).mantleOpacity()>.95);
 }
 @Test void everySignalIsFiniteBoundedAndFrameContinuous() {
  var previous=EntranceChoreography.at(0);
  for(long time=16;time<=14000;time+=16) {
   var frame=EntranceChoreography.at(time);
   for(double n:new double[]{frame.strength(),frame.veilOpacity(),frame.mantleOpacity(),frame.sealEnergy(),frame.roseEnergy(),frame.riftEnergy()})assertTrue(Double.isFinite(n)&&n>=0&&n<=1);
   assertTrue(Math.abs(frame.veilOpacity()-previous.veilOpacity())<.05);
   assertTrue(Math.abs(frame.sealEnergy()-previous.sealEnergy())<.05);previous=frame;
  }
 }

 @Test void silhouetteRiftGrowsAtTheRevealAndClearsBeforeTheEnd() {
  assertEquals(0,EntranceChoreography.at(2000).riftEnergy(),1e-8);
  assertTrue(EntranceChoreography.at(8000).riftEnergy()>.9);
  assertEquals(0,EntranceChoreography.at(13500).riftEnergy(),1e-8);
 }
}
