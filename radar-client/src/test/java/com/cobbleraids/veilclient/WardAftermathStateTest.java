package com.cobbleraids.veilclient;
import static org.junit.jupiter.api.Assertions.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
class WardAftermathStateTest {
 @Test void holdRetainsEarnedResultsAndReplacementDoesNotMixCharacters() {
  var state=new WardAftermathState();var first=UUID.randomUUID();
  state.accept(1,first,true,1,0,false,100);state.accept(2,first,true,1,0,true,1100);
  assertTrue(state.frame(1500).held());assertEquals(1,state.frame(1500).first());
  var second=UUID.randomUUID();state.accept(3,second,true,0,0,false,1600);
  assertEquals(second,state.frame(2500).event());assertEquals(0,state.frame(2500).first());
 }
 @Test void stopWatchdogAndConnectionClearRemoveTheEnvironment() {
  var state=new WardAftermathState();var event=UUID.randomUUID();state.accept(10,event,true,1,2,false,100);
  assertNull(state.frame(6100));state.accept(11,event,false,0,0,false,6200);assertNull(state.frame(6300));
  state.clear();assertTrue(state.accept(1,event,true,1,2,false,7000));assertNotNull(state.frame(8000));
 }
 @Test void malformedOrOutOfOrderResultsAreRejected() {
  var state=new WardAftermathState();var event=UUID.randomUUID();
  assertThrows(IllegalArgumentException.class,()->state.accept(1,event,true,0,2,false,100));
  assertThrows(IllegalArgumentException.class,()->state.accept(1,event,true,3,0,false,100));
 }
 @Test void completedResultsRestoreAsAStableSnapshotWithoutAnOpeningBeat() {
  var state=new WardAftermathState();var event=UUID.randomUUID();
  assertTrue(state.accept(1,event,true,1,2,false,100));
  var frame=state.frame(1000);assertNotNull(frame);assertEquals(1,frame.ribResult(0));assertEquals(2,frame.ribResult(1));
  assertTrue(frame.opacity()>0);assertFalse(frame.held());
  assertFalse(state.accept(0,event,true,2,1,false,1100));assertEquals(1,state.frame(1100).first());
 }
}
