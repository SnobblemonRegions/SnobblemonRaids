package com.cobbleraids.veilclient;

/** Authored wing-only block-light floor. Sky light and brighter original material light survive. */
final class WingReadability {
 private WingReadability() {}
 static int apply(int packed,long elapsed) {
  if(elapsed<=0 || elapsed>=14000)return packed;
  double strength=smooth(elapsed/900.0)*(1-smooth((elapsed-11500)/2500.0));
  int minimum=(int)Math.round(7*strength)<<4;
  return (packed&0xFFFF0000)|Math.max(packed&0xFFFF,minimum);
 }
 private static double smooth(double t) {t=Math.clamp(t,0,1);return t*t*t*(t*(t*6-15)+10);}
}
