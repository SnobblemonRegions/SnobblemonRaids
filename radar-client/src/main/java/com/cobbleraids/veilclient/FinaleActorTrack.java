package com.cobbleraids.veilclient;
/** Common render transforms for the two existing terminal cue kinds. */
public final class FinaleActorTrack {
 public record Frame(EntranceActorTrack.Pose pose,double scale,double height,double depth,boolean visible) {}
 private FinaleActorTrack() {}
 public static Frame at(long age,int kind) {
  return switch(kind) {case 0->VictoryActorTrack.at(age);case 1->EscapeActorTrack.at(age);default->throw new IllegalArgumentException("Invalid finale kind");};
 }
}
