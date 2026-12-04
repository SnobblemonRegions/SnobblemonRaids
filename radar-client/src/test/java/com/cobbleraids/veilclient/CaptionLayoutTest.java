package com.cobbleraids.veilclient;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class CaptionLayoutTest {
 @Test void highGuiScaleLeavesPartyAndHotbarClear() {
  var layout=CaptionLayout.of(320,240,4,80,0);
  assertEquals(72,layout.left());assertEquals(248,layout.right());
  assertTrue(layout.top()>=48);assertEquals(160,layout.bottom());
  assertEquals(0,layout.first());assertEquals(4,layout.last());
 }
 @Test void longCaptionsPageEveryLineInsideTheSafeArea() {
  boolean[] seen=new boolean[40];int pages=CaptionLayout.of(320,240,40,80,0).pages();
  assertTrue(pages>1);
  for(int page=0;page<pages;page++) {
   var layout=CaptionLayout.of(320,240,40,80,page*2200L);
   assertTrue(layout.top()>=48);assertTrue(layout.bottom()<=160);
   for(int i=layout.first();i<layout.last();i++) {assertFalse(seen[i]);seen[i]=true;}
  }
  for(boolean value:seen)assertTrue(value);
 }
 @Test void battleReserveAndEmptyTextStayBounded() {
  assertTrue(CaptionLayout.of(426,240,8,124,0).bottom()<=116);
  assertEquals(0,CaptionLayout.of(320,240,0,80,0).last());
  var small=CaptionLayout.of(160,120,50,80,Long.MAX_VALUE);
  assertTrue(small.left()>=0 && small.right()<=160 && small.top()>=0);
 }
}
