package com.cobbleraids.veilclient;

/** Compact native-pixel card: party gutter, crown clearance, and a reserved battle-control area. */
record WardGuidanceLayout(int x,int y,int width,int height) {
 int bottom() {return y+height;}
 boolean compact() {return height<36;}
 int hintY() {return bottom()+(compact()?2:6);}
 static WardGuidanceLayout of(int width,int height,boolean crown) {
  if(width<288 || height<240)return null;
  int top=crown?RiftCrownLayout.at(width).reserve(2)+6:40;
  boolean compact=height<300;
  return new WardGuidanceLayout(64,compact?Math.max(110,top):top,Math.min(192,width-128),compact?26:36);
 }
}
