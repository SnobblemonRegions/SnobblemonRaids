package com.cobbleraids.veilclient;

/** Visual chrome only. Never owns or extends the camera/input lease. */
public final class EntranceHudTimeline {
 private double last,releaseFrom;
 private long previous=Long.MIN_VALUE,released=Long.MIN_VALUE,deadline=Long.MAX_VALUE;
 private boolean directed;
 public double opacity(boolean directing,long sceneAge,long now) {
  if(now<previous)clear();
  previous=now;
  if(directing) {
   directed=true;released=Long.MIN_VALUE;deadline=now+Math.max(0,14000-sceneAge);
   return last=Math.min(smooth(sceneAge/500.0),smooth((14000-sceneAge)/1000.0));
  }
  if(now>=deadline) {directed=false;released=Long.MIN_VALUE;return last=0;}
  if(directed) {directed=false;released=now;releaseFrom=last;}
  return last=released==Long.MIN_VALUE?0:releaseFrom*(1-smooth((now-released)/300.0));
 }
 public void clear() {last=0;releaseFrom=0;previous=Long.MIN_VALUE;released=Long.MIN_VALUE;deadline=Long.MAX_VALUE;directed=false;}
 private static double smooth(double value) {double t=Math.clamp(value,0,1);return t*t*t*(t*(t*6-15)+10);}
}
