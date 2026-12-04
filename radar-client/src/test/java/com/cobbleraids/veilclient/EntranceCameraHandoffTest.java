package com.cobbleraids.veilclient;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class EntranceCameraHandoffTest {
 @Test void aCloseFirstPersonHandoffDoesNotRenderThePlayerFromInsideTheirHead() {
  assertFalse(EntranceCameraTrack.detached(.41));assertFalse(EntranceCameraTrack.detached(0));
  assertTrue(EntranceCameraTrack.detached(4));
 }
}
