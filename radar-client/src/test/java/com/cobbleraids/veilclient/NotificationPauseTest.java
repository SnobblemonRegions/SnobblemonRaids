package com.cobbleraids.veilclient;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class NotificationPauseTest {
 @Test void visibleTimersReceiveOneResumeOffset() {
  var pause=new NotificationPause();assertEquals(0,pause.update(false,1000));
  assertEquals(0,pause.update(true,1100));assertEquals(0,pause.update(true,4000));
  assertEquals(3000,pause.update(false,4100));assertEquals(0,pause.update(false,4200));
 }
 @Test void continuousCuesCannotHoldNotificationsBeyondFourteenSeconds() {
  var pause=new NotificationPause();pause.update(true,1000);assertTrue(pause.paused());
  assertEquals(14000,pause.update(true,15000));assertFalse(pause.paused());
  assertEquals(0,pause.update(true,20000));assertFalse(pause.paused());
  pause.update(false,21000);pause.update(true,22000);assertTrue(pause.paused());
 }
 @Test void staleOrRewoundClocksCannotProlongDeferralIndefinitely() {
  var pause=new NotificationPause();pause.update(true,1000);
  assertEquals(14000,pause.update(false,100000));
  pause.update(true,200000);assertEquals(0,pause.update(false,190000));
 }
}
