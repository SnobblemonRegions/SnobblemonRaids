package com.cobbleraids.veilclient;

/** A persistent objective may refresh after a gap, but never from an older packet or connection. */
final class WardGuidanceClock {
 private long sequence=-1,received;
 private boolean active;
 boolean accept(long next,boolean enabled,long now) {
  if(next<0 || next<=sequence)return false;
  sequence=next;received=now;active=enabled;return true;
 }
 long age(long now) {if(!active)return -1;if(now<received || now-received>=2000) {active=false;return -1;}return now-received;}
 void clear() {sequence=-1;active=false;received=0;}
}
