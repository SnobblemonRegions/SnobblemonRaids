package com.cobbleraids.veilclient;
import static org.junit.jupiter.api.Assertions.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
class EntranceProtocolCompatibilityTest {
 @Test void authoredStoryPacketUsesItsOwnClassWithoutChangingOlderConstructors() throws Exception {
  var type=Class.forName("com.cobbleraids.visual.protocol.EntranceStoryPayload",false,getClass().getClassLoader());
  assertNotNull(type.getConstructor(long.class,UUID.class,UUID.class,String.class,double.class,double.class,double.class,int.class,boolean.class,boolean.class,String.class,String.class));
 }
 @Test void legacyPacketRetainsItsPublishedConstructor() throws Exception {
  var type=Class.forName("com.cobbleraids.visual.protocol.EntrancePreviewPayload",false,getClass().getClassLoader());
  assertNotNull(type.getConstructor(long.class,UUID.class,UUID.class,String.class,double.class,double.class,double.class,int.class,boolean.class));
 }
 @Test void newPresentationPacketAddsPreferencesUnderADistinctClass() throws Exception {
  var type=Class.forName("com.cobbleraids.visual.protocol.EntrancePresentationPayload",false,getClass().getClassLoader());
  assertNotNull(type.getConstructor(long.class,UUID.class,UUID.class,String.class,double.class,double.class,double.class,int.class,boolean.class,boolean.class));
 }
}
