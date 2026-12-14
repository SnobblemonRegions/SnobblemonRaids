package com.cobbleraids.worldboss;
import com.cobbleraids.visual.protocol.CinematicVoicePayload;
import com.cobbleraids.visual.protocol.VisualProtocol;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

/** TEST-only optional speech intent. Visual ownership remains the authority for cancellation. */
final class WorldBossCinematicVoiceBridge {
 private record Lease(ServerPlayer viewer,UUID cue,String dimension,long until) {}
 private static final Map<UUID,Lease> playing=new HashMap<>();
 private static long sequence;
 private WorldBossCinematicVoiceBridge() {}
 static void register() {VisualProtocol.once("cinematic-voice-v1",()->PayloadTypeRegistry.playS2C().register(CinematicVoicePayload.TYPE,CinematicVoicePayload.CODEC));}
 static void send(ServerPlayer player,UUID cue,UUID event,String dimension,WorldBossCinematicIdentity identity,int elapsed,boolean active,WorldBossState state) {
  if(player.hasDisconnected() || !ServerPlayNetworking.canSend(player,CinematicVoicePayload.TYPE))return;
  if(active && (state==null || !state.testMode()))return;
  var script=identity.script();
  int volume=state==null?0:state.benefitsView().sceneOptions(player.getUUID()).voiceVolume();
  boolean audibleIntent=active && identity.visualVoiceAllowed() && elapsed<script.durationMillis() && volume>0;
  long now=System.nanoTime()/1000000;
  playing.values().removeIf(lease->lease.until()<now);
  var previous=playing.get(player.getUUID());
  if(audibleIntent) {
   playing.put(player.getUUID(),new Lease(player,cue,dimension,now+2200));
   if(previous==null || previous.viewer()!=player || !previous.cue().equals(cue))WorldBossMusic.silenceOwned(player);
  }else if(previous!=null && previous.cue().equals(cue))playing.remove(player.getUUID());
  ServerPlayNetworking.send(player,new CinematicVoicePayload(++sequence,cue,event,dimension,script.kind().ordinal(),script.id(),script.fingerprint(),script.durationMillis(),Math.clamp(elapsed,0,script.durationMillis()),audibleIntent,volume));
 }
 static boolean active(ServerPlayer player) {
  var lease=playing.get(player.getUUID());if(lease==null)return false;
  boolean valid=lease.viewer()==player && player.isAlive() && !player.hasDisconnected() && lease.until()>=System.nanoTime()/1000000
   && player.level().dimension().location().toString().equals(lease.dimension());
  if(!valid)playing.remove(player.getUUID());return valid;
 }
 static void tick() {
  if(playing.isEmpty())return;
  long now=System.nanoTime()/1000000;
  playing.values().removeIf(lease->lease.until()<now || lease.viewer().hasDisconnected() || !lease.viewer().isAlive()
   || !lease.viewer().level().dimension().location().toString().equals(lease.dimension()));
 }
 static void clear() {playing.clear();}
}
