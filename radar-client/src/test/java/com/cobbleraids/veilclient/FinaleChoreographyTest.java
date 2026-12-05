package com.cobbleraids.veilclient;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class FinaleChoreographyTest {
 @Test void escapeRiftRemainsOpenWhileTheBossMakesItsExit() {assertTrue(FinaleChoreography.at(6500,1).rift()>.5);}
 @Test void victoryRiftRemainsOpenForTheFinalVowAndWithdrawal() {assertTrue(FinaleChoreography.at(9000,0).rift()>.5);}
 @Test void victoryReconnectsGoldWhileEscapeNeverUsesVictoryGold() {
  assertTrue(FinaleChoreography.at(5000,0).gold()>.8);
  assertEquals(0,FinaleChoreography.at(5000,1).gold());
  assertTrue(FinaleChoreography.at(4000,1).rift()>.5);
 }
 @Test void bothScoresAreSmoothBoundedAndCompletelyGoneAtTheirDeadlines() {
  for(int kind=0;kind<2;kind++) {
   assertEquals(0,FinaleChoreography.at(0,kind).strength());
   assertEquals(0,FinaleChoreography.at(FinaleChoreography.duration(kind),kind).strength());
   double previous=0;
   for(int t=16;t<FinaleChoreography.duration(kind);t+=16) {
    var f=FinaleChoreography.at(t,kind);
    for(double n:new double[]{f.strength(),f.gold(),f.rift(),f.progress()})assertTrue(Double.isFinite(n) && n>=0 && n<=1);
    assertTrue(Math.abs(f.strength()-previous)<.06);previous=f.strength();
   }
  }
  assertThrows(IllegalArgumentException.class,()->FinaleChoreography.at(100,2));
 }
}
