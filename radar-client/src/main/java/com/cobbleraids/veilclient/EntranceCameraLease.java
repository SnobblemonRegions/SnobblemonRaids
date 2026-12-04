package com.cobbleraids.veilclient;

import java.util.LinkedHashSet;
import java.util.UUID;

/** Connection-local, monotonic camera ownership. Dismissed snapshots cannot reacquire it. */
public final class EntranceCameraLease {
 public static final int DURATION=14_000;
 private final int latestStart;
 public EntranceCameraLease() {this(2000);}
 EntranceCameraLease(int latestStart) {if(latestStart<0 || latestStart>DURATION)throw new IllegalArgumentException("Invalid entrance start policy");this.latestStart=latestStart;}
 private long sequence=-1, received, age;
 private UUID scene,event;
 private String dimension="";
 private final LinkedHashSet<UUID> retired=new LinkedHashSet<>();
 public boolean accept(long next,UUID id,UUID boss,String level,int elapsed,boolean active,long now) {
  return accept(next,id,boss,level,elapsed,active,now,false);
 }
 boolean accept(long next,UUID id,UUID boss,String level,int elapsed,boolean active,long now,boolean resourceReload) {
  if(next<0 || elapsed<0 || elapsed>DURATION || next<=sequence) return false;
  sequence=next;
  if(!active) { if(id.equals(scene)) dismiss();return false; }
  if(retired.contains(id)) return false;
  if(scene!=null && !scene.equals(id)) dismiss();
  if(scene==null && elapsed>latestStart) { retire(id);return false; }
  if(scene!=null) {
   if(now<received || !resourceReload && now-received>2200 || !event.equals(boss) || !dimension.equals(level)) {dismiss();return false;}
   age=Math.max(age+now-received,elapsed);
  } else {scene=id;event=boss;dimension=level;age=elapsed;}
  received=now;
  if(age>=DURATION) {dismiss();return false;}
  return true;
 }
 public long elapsed(String level,UUID boss,long now) {
  return elapsed(level,boss,now,false);
 }
 long elapsed(String level,UUID boss,long now,boolean resourceReload) {
  if(scene==null) return -1;
  if(now<received || !resourceReload && now-received>2200 || !dimension.equals(level) || !event.equals(boss) || age+now-received>=DURATION) {dismiss();return -1;}
  return age+now-received;
 }
 public void dismiss() {if(scene!=null)retire(scene);scene=null;}
 private void retire(UUID id) {retired.add(id);while(retired.size()>32)retired.remove(retired.iterator().next());}
 public void clear() {dismiss();retired.clear();sequence=-1;}
}
