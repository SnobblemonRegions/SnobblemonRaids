package com.cobbleraids.veilclient;

/** Logical-pixel safe area and bounded paging; all text remains available at native font size. */
public record CaptionLayout(int left,int top,int right,int bottom,int first,int last,int page,int pages) {
 public static int width(int screenWidth) {return Math.max(1,Math.min(420,screenWidth-(screenWidth>=288?144:16)));}
 public static CaptionLayout of(int width,int height,int lines,int reserveBottom,long elapsed) {
  if(width<1 || height<1 || lines<0 || reserveBottom<0)throw new IllegalArgumentException("Invalid caption layout");
  int span=width(width),left=(width-span)/2;
  int bottom=Math.max(1,Math.min(height-4,Math.max(30,height-reserveBottom)));
  int topLimit=Math.min(48,Math.max(0,bottom-30));
  return region(width,lines,span,topLimit,bottom,elapsed);
 }
 public static int battleWidth(int width) {return Math.min(192,width(width));}
 public static CaptionLayout battle(int width,int height,int lines,long elapsed) {
  if(width<288 || height<200 || lines<0)throw new IllegalArgumentException("Battle caption viewport is too small");
  return region(width,lines,battleWidth(width),86,Math.min(154,height-84),elapsed);
 }
 private static CaptionLayout region(int width,int lines,int span,int topLimit,int bottom,long elapsed) {
  int left=(width-span)/2;
  int capacity=Math.max(1,(bottom-topLimit-19)/11);
  int pages=Math.max(1,(lines+capacity-1)/capacity),page=(int)((Math.max(0,elapsed)/2200)%pages);
  int first=page*capacity,last=Math.min(lines,first+capacity);
  int top=Math.max(0,bottom-(last-first)*11-(pages>1?19:8));
  return new CaptionLayout(left,top,left+span,bottom,first,last,page,pages);
 }
}
