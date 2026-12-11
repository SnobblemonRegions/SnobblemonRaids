package com.cobbleraids.worldboss;
import java.util.UUID;
/** Immutable presentation identity. Never reads the season's next awakening after settlement. */
record WorldBossCinematicIdentity(String displayName,long awakening,WorldBossSceneScript script,String voiceHash) {
 WorldBossCinematicIdentity(String displayName,long awakening,WorldBossSceneScript script) {this(displayName,awakening,script,"");}
 WorldBossCinematicIdentity {if(voiceHash==null || !voiceHash.isEmpty() && !voiceHash.matches("[0-9a-f]{64}"))throw new IllegalArgumentException("Invalid frozen voice identity");}
 // The legacy recorded-scene path verifies pinned audio bytes. Optional visual audio must not borrow an unpinned replacement.
 boolean visualVoiceAllowed() {return voiceHash.isEmpty();}
 static WorldBossCinematicIdentity resolve(UUID eventId,String definition,boolean test,WorldBossCampaign campaign,WorldBossSceneLedger ledger,WorldBossSceneScript.Kind kind) {
  var event=campaign.occurrences().values().stream().filter(row->row.eventId().equals(eventId)).findFirst().orElse(null);
  var receipt=ledger.receipts().get(new WorldBossSceneLedger.Key(eventId,kind));
  if(event==null) {
   if(receipt!=null || !test)throw new IllegalArgumentException("Missing cinematic occurrence identity");
   return new WorldBossCinematicIdentity((definition.equals("cobbleraids:giratina")?"Giratina":"World Boss")+" I",1,WorldBossSceneScript.select(definition,1,kind));
  }
  if(!event.definition().equals(definition))throw new IllegalArgumentException("Cinematic definition mismatch");
  if(receipt!=null && (!receipt.character().equals(event.characterId()) || !receipt.name().equals(event.name()) || receipt.awakening()!=event.awakening()))throw new IllegalArgumentException("Cinematic receipt identity mismatch");
  return new WorldBossCinematicIdentity(event.displayName(),event.awakening(),receipt==null?WorldBossSceneScript.select(definition,event.awakening(),kind):receipt.script(),receipt==null?"":receipt.voiceHash());
 }
 static WorldBossCinematicIdentity rehearsal(String name,long awakening,WorldBossSceneScript.Kind kind) {
  // Reuse the campaign's exact text validation without creating or activating a campaign.
  new WorldBossCampaign.Season("rehearsal",new UUID(0,0),name,"cobbleraids:giratina",0);
  if(awakening<1)throw new IllegalArgumentException("Invalid rehearsal awakening");
  return new WorldBossCinematicIdentity(name+" "+WorldBossCampaign.numeral(awakening),awakening,WorldBossSceneScript.select("cobbleraids:giratina",awakening,kind));
 }
 String line(int elapsed) {String line="";for(var beat:script.beats())if(beat.atMillis()<=elapsed)line=beat.text();return line;}
}
