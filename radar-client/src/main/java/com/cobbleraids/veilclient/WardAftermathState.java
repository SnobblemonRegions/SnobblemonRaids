package com.cobbleraids.veilclient;
import java.util.UUID;

/** Stable authoritative results, never a replay of an opening/result cinematic. */
public final class WardAftermathState {
 public record Frame(UUID event,int first,int second,boolean held,double opacity) {
  public int ribResult(int rib) {if(rib<0 || rib>=6)throw new IllegalArgumentException("Invalid ward rib");return rib%2==0?first:second;}
 }
 private final VeilTimeline clock=new VeilTimeline();
 private UUID event;
 private int first,second;
 private boolean held;
 public boolean accept(long sequence,UUID id,boolean active,int one,int two,boolean paused,long now) {
  if(id==null || sequence<0 || one<0 || one>2 || two<0 || two>2 || two!=0 && one==0)throw new IllegalArgumentException("Invalid ward aftermath");
  if(!clock.accept(sequence,now,active,event!=null && !event.equals(id)))return false;
  event=id;first=one;second=two;held=paused;return true;
 }
 public Frame frame(long now) {
  double opacity=clock.opacity(now);return opacity<=0?null:new Frame(event,first,second,held,opacity);
 }
 public void clear() {clock.clear();event=null;first=0;second=0;held=false;}
}
