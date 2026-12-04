package com.cobbleraids.veilclient;
import java.util.UUID;

/** Short world-only lease; reuses the entrance's verified connection/sequence/retirement policy. */
public final class WardBeatClock {
 private final EntranceCameraLease lease=new EntranceCameraLease(3000);
 public boolean accept(long sequence,UUID cue,UUID event,String dimension,int elapsed,boolean active,long now) {
  if(elapsed<0 || elapsed>3000)return false;
  boolean accepted=lease.accept(sequence,cue,event,dimension,elapsed,active,now);
  if(accepted && elapsed>=3000) {lease.dismiss();return false;}
  return accepted;
 }
 public long age(String dimension,UUID event,long now) {
  long age=lease.elapsed(dimension,event,now);
  if(age>=3000) {lease.dismiss();return -1;}
  return age;
 }
 public void clear() {lease.clear();}
 public void dismiss() {lease.dismiss();}
}
