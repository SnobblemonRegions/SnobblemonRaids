package com.cobbleraids.veilclient;
import java.util.UUID;
/** Independent post-event lifetime, with the established sequence, watchdog and retirement policy. */
public final class FinaleClock {
 private final EntranceCameraLease lease=new EntranceCameraLease(14000);
 private UUID cue;
 private int kind;
 private boolean reloading;
 private long reloadGraceUntil=-1;
 /** Only the actual resource overlay may suspend packet freshness; scene time never pauses. */
 public void resourceReload(boolean active,long now) {
  if(active) {reloading=true;reloadGraceUntil=-1;}
  else if(reloading) {reloading=false;reloadGraceUntil=now+2200;}
 }
 private boolean reloadGrace(long now) {return reloading || reloadGraceUntil>=0 && now<=reloadGraceUntil;}
 public boolean accept(long sequence,UUID id,UUID event,String dimension,int type,int elapsed,boolean active,long now) {
  if(type<0 || type>1 || elapsed<0 || elapsed>FinaleChoreography.duration(type) || id.equals(cue) && type!=kind)return false;
  boolean accepted=lease.accept(sequence,id,event,dimension,elapsed,active,now,reloadGrace(now));
  if(accepted) {cue=id;kind=type;if(elapsed>=FinaleChoreography.duration(kind)) {lease.dismiss();return false;}}
  return accepted;
 }
 public long age(String dimension,UUID event,long now) {
  long age=lease.elapsed(dimension,event,now,reloadGrace(now));if(age>=FinaleChoreography.duration(kind)) {dismiss();return -1;}return age;
 }
 public void dismiss() {lease.dismiss();reloading=false;reloadGraceUntil=-1;}
 public void clear() {lease.clear();cue=null;kind=0;reloading=false;reloadGraceUntil=-1;}
}
