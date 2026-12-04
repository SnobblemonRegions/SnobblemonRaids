package com.cobbleraids.veilclient;

/** One bounded pause per continuous directed view. Returned offset is consumed exactly once. */
public final class NotificationPause {
 private long start=-1;
 private boolean exhausted;
 public long update(boolean holding,long now) {
  if(holding) {
   if(exhausted)return 0;
   if(start<0 || now<start)start=now;
   if(now-start<14000)return 0;
   start=-1;exhausted=true;return 14000;
  }
  long offset=start<0?0:Math.clamp(now-start,0,14000);
  start=-1;exhausted=false;return offset;
 }
 public boolean paused() {return start>=0;}
}
