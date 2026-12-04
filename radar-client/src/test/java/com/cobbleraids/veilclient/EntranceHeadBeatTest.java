package com.cobbleraids.veilclient;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class EntranceHeadBeatTest {
 @Test void headLiftWaitsForTheCloserApproachWithoutChangingTheSceneDeadline() {
  assertTrue(EntranceActorTrack.at(3000).headPitch()>Math.toRadians(12));
  assertTrue(EntranceActorTrack.at(7000).headPitch()<Math.toRadians(-8));
  assertTrue(EntranceActorTrack.at(3000).neckPitch()>Math.toRadians(3));
  assertEquals(EntranceActorTrack.NATIVE,EntranceActorTrack.at(14000));
 }
}
