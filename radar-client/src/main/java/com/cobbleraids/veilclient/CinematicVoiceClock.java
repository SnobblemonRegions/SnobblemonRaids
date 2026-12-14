package com.cobbleraids.veilclient;
import java.util.LinkedHashSet;
import com.cobbleraids.visual.protocol.CinematicVoiceKey;
import java.util.UUID;

/** Connection-local speech ownership. Late viewers keep subtitles instead of restarting speech. */
final class CinematicVoiceClock {
 record Change(boolean start,boolean stop) {}
 private static final Change NONE=new Change(false,false);
 private final LinkedHashSet<UUID> retired=new LinkedHashSet<>();
 private long sequence=-1,received,baseAge,began;
 private CinematicVoiceKey current;
 private int volume;
 Change accept(long next,CinematicVoiceKey cue,int elapsed,boolean active,int gain,long now) {
  if(next<0 || next<=sequence || elapsed<0 || elapsed>cue.duration() || gain<0 || gain>100)return NONE;
  sequence=next;
  if(retired.contains(cue.id()))return NONE;
  if(!active) {
   retire(cue.id());
   return current!=null && current.id().equals(cue.id())?dismiss():NONE;
  }
  if(current!=null && current.id().equals(cue.id())) {
   if(!current.equals(cue) || volume!=gain) return dismiss();
   if(age(now)<0)return new Change(false,true);
   long projected=baseAge+now-received;
   if(elapsed-(now-began)>250)return dismiss(); // Streaming speech cannot seek to a large visual-clock correction.
   baseAge=Math.max(projected,elapsed);received=now;
   return baseAge>=cue.duration()?dismiss():NONE;
  }
  boolean stop=dismiss().stop();
  if(elapsed>250 || gain==0 || elapsed>=cue.duration()) {retire(cue.id());return new Change(false,stop);}
  current=cue;volume=gain;baseAge=elapsed;received=now;began=now;
  return new Change(true,stop);
 }
 long age(long now) {
  if(current==null)return -1;
  long delta=now-received;
  if(delta<0 || delta>2200 || baseAge+delta>=current.duration()) {dismiss();return -1;}
  return baseAge+delta;
 }
 CinematicVoiceKey current() {return current;}
 int volume() {return volume;}
 Change dismiss() {
  boolean stop=current!=null;
  if(stop)retire(current.id());
  current=null;return new Change(false,stop);
 }
 Change clear() {var result=dismiss();retired.clear();sequence=-1;return result;}
 private void retire(UUID id) {retired.add(id);if(retired.size()>64)retired.removeFirst();}
}
