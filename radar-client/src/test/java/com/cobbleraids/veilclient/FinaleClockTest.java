package com.cobbleraids.veilclient;
import static org.junit.jupiter.api.Assertions.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
class FinaleClockTest {
 @Test void resourceReloadPreservesAbsoluteTimeWithoutExtendingTheFinale() {
  var clock=new FinaleClock();var cue=UUID.randomUUID();var event=UUID.randomUUID();
  assertTrue(clock.accept(1,cue,event,"arena",0,1000,true,1000));clock.resourceReload(true,1100);
  assertEquals(5000,clock.age("arena",event,5000));clock.resourceReload(false,6000);
  assertTrue(clock.accept(2,cue,event,"arena",0,6000,true,6000));assertEquals(6500,clock.age("arena",event,6500));
  clock.resourceReload(true,7000);assertEquals(-1,clock.age("arena",event,11000));assertFalse(clock.accept(3,cue,event,"arena",0,10000,true,11100));
 }
 @Test void reloadGraceEndsAndNormalPacketGapsStillRetireTheScene() {
  var clock=new FinaleClock();var cue=UUID.randomUUID();var event=UUID.randomUUID();clock.accept(1,cue,event,"arena",0,0,true,0);
  clock.resourceReload(true,100);clock.resourceReload(false,4000);assertEquals(5000,clock.age("arena",event,5000));
  assertEquals(-1,clock.age("arena",event,6201));assertFalse(clock.accept(2,cue,event,"arena",0,6300,true,6300));
  clock.clear();clock.accept(1,cue,event,"arena",0,0,true,0);assertEquals(-1,clock.age("arena",event,2201));
 }
 @Test void resourceReloadCannotUndoStopOrDimensionRetirement() {
  var clock=new FinaleClock();var cue=UUID.randomUUID();var event=UUID.randomUUID();clock.accept(1,cue,event,"arena",0,0,true,0);clock.resourceReload(true,100);
  assertFalse(clock.accept(2,cue,event,"arena",0,11000,false,3000));assertFalse(clock.accept(3,cue,event,"arena",0,3100,true,3100));
  clock.clear();clock.accept(1,cue,event,"arena",0,0,true,0);clock.resourceReload(true,100);
  assertEquals(-1,clock.age("elsewhere",event,3000));assertFalse(clock.accept(2,cue,event,"arena",0,3100,true,3100));
 }
 @Test void lateSnapshotsUseTheCurrentTimeAndCannotRestartAfterTheirDeadline() {
  var clock=new FinaleClock();var cue=UUID.randomUUID();var event=UUID.randomUUID();
  assertTrue(clock.accept(1,cue,event,"arena",1,7000,true,100));assertEquals(7500,clock.age("arena",event,600));
  assertEquals(-1,clock.age("arena",event,1100));assertFalse(clock.accept(2,cue,event,"arena",1,7900,true,1200));
 }
 @Test void skipStaleStopsAndConnectionResetRespectTheCurrentScene() {
  var clock=new FinaleClock();var cue=UUID.randomUUID();var event=UUID.randomUUID();clock.accept(5,cue,event,"arena",0,0,true,100);
  clock.accept(4,cue,event,"arena",0,11000,false,200);assertEquals(100,clock.age("arena",event,200));
  assertFalse(clock.accept(6,cue,event,"arena",1,100,true,200));assertEquals(100,clock.age("arena",event,200));
  clock.dismiss();assertFalse(clock.accept(7,cue,event,"arena",0,500,true,600));
  clock.clear();assertTrue(clock.accept(1,cue,event,"arena",0,0,true,1000));assertEquals(-1,clock.age("elsewhere",event,1100));
 }
}
