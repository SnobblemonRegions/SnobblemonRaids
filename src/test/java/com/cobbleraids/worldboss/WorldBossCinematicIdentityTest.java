package com.cobbleraids.worldboss;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class WorldBossCinematicIdentityTest {
 @Test void recordedTranscriptWinsOverTodaysScriptCatalogue() {
  var campaign=WorldBossCampaignTest.open();var event=campaign.require(WorldBossCampaignTest.KEY);
  var script=new WorldBossSceneScript("archived_v1",WorldBossSceneScript.Kind.VICTORY,11000,java.util.List.of(new WorldBossSceneScript.Beat(0,"The original recorded chapter.")));
  var key=new WorldBossSceneLedger.Key(event.eventId(),WorldBossSceneScript.Kind.VICTORY);
  var receipt=new WorldBossSceneLedger.Receipt(key,event.characterId(),event.name(),event.awakening(),WorldBossCampaignTest.COMBAT+1,"minecraft:overworld",0,64,0,32,script,"a".repeat(64));
  var identity=WorldBossCinematicIdentity.resolve(event.eventId(),event.definition(),false,campaign,new WorldBossSceneLedger(java.util.Map.of(key,receipt)),key.kind());
  assertEquals("a".repeat(64),identity.voiceHash());assertSame(script,identity.script());assertEquals("The original recorded chapter.",identity.line(9000));
 }
 @Test void untrackedLiveEventsAndMismatchedDefinitionsNeverBorrowAnotherSeason() {
  var campaign=WorldBossCampaignTest.open();var event=campaign.require(WorldBossCampaignTest.KEY);
  assertThrows(IllegalArgumentException.class,()->WorldBossCinematicIdentity.resolve(java.util.UUID.randomUUID(),event.definition(),false,campaign,new WorldBossSceneLedger(),WorldBossSceneScript.Kind.ENTRANCE));
  assertThrows(IllegalArgumentException.class,()->WorldBossCinematicIdentity.resolve(event.eventId(),"cobbleraids:mewtwo",false,campaign,new WorldBossSceneLedger(),WorldBossSceneScript.Kind.ENTRANCE));
  var fixture=WorldBossCinematicIdentity.resolve(java.util.UUID.randomUUID(),event.definition(),true,campaign,new WorldBossSceneLedger(),WorldBossSceneScript.Kind.ENTRANCE);
  assertEquals("Giratina I",fixture.displayName());
 }
 @Test void rehearsalsUseAuthoredThirdAwakeningWithoutMutatingCampaigns() {
  var third=WorldBossCinematicIdentity.rehearsal("Vaelrath",3,WorldBossSceneScript.Kind.ENTRANCE);
  assertEquals("Vaelrath III",third.displayName());assertTrue(third.line(0).startsWith("Twice"));assertTrue(third.line(10000).contains("sanctuary"));
  var returnVow=WorldBossCinematicIdentity.rehearsal("Vaelrath",2,WorldBossSceneScript.Kind.VICTORY);
  assertEquals("distortion_victory_respect_v1",returnVow.script().id());assertTrue(returnVow.line(8000).contains("return stronger"));
 }
 @Test void rehearsalNamesAndOrdinalBoundsUseExistingCampaignRules() {
  assertThrows(IllegalArgumentException.class,()->WorldBossCinematicIdentity.rehearsal("bad\nname",1,WorldBossSceneScript.Kind.ENTRANCE));
  assertThrows(IllegalArgumentException.class,()->WorldBossCinematicIdentity.rehearsal("Boss",0,WorldBossSceneScript.Kind.ENTRANCE));
  assertEquals("Boss "+Long.MAX_VALUE,WorldBossCinematicIdentity.rehearsal("Boss",Long.MAX_VALUE,WorldBossSceneScript.Kind.VICTORY).displayName());
 }
 @Test void victoryUsesTheCompletedOccurrenceNotTheNextSeasonAwakening() {
  var campaign=WorldBossCampaignTest.open();var event=campaign.require(WorldBossCampaignTest.KEY);
  campaign=campaign.transition(event.key(),event.eventId(),WorldBossCampaign.Status.VICTORY,"",WorldBossCampaignTest.COMBAT+1);
  assertEquals(2,campaign.active().awakening());
  var identity=WorldBossCinematicIdentity.resolve(event.eventId(),event.definition(),false,campaign,new WorldBossSceneLedger(),WorldBossSceneScript.Kind.VICTORY);
  assertEquals("Vaelrath I",identity.displayName());assertEquals(1,identity.awakening());
  assertEquals("distortion_victory_first_v2",identity.script().id());
 }
}
