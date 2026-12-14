package com.cobbleraids.veilclient;
import static org.junit.jupiter.api.Assertions.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
class CinematicSoundTimelineTest {
 @Test void aCueStartsOnceAndRepeatedSnapshotsDoNotRepeatItsBeat() {
  var timeline=new CinematicSoundTimeline();
  var scene=new CinematicSoundTimeline.Scene(UUID.randomUUID(),UUID.randomUUID(),CinematicSoundScore.Kind.ENTRANCE,0);
  var first=timeline.update(scene,25);
  assertFalse(first.stopOwned());assertEquals(1,first.play().size());assertEquals(0,first.play().getFirst().atMillis());
  assertTrue(timeline.update(scene,25).play().isEmpty());assertTrue(timeline.update(scene,100).play().isEmpty());
 }
 @Test void lateArrivalAndStalledTicksSkipOldBeatsWithoutABurst() {
  var timeline=new CinematicSoundTimeline();
  var scene=entrance();
  assertTrue(timeline.update(scene,700).play().isEmpty());
  assertEquals(900,timeline.update(scene,1000).play().getFirst().atMillis());
  assertTrue(timeline.update(scene,5000).play().isEmpty());
  assertEquals(6800,timeline.update(scene,6900).play().getFirst().atMillis());
  assertTrue(timeline.update(scene,6900).play().isEmpty());
 }
 @Test void aLongStallEmitsOnlyTheLatestFreshMoment() {
  var timeline=new CinematicSoundTimeline();var scene=entrance();
  timeline.update(scene,0);
  var resumed=timeline.update(scene,10600);
  assertEquals(1,resumed.play().size());assertEquals(10500,resumed.play().getFirst().atMillis());
 }
 @Test void interruptedSoundStopsAndCannotResumeTheOldCue() {
  var timeline=new CinematicSoundTimeline();var scene=entrance();
  timeline.update(scene,0);
  assertTrue(timeline.update(null,-1).stopOwned());
  assertFalse(timeline.update(null,-1).stopOwned());
  assertTrue(timeline.update(scene,950).play().isEmpty());
 }
 @Test void rewindAndExpiryRetireTheCue() {
  var timeline=new CinematicSoundTimeline();var scene=entrance();
  timeline.update(scene,1000);
  assertTrue(timeline.update(scene,900).stopOwned());
  assertTrue(timeline.update(scene,2700).play().isEmpty());
  var next=entrance();timeline.update(next,0);
  assertTrue(timeline.update(next,14000).stopOwned());
  assertTrue(timeline.update(next,0).play().isEmpty());
 }
 @Test void replacingACueStopsItAndAStaleSnapshotCannotStopItsSuccessor() {
  var timeline=new CinematicSoundTimeline();var old=entrance();var next=entrance();
  timeline.update(old,0);
  assertTrue(timeline.update(next,0).stopOwned());
  assertFalse(timeline.update(old,950).stopOwned());
  assertEquals(900,timeline.update(next,950).play().getFirst().atMillis());
 }
 @Test void aCueCannotChangeItsEventOrTrackAndAConnectionResetCanStartFresh() {
  var timeline=new CinematicSoundTimeline();var original=entrance();
  timeline.update(original,0);
  var altered=new CinematicSoundTimeline.Scene(original.cue(),UUID.randomUUID(),CinematicSoundScore.Kind.ESCAPE,0);
  var rejected=timeline.update(altered,0);
  assertTrue(rejected.stopOwned());assertTrue(rejected.play().isEmpty());
  assertTrue(timeline.update(original,1000).play().isEmpty());
  timeline.reset();
  assertEquals(1,timeline.update(original,0).play().size());
  assertTrue(timeline.reset().stopOwned());
  assertFalse(timeline.reset().stopOwned());
 }
 @Test void aStaleInvalidSnapshotCannotDismissTheNewCue() {
  var timeline=new CinematicSoundTimeline();var old=entrance();var next=entrance();
  timeline.update(old,0);timeline.update(next,0);
  assertFalse(timeline.update(old,-1).stopOwned());
  assertEquals(900,timeline.update(next,950).play().getFirst().atMillis());
 }
 private static CinematicSoundTimeline.Scene entrance() {
  return new CinematicSoundTimeline.Scene(UUID.randomUUID(),UUID.randomUUID(),CinematicSoundScore.Kind.ENTRANCE,0);
 }
}
