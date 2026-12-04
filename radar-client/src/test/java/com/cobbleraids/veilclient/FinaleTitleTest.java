package com.cobbleraids.veilclient;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class FinaleTitleTest {
 @Test void outcomeIsSeparateFromLongNamesAndNamesMayContainSeparators() {
  String name="W".repeat(64)+"  /  XXXVIII";
  var title=FinaleTitle.of("REHEARSAL  /  "+name+"  /  CONTAINMENT RESTORED",0,true);
  assertEquals("CONTAINMENT RESTORED",title.outcome());
  assertEquals("REHEARSAL  /  "+name,title.identity());
 }
 @Test void legacyTitlesCannotReplaceTheOutcome() {
  assertEquals("WITHDRAWS",FinaleTitle.of("old server title",1,false).outcome());
  assertEquals("old server title",FinaleTitle.of("old server title",1,false).identity());
 }
 @Test void centralPanelLeavesRoomForPartyHudAtHighGuiScale() {
  assertEquals(176,FinaleTitle.panelWidth(320));
  assertTrue(FinaleTitle.panelWidth(1280)<=320);
  assertTrue(FinaleTitle.panelWidth(80)>0);
 }
}
