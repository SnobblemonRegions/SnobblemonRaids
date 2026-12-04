package com.cobbleraids.veilclient;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class WardChoreographyTest {
 @Test void openingsExpandAndSuccessfulBindingsDrawInward() {
  assertTrue(WardChoreography.at(2000,1,0).radius()>WardChoreography.at(700,1,0).radius());
  assertTrue(WardChoreography.at(2000,1,1).radius()<WardChoreography.at(700,1,1).radius());
 }
 @Test void boundedSmoothScoreReturnsToNeutralWithoutAFlash() {
  for(int serial=1;serial<=2;serial++)for(int kind=0;kind<3;kind++) {
   assertEquals(0,WardChoreography.at(0,serial,kind).strength());assertEquals(0,WardChoreography.at(3000,serial,kind).strength());
   double previous=0;
   for(int age=0;age<=3000;age+=16) {
    var frame=WardChoreography.at(age,serial,kind);assertTrue(Double.isFinite(frame.radius()) && frame.radius()>=0 && frame.radius()<=50);
    assertTrue(frame.strength()>=0 && frame.strength()<=1);assertTrue(Math.abs(frame.strength()-previous)<.09);previous=frame.strength();
   }
  }
  assertThrows(IllegalArgumentException.class,()->WardChoreography.at(100,3,0));
  assertThrows(IllegalArgumentException.class,()->WardChoreography.at(100,1,3));
 }
}
