package com.cobbleraids.veilclient;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class BattleFinaleLayoutTest {
 @Test void supportedBattleViewportsSeparateResultCaptionAndControls() {
  for(int[] size:new int[][]{{320,240},{426,240},{640,360},{960,540}}) {
   var area=CaptionLayout.battle(size[0],size[1],3,0);
   assertTrue(area.top()>=FinaleTitle.headerTop(true)+38);
   assertTrue(area.bottom()<=154);assertTrue(area.right()-area.left()<=192);
   assertTrue(area.left()>=72 && area.right()<=size[0]-72);
  }
 }
 @Test void longPagesStayInTheDockAndUnusableViewportsAreRejected() {
  int pages=CaptionLayout.battle(320,240,30,0).pages();assertTrue(pages>1);
  for(int page=0;page<pages;page++) {
   var area=CaptionLayout.battle(320,240,30,page*2200L);
   assertTrue(area.top()>=86 && area.bottom()<=154);
  }
  assertThrows(IllegalArgumentException.class,()->CaptionLayout.battle(320,199,3,0));
 }
}
