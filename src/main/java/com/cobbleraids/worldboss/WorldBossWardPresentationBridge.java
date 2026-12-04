package com.cobbleraids.worldboss;

import com.cobbleraids.RaidLog;
import com.cobbleraids.visual.protocol.WardPresentationPayload;
import com.cobbleraids.visual.protocol.VisualProtocol;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** TEST-only phase adapter. Observes receipts; never changes the ward, clock, player or reward state. */
final class WorldBossWardPresentationBridge {
 private record Cue(UUID id,UUID event,int serial,int kind,long began,boolean rehearsal) {}
 private record Viewer(ServerPlayer player,Cue cue,long sent) {}
 private static WorldBossWardPresentation track=new WorldBossWardPresentation();
 private static Cue shared;
 private static final Map<UUID,Cue> previews=new HashMap<>();
 private static final Map<UUID,Viewer> viewers=new HashMap<>();
 private static long sequence;
 private WorldBossWardPresentationBridge() {}
 static void register() {WorldBossWardAftermath.register();VisualProtocol.once("ward-presentation-v1",()->PayloadTypeRegistry.playS2C().register(WardPresentationPayload.TYPE,WardPresentationPayload.CODEC));}
 private static boolean eligible(WorldBossState s) {
  return s!=null && DistortionVeilPrototype.enabled(s) && s.active() && s.arena() && !s.isQuarantined() && s.closeReason()==null
   && s.clock()!=null && s.wards()!=null && s.wards().pylon()!=null && s.dimension().equals(s.wards().pylon().dimension()) && "cobbleraids:giratina".equals(s.definitionId());
 }
 static String preview(ServerPlayer player,int serial,int kind) {
  var s=WorldBossService.collectionState();
  if(!eligible(s) || s.clock().phase()!=WorldBossClock.Phase.PREPARING)return "Ward rehearsal requires isolated Giratina TEST preparation with a pylon.";
  if(!player.isAlive() || !player.level().dimension().location().toString().equals(s.dimension()) || !WorldBossService.audienceViews(player))return "Stand inside the TEST arena to rehearse its ward presentation.";
  if(!ServerPlayNetworking.canSend(player,WardPresentationPayload.TYPE))return "The ward rehearsal requires the updated optional visual companion.";
  if(WorldBossEntrancePreview.playing(player))return "Finish or skip the entrance rehearsal first.";
  if(serial<1 || serial>2 || kind<0 || kind>2)return "Choose ward 1 or 2 and open, success or failed.";
  previews.put(player.getUUID(),new Cue(UUID.randomUUID(),s.bossId(),serial,kind,System.nanoTime()/1000000,true));return null;
 }
 static void tick(MinecraftServer server,WorldBossState s) {
  long now=System.nanoTime()/1000000;
  if(!eligible(s)) {clear();return;}
  WorldBossWardAftermath.tick(server,s,now);
  boolean combat=s.clock().phase()==WorldBossClock.Phase.ACTIVE;
  var beat=track.observe(s.bossId(),s.wards().snapshot(),combat,now);
  if(beat==null)shared=null;
  else if(shared==null || !shared.event().equals(s.bossId()) || shared.serial()!=beat.serial() || shared.kind()!=beat.kind().ordinal())
   shared=new Cue(UUID.randomUUID(),s.bossId(),beat.serial(),beat.kind().ordinal(),now-beat.elapsed(),false);
  if(s.clock().phase()!=WorldBossClock.Phase.PREPARING)previews.clear();
  previews.entrySet().removeIf(e->!e.getValue().event().equals(s.bossId()) || now-e.getValue().began()>=3000 || now<e.getValue().began());
  for(var player:server.getPlayerList().getPlayers()) {
   var id=player.getUUID();var old=viewers.get(id);Cue cue=previews.getOrDefault(id,shared);
   if(!player.isAlive() || !player.level().dimension().location().toString().equals(s.dimension()) || !WorldBossService.audienceViews(player)
    || !ServerPlayNetworking.canSend(player,WardPresentationPayload.TYPE))cue=null;
   if(cue==null) {if(old!=null)stop(player);continue;}
   if(old!=null && old.player()==player && old.cue().id().equals(cue.id()) && now-old.sent()<500)continue;
   if(send(player,cue,(int)Math.clamp(now-cue.began(),0,3000),true,s))viewers.put(id,new Viewer(player,cue,now));
  }
  viewers.keySet().removeIf(id->server.getPlayerList().getPlayer(id)==null);
 }
 static void stop(ServerPlayer player) {
  previews.remove(player.getUUID());var old=viewers.remove(player.getUUID());
  if(old!=null && old.player()==player)send(player,old.cue(),3000,false,WorldBossService.collectionState());
 }
 static void clear() {
  WorldBossWardAftermath.clear();
  for(var old:java.util.List.copyOf(viewers.values()))stop(old.player());
  previews.clear();shared=null;track=new WorldBossWardPresentation();
 }
 private static boolean send(ServerPlayer player,Cue cue,int age,boolean active,WorldBossState s) {
  try {
   if(player.hasDisconnected() || !ServerPlayNetworking.canSend(player,WardPresentationPayload.TYPE))return false;
   var p=s==null || s.wards()==null?null:s.wards().pylon();
   ServerPlayNetworking.send(player,new WardPresentationPayload(++sequence,cue.id(),cue.event(),s==null?player.level().dimension().location().toString():s.dimension(),
    cue.serial(),cue.kind(),age,active,cue.rehearsal(),s!=null && s.benefitsView().sceneOptions(player.getUUID()).subtitles(),
    p==null?0:(float)(p.x()+.5-s.x()),p==null?0:(float)(p.y()-s.y()),p==null?0:(float)(p.z()+.5-s.z())));return true;
  } catch(RuntimeException failure) {RaidLog.warn("World Boss ward presentation unavailable: {}",failure.toString());return false;}
 }
}
