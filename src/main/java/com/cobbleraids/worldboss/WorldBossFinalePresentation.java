package com.cobbleraids.worldboss;
import com.cobbleraids.RaidLog;
import com.cobbleraids.visual.protocol.FinalePayload;
import com.cobbleraids.visual.protocol.VisualProtocol;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Isolated post-event presentation. Rewards, cleanup, entity ownership and world state never wait for it. */
final class WorldBossFinalePresentation {
 private record Scene(UUID cue,UUID event,long began,int kind,boolean rehearsal,String dimension,
  double x,double y,double z,double radius,WorldBossCinematicIdentity identity) {}
 private record Playback(ServerPlayer viewer,Scene scene) {}
 private static final Map<UUID,Playback> playing=new HashMap<>();
 private static final Map<UUID,Long> sent=new HashMap<>();
 private static UUID closed;
 private static Scene shared;
 private static WorldBossFinaleAudience audience;
 private static long sequence;
 private static final Map<UUID,String> sentLines=new HashMap<>();
 private WorldBossFinalePresentation() {}
 static void register() {WorldBossCinematicVoiceBridge.register();VisualProtocol.once("finale-v1",()->PayloadTypeRegistry.playS2C().register(FinalePayload.TYPE,FinalePayload.CODEC));}
 private static boolean supported(WorldBossState state) {return state!=null && DistortionVeilPrototype.enabled(state) && state.arena() && !state.isQuarantined() && "cobbleraids:giratina".equals(state.definitionId());}
 static void closed(MinecraftServer server,WorldBossState state) {
  if(!supported(state) || state.pool()==null || state.clock()==null || state.bossId().equals(closed))return;
  var outcome=WorldBossFinalePolicy.select(state.testMode(),state.active(),state.rewardsPaid(),state.pool().isDefeated(),state.closeReason(),state.clock().phase());
  if(outcome==WorldBossFinalePolicy.Outcome.NONE)return;
  closed=state.bossId();startShared(server,state,outcome==WorldBossFinalePolicy.Outcome.VICTORY?0:1,false);
 }
 static String preview(ServerPlayer player,int kind) {
  return preview(player,kind,false);
 }
 static String preview(ServerPlayer player,int kind,boolean community) {return preview(player,kind,community,null);}
 static String story(ServerPlayer player,int kind,String name,long awakening) {
  if(kind<0 || kind>1)return "Choose victory or escape.";
  try {return preview(player,kind,false,WorldBossCinematicIdentity.rehearsal(name,awakening,kind==0?WorldBossSceneScript.Kind.VICTORY:WorldBossSceneScript.Kind.ESCAPE));}
  catch(IllegalArgumentException invalid) {return invalid.getMessage();}
 }
 private static String preview(ServerPlayer player,int kind,boolean community,WorldBossCinematicIdentity identity) {
  var state=WorldBossService.collectionState();
  if(!supported(state) || state.active())return "Finale rehearsal requires a closed isolated Giratina TEST arena.";
  if(kind<0 || kind>1)return "Choose victory or escape.";
  var scene=create(state,kind,true,identity);
  if(!eligible(player,scene))return "Stand in the TEST arena with the updated optional visual companion.";
  if(community)startShared(player.server,state,kind,true);
  else {stop(player);attach(player,scene,0,state);}
  return null;
 }
 private static boolean eligible(ServerPlayer player,Scene scene) {
  double dx=player.getX()-scene.x(),dy=player.getY()-scene.y(),dz=player.getZ()-scene.z();
  return player.isAlive() && !player.hasDisconnected() && player.level().dimension().location().toString().equals(scene.dimension()) && dx*dx+dy*dy+dz*dz<=scene.radius()*scene.radius()
   && WorldBossService.audienceViews(player) && ServerPlayNetworking.canSend(player,FinalePayload.TYPE);
 }
 private static Scene create(WorldBossState state,int kind,boolean rehearsal) {return create(state,kind,rehearsal,null);}
 private static Scene create(WorldBossState state,int kind,boolean rehearsal,WorldBossCinematicIdentity identity) {
  if(identity==null)identity=WorldBossCinematicIdentity.resolve(state.bossId(),state.definitionId(),state.testMode(),state.campaign(),state.scenesView(),kind==0?WorldBossSceneScript.Kind.VICTORY:WorldBossSceneScript.Kind.ESCAPE);
  return new Scene(UUID.randomUUID(),state.bossId(),System.nanoTime()/1000000,kind,rehearsal,state.dimension(),state.x(),state.y(),state.z(),
   WorldBossRules.zoneRadius(state,WorldBossConfigManager.get())+16,identity);
 }
 private static void startShared(MinecraftServer server,WorldBossState state,int kind,boolean rehearsal) {
  clear();shared=create(state,kind,rehearsal);audience=new WorldBossFinaleAudience(shared.began(),duration(kind));tick(server);
 }
 private static void attach(ServerPlayer player,Scene scene,int age,WorldBossState state) {
  var old=playing.get(player.getUUID());if(old!=null)detach(old);
  var p=new Playback(player,scene);playing.put(player.getUUID(),p);send(p,age,true,state);
  if(playing.get(player.getUUID())==p)sent.put(player.getUUID(),System.nanoTime()/1000000);
 }
 static void tick(MinecraftServer server) {
  var state=WorldBossService.collectionState();long now=System.nanoTime()/1000000;
  for(var p:java.util.List.copyOf(playing.values())) {
   var scene=p.scene();long age=now-scene.began();var player=p.viewer();
   if(server.getPlayerList().getPlayer(player.getUUID())!=player || player.hasDisconnected()) {detach(p);continue;}
   if(!supported(state) || state.active() || !state.bossId().equals(scene.event()) || !eligible(player,scene) || age<0 || age>=duration(scene.kind())) {stop(player);continue;}
   if(now-sent.getOrDefault(player.getUUID(),0L)>=500 || !scene.identity().line((int)age).equals(sentLines.get(player.getUUID()))) {send(p,(int)age,true,state);if(playing.get(player.getUUID())==p)sent.put(player.getUUID(),now);}
  }
  if(shared==null)return;
  if(!supported(state) || state.active() || !state.bossId().equals(shared.event()) || audience.elapsed(now)<0) {clearShared();return;}
  for(var player:server.getPlayerList().getPlayers()) {
   if(!eligible(player,shared))continue;
   var offer=audience.offer(player.getUUID(),player,now);if(offer==null)continue;
   var p=playing.get(player.getUUID());
   if(offer.changed() || p==null || p.viewer()!=player || p.scene()!=shared)attach(player,shared,offer.elapsed(),state);
  }
 }
 private static int duration(int kind) {return kind==0?11000:8000;}
 static void stop(ServerPlayer player) {
  if(audience!=null)audience.dismiss(player.getUUID());
  var p=playing.get(player.getUUID());if(p!=null)detach(p);
 }
 private static void detach(Playback p) {
  if(!playing.remove(p.viewer().getUUID(),p))return;
  sent.remove(p.viewer().getUUID());sentLines.remove(p.viewer().getUUID());send(p,duration(p.scene().kind()),false,WorldBossService.collectionState());
 }
 private static void clearShared() {
  var old=shared;shared=null;audience=null;
  for(var p:java.util.List.copyOf(playing.values()))if(p.scene()==old)detach(p);
 }
 static void clear() {shared=null;audience=null;for(var p:java.util.List.copyOf(playing.values()))detach(p);}
 static void reset() {clear();closed=null;}
 private static void send(Playback p,int age,boolean active,WorldBossState state) {
  try {
   var player=p.viewer();var scene=p.scene();if(player.hasDisconnected() || !ServerPlayNetworking.canSend(player,FinalePayload.TYPE))return;
   var options=state==null?new WorldBossBenefits.SceneOptions(0,false,WorldBossBenefits.Effects.OFF):state.benefitsView().sceneOptions(player.getUUID());
   int detail=switch(options.effects()) {case FULL->2;case MINIMAL->1;case OFF->0;};
   String line=scene.identity().line(age);
   String title=(scene.rehearsal()?"REHEARSAL  /  ":"TEST EVENT  /  ")+scene.identity().displayName()+"  /  "+(scene.kind()==0?"CONTAINMENT RESTORED":"WITHDRAWS");
   ServerPlayNetworking.send(player,new FinalePayload(++sequence,scene.cue(),scene.event(),scene.dimension(),scene.x(),scene.y(),scene.z(),scene.kind(),age,active,scene.rehearsal(),detail,options.subtitles(),title,line));
   if(active)sentLines.put(player.getUUID(),line);
   WorldBossCinematicVoiceBridge.send(player,scene.cue(),scene.event(),scene.dimension(),scene.identity(),age,active,state);
  }catch(RuntimeException failure) {
   // Retire this viewer rather than retrying a failing optional presentation every server tick.
   if(p.scene()==shared && audience!=null)audience.dismiss(p.viewer().getUUID());
   if(playing.remove(p.viewer().getUUID(),p)) {sent.remove(p.viewer().getUUID());sentLines.remove(p.viewer().getUUID());}
   RaidLog.warn("World Boss finale presentation unavailable: {}",failure.toString());
  }
 }
}
