package com.cobbleraids.veilclient;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class WingReadabilityTest {
 @Test void authoredLightFloorPreservesSkyAndAlreadyBrightMaterials() {
  assertEquals(0x00F00070,WingReadability.apply(0x00F00000,8000));
  assertEquals(0x00500070,WingReadability.apply(0x00500010,8000));
  assertEquals(0x00F000F0,WingReadability.apply(0x00F000F0,8000));
 }
 @Test void transitionsUseNativeLightLevelsAndRestoreNativeLight() {
  assertEquals(0x00F00040,WingReadability.apply(0x00F00000,450));
  for(long time:new long[]{-1,0,14000,Long.MAX_VALUE})assertEquals(0x00500010,WingReadability.apply(0x00500010,time));
 }
}
