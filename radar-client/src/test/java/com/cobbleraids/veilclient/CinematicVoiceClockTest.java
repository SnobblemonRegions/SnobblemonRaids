package com.cobbleraids.veilclient;
import com.cobbleraids.visual.protocol.CinematicVoiceKey;
import static org.junit.jupiter.api.Assertions.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
class CinematicVoiceClockTest {
 private static CinematicVoiceKey cue() {return new CinematicVoiceKey(UUID.randomUUID(),UUID.randomUUID(),"cobbleraids:world_boss_realm","distortion_entrance_first_v2","a".repeat(64),14000,0);}
 @Test void anAcceptedCueStartsOnlyOnceAndLateListenersDoNotHearRestartedSpeech() {
  var clock=new CinematicVoiceClock();var cue=cue();
  assertTrue(clock.accept(1,cue,0,true,100,1000).start());
  assertFalse(clock.accept(2,cue,500,true,100,1500).start());
  assertEquals(750,clock.age(1750));
  var late=new CinematicVoiceClock();
  assertFalse(late.accept(1,cue,1000,true,100,1000).start());
  assertFalse(late.accept(2,cue,0,true,100,1100).start());
 }
 @Test void replacementSkipAndVolumeChangesStopOnlyTheOwnedCue() {
  var clock=new CinematicVoiceClock();var first=cue();var next=cue();
  clock.accept(1,first,0,true,100,1000);
  assertTrue(clock.accept(2,next,0,true,100,1100).stop());
  assertFalse(clock.accept(3,first,14000,false,100,1200).stop());
  assertEquals(next,clock.current());
  assertTrue(clock.accept(4,next,200,true,0,1300).stop());
  assertFalse(clock.accept(5,next,0,true,100,1400).start());
  assertTrue(clock.accept(6,cue(),0,true,100,1500).start());
  assertTrue(clock.dismiss().stop());assertFalse(clock.dismiss().stop());
 }
 @Test void staleHeartbeatClockReversalAndDurationCannotKeepAudioAlive() {
  var clock=new CinematicVoiceClock();var first=cue();clock.accept(1,first,0,true,100,1000);
  assertEquals(-1,clock.age(3300));
  assertFalse(clock.accept(2,first,0,true,100,3400).start());
  var second=cue();clock.accept(3,second,0,true,100,5000);assertEquals(-1,clock.age(4999));
  var shortCue=new CinematicVoiceKey(UUID.randomUUID(),UUID.randomUUID(),"minecraft:overworld","distortion_escape_v1","b".repeat(64),8000,2);
  clock.accept(4,shortCue,0,true,100,10000);
  for(int i=1;i<16;i++)clock.accept(4+i,shortCue,i*500,true,100,10000+i*500);
  assertEquals(-1,clock.age(18000));
 }
 @Test void aLateHeartbeatReportsAnImmediateStopWithoutWaitingForTheNextTick() {
  var clock=new CinematicVoiceClock();var cue=cue();clock.accept(1,cue,0,true,100,1000);
  assertTrue(clock.accept(2,cue,2300,true,100,3300).stop());
  assertNull(clock.current());
 }
 @Test void aLargeTimelineCorrectionFallsBackInsteadOfLeavingSpeechBehindItsSubtitles() {
  var clock=new CinematicVoiceClock();var first=cue();clock.accept(1,first,0,true,100,1000);
  assertFalse(clock.accept(2,first,200,true,100,1100).stop(),"Small network corrections keep the current utterance");
  assertTrue(clock.accept(3,first,1600,true,100,1200).stop(),"Speech cannot seek forward with a large visual correction");
  assertNull(clock.current());
  assertFalse(clock.accept(4,first,0,true,100,1300).start());
 }
 @Test void smallCorrectionsCannotAccumulateBeyondTheActualSpeechPlayhead() {
  var clock=new CinematicVoiceClock();var cue=cue();clock.accept(1,cue,0,true,100,1000);
  assertFalse(clock.accept(2,cue,200,true,100,1100).stop());
  assertFalse(clock.accept(3,cue,400,true,100,1200).stop());
  assertTrue(clock.accept(4,cue,600,true,100,1300).stop());
 }
}
