package com.cobbleraids.worldboss;
import static org.junit.jupiter.api.Assertions.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
class WorldBossFinaleAudienceTest {
 @Test void explicitDismissalSurvivesReconnectUntilANewScene() {
  var viewer=UUID.randomUUID();var audience=new WorldBossFinaleAudience(0,11000);audience.offer(viewer,new Object(),100);
  audience.dismiss(viewer);assertNull(audience.offer(viewer,new Object(),1000));
  assertNotNull(new WorldBossFinaleAudience(2000,8000).offer(viewer,new Object(),2500));
 }
 @Test void lateFlashesAreSuppressedButExistingViewersFinishTheirScene() {
  var audience=new WorldBossFinaleAudience(0,11000);var viewer=UUID.randomUUID();var connection=new Object();audience.offer(viewer,connection,0);
  assertNull(audience.offer(UUID.randomUUID(),new Object(),10500));assertNull(audience.offer(viewer,new Object(),10500));
  assertEquals(10500,audience.offer(viewer,connection,10500).elapsed());assertEquals(-1,audience.elapsed(11000));assertEquals(-1,audience.elapsed(-1));
 }
 @Test void capacityIncludesRetiredMembersSoSkipCannotBeEvicted() {
  var audience=new WorldBossFinaleAudience(0,11000);var skipped=UUID.randomUUID();audience.offer(skipped,new Object(),0);audience.dismiss(skipped);
  for(int i=1;i<75;i++)assertNotNull(audience.offer(UUID.randomUUID(),new Object(),100));
  assertNull(audience.offer(UUID.randomUUID(),new Object(),200));assertNull(audience.offer(skipped,new Object(),300));
 }
 @Test void lateEntryAndReconnectUseTheOriginalSceneEpoch() {
  var audience=new WorldBossFinaleAudience(100,11000);var viewer=UUID.randomUUID();var first=new Object();
  var late=audience.offer(viewer,first,3100);assertTrue(late.changed());assertEquals(3000,late.elapsed());
  assertFalse(audience.offer(viewer,first,4100).changed());
  var reconnected=audience.offer(viewer,new Object(),6100);assertTrue(reconnected.changed());assertEquals(6000,reconnected.elapsed());
 }
}
