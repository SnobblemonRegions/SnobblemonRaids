package com.cobbleraids.veilclient;
import static org.junit.jupiter.api.Assertions.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
class WardBeatClockTest {
 @Test void lateBeatExpiresAtThreeSecondsAndCannotReplayOnRefresh() {
  var clock=new WardBeatClock();var cue=UUID.randomUUID();var event=UUID.randomUUID();
  assertTrue(clock.accept(1,cue,event,"arena",2300,true,100));assertEquals(2500,clock.age("arena",event,300));
  assertEquals(-1,clock.age("arena",event,800));assertFalse(clock.accept(2,cue,event,"arena",2900,true,900));
 }
 @Test void stopStalePacketsAndConnectionResetRespectOwnership() {
  var clock=new WardBeatClock();var cue=UUID.randomUUID();var event=UUID.randomUUID();
  clock.accept(3,cue,event,"arena",0,true,100);clock.accept(2,cue,event,"arena",3000,false,200);
  assertEquals(100,clock.age("arena",event,200));clock.accept(4,cue,event,"arena",3000,false,300);
  assertEquals(-1,clock.age("arena",event,400));clock.clear();assertTrue(clock.accept(1,cue,event,"arena",0,true,500));
  assertEquals(-1,clock.age("elsewhere",event,600));
 }
}
