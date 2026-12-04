package com.cobbleraids.veilclient;

import java.util.UUID;

/** One presentation clock, with independently releasable optional camera ownership. */
public final class EntrancePlayback {
 private final EntranceCameraLease presentation=new EntranceCameraLease(EntranceCameraLease.DURATION);
 private final EntranceCameraLease camera=new EntranceCameraLease();
 private UUID perspectiveScene;
 private Object perspective;
 /** A deliberate perspective change retires camera ownership for this cue, not its world score. */
 public boolean perspective(UUID scene,Object current) {
  java.util.Objects.requireNonNull(scene);java.util.Objects.requireNonNull(current);
  if(!scene.equals(perspectiveScene)) {perspectiveScene=scene;perspective=current;return true;}
  if(perspective!=current) {camera.dismiss();return false;}return true;
 }
 public boolean accept(long sequence,UUID scene,UUID event,String dimension,int elapsed,boolean active,long now,boolean cameraEnabled) {
  boolean accepted=presentation.accept(sequence,scene,event,dimension,elapsed,active,now);
  if(accepted || !active)camera.accept(sequence,scene,event,dimension,elapsed,active,now);
  if(accepted && !cameraEnabled)camera.dismiss();
  return accepted;
 }
 public long presentationAge(String dimension,UUID event,long now) {return presentation.elapsed(dimension,event,now);}
 public long cameraAge(String dimension,UUID event,long now) {return camera.elapsed(dimension,event,now);}
 public void releaseCamera() {camera.dismiss();}
 public void skip() {presentation.dismiss();camera.dismiss();}
 public void clear() {presentation.clear();camera.clear();perspectiveScene=null;perspective=null;}
}
