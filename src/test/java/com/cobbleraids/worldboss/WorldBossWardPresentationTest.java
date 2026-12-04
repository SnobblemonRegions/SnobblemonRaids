package com.cobbleraids.worldboss;

import static org.junit.jupiter.api.Assertions.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class WorldBossWardPresentationTest {
 @Test void recoveryAndRepeatedSnapshotsDoNotReplayHistoricalBeats() {
  var wards=new WorldBossWards();var event=UUID.randomUUID();var track=new WorldBossWardPresentation();
  wards.damaged(100,60,900000,1);
  assertNull(track.observe(event,wards.snapshot(),true,100));
  assertNull(track.observe(event,wards.snapshot(),true,200));
  assertNull(track.observe(event,wards.snapshot(),false,300));
  assertNull(track.observe(event,wards.snapshot(),true,400));
  wards.advance(855000,1);
  assertEquals(WorldBossWardPresentation.Kind.FAILED,track.observe(event,wards.snapshot(),true,500).kind());
  assertNull(track.observe(event,wards.snapshot(),false,600));
  assertNull(track.observe(event,wards.snapshot(),true,700));
 }
 @Test void onlyActualSuccessReceiptsProduceGoldAndCancellationDoesNotProduceFailure() {
  var wards=new WorldBossWards();var event=UUID.randomUUID();var track=new WorldBossWardPresentation();
  track.observe(event,wards.snapshot(),true,0);wards.damaged(100,60,900000,1);
  track.observe(event,wards.snapshot(),true,1);
  UUID player=UUID.randomUUID(),encounter=UUID.randomUUID();
  for(int turn=1;turn<=3;turn++)wards.combat(encounter,player,turn);
  // Meeting the goal is not yet a result. The full authoritative window must close.
  assertNull(track.observe(event,wards.snapshot(),true,4000));
  wards.advance(855000,1);
  assertEquals(WorldBossWardPresentation.Kind.SUCCESS,track.observe(event,wards.snapshot(),true,45000).kind());
  var cancelled=new WorldBossWards();var other=UUID.randomUUID();track.observe(other,cancelled.snapshot(),true,50000);
  cancelled.damaged(100,60,900000,1);track.observe(other,cancelled.snapshot(),true,50001);cancelled.stop();
  assertNull(track.observe(other,cancelled.snapshot(),false,50002));
  assertNull(track.observe(other,cancelled.snapshot(),true,50003));
 }
 @Test void replacementAndClockRewindClearQueuedBeats() {
  var wards=new WorldBossWards();var event=UUID.randomUUID();var track=new WorldBossWardPresentation();
  track.observe(event,wards.snapshot(),true,100);wards.damaged(100,30,900000,1);track.observe(event,wards.snapshot(),true,200);
  wards.advance(855000,1);track.observe(event,wards.snapshot(),true,45000);
  assertNull(track.observe(event,wards.snapshot(),true,50));assertNull(track.observe(event,wards.snapshot(),true,60));
  assertNull(track.observe(UUID.randomUUID(),wards.snapshot(),true,70));
 }
 @Test void thresholdJumpKeepsTheFirstResultBeforeTheSecondOpening() {
  var wards=new WorldBossWards();var track=new WorldBossWardPresentation();var event=UUID.randomUUID();
  assertNull(track.observe(event,wards.snapshot(),true,100));
  wards.damaged(100,30,900000,1);
  var first=track.observe(event,wards.snapshot(),true,200);
  assertEquals(1,first.serial());assertEquals(WorldBossWardPresentation.Kind.OPEN,first.kind());
  wards.advance(855000,1);
  var result=track.observe(event,wards.snapshot(),true,45200);
  assertEquals(1,result.serial());assertEquals(WorldBossWardPresentation.Kind.FAILED,result.kind());
  assertEquals(result.kind(),track.observe(event,wards.snapshot(),true,48199).kind());
  var second=track.observe(event,wards.snapshot(),true,48200);
  assertEquals(2,second.serial());assertEquals(WorldBossWardPresentation.Kind.OPEN,second.kind());
  assertNull(track.observe(event,wards.snapshot(),true,51200));
 }
}
