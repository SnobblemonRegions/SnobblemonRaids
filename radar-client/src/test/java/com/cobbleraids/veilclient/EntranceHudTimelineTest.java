package com.cobbleraids.veilclient;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class EntranceHudTimelineTest {
 @Test void authoredEdgesEaseWithoutChangingCameraOwnership() {
  var fade=new EntranceHudTimeline();
  assertEquals(0,fade.opacity(true,0,1000));
  double middle=fade.opacity(true,250,1250);assertTrue(middle>0 && middle<1);
  assertEquals(1,fade.opacity(true,2000,3000));
  assertEquals(.5,fade.opacity(true,13500,14500),.001);
  assertEquals(0,fade.opacity(false,-1,15000));
 }
 @Test void earlyReleaseFadesChromeButNeverReacquiresControl() {
  var fade=new EntranceHudTimeline();fade.opacity(true,4000,10000);
  assertEquals(1,fade.opacity(false,-1,10000));
  assertEquals(.5,fade.opacity(false,-1,10150),.001);
  assertEquals(0,fade.opacity(false,-1,10300));
  assertEquals(0,fade.opacity(false,-1,11000));
 }
 @Test void clearAndClockRewindReturnNormalHudImmediately() {
  var fade=new EntranceHudTimeline();fade.opacity(true,4000,10000);fade.clear();
  assertEquals(0,fade.opacity(false,-1,10010));
  fade.opacity(true,4000,11000);assertEquals(0,fade.opacity(false,-1,10000));
 }
}
