package com.cobbleraids.worldboss;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.UUID;

/** Observes actual ward receipts. Cosmetic beats never block the ward clock or scoring. */
public final class WorldBossWardPresentation {
 public static final int DURATION=3000;
 public enum Kind { OPEN, SUCCESS, FAILED }
 public record Beat(int serial,Kind kind,int elapsed) {}
 private UUID event;
 private final WorldBossWards.Status[] seen=new WorldBossWards.Status[2];
 private final ArrayDeque<Beat> pending=new ArrayDeque<>();
 private Beat current;
 private long began,last;
 public Beat observe(UUID id,WorldBossWards.Snapshot wards,boolean playing,long now) {
  if(!id.equals(event) || now<last || !playing) {
   event=id;Arrays.fill(seen,null);pending.clear();current=null;
   baseline(wards);last=now;return null;
  }
  last=now;
  // Completion precedes a newly opened window in the same authoritative snapshot.
  for(var window:wards.completed()) {
   int i=window.serial()-1;
   if(seen[i]!=window.status()) {
    if(window.status()==WorldBossWards.Status.SUCCESS || window.status()==WorldBossWards.Status.FAILED)
     pending.add(new Beat(window.serial(),window.status()==WorldBossWards.Status.SUCCESS?Kind.SUCCESS:Kind.FAILED,0));
    seen[i]=window.status();
   }
  }
  var active=wards.active();
  if(active!=null && seen[active.serial()-1]==null) {
   seen[active.serial()-1]=WorldBossWards.Status.ACTIVE;pending.add(new Beat(active.serial(),Kind.OPEN,0));
  }
  if(current!=null && now-began>=DURATION)current=null;
  if(current==null && !pending.isEmpty()) {current=pending.removeFirst();began=now;}
  return current==null?null:new Beat(current.serial(),current.kind(),(int)(now-began));
 }
 private void baseline(WorldBossWards.Snapshot wards) {
  for(var window:wards.completed())seen[window.serial()-1]=window.status();
  if(wards.active()!=null)seen[wards.active().serial()-1]=WorldBossWards.Status.ACTIVE;
 }
}
