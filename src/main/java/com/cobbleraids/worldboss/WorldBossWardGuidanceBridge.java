package com.cobbleraids.worldboss;

import com.cobbleraids.RaidLog;
import com.cobbleraids.visual.protocol.WardGuidancePayload;
import com.cobbleraids.visual.protocol.VisualProtocol;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Short-lived, viewer-specific objective snapshots. No input or economic authority crosses this channel. */
final class WorldBossWardGuidanceBridge {
 private record Viewer(ServerPlayer player,WardGuidancePayload frame) {}
 private static final Map<UUID,Viewer> viewers=new HashMap<>();
 private static long sequence,last;
 private WorldBossWardGuidanceBridge() {}
 static void register() {VisualProtocol.once("ward-guidance-v1",()->PayloadTypeRegistry.playS2C().register(WardGuidancePayload.TYPE,WardGuidancePayload.CODEC));}
 static void tick(MinecraftServer server) {
  var s=WorldBossService.collectionState();
  if(s==null || !s.active() || s.clock()==null || !s.clock().combatOpen() || s.wards()==null || s.wards().active()==null || s.closeReason()!=null || WorldBossService.controlCommitPending()) {clear();return;}
  long now=System.nanoTime()/1000000;if(now>=last && now-last<250)return;last=now;
  for(var player:server.getPlayerList().getPlayers()) {
   if(!ServerPlayNetworking.canSend(player,WardGuidancePayload.TYPE))continue;
   var frame=WorldBossWardService.guidance(player,++sequence);
   if(frame==null) {stop(player.getUUID());continue;}
   if(send(player,frame))viewers.put(player.getUUID(),new Viewer(player,frame));
  }
  viewers.entrySet().removeIf(e->server.getPlayerList().getPlayer(e.getKey())!=e.getValue().player());
 }
 private static boolean send(ServerPlayer player,WardGuidancePayload p) {
  try {if(player.hasDisconnected() || !ServerPlayNetworking.canSend(player,WardGuidancePayload.TYPE))return false;ServerPlayNetworking.send(player,p);return true;}
  catch(RuntimeException failure) {RaidLog.warn("World Boss objective guidance unavailable: {}",failure.toString());return false;}
 }
 private static void stop(UUID player) {
  var old=viewers.remove(player);if(old==null)return;var p=old.frame();
  send(old.player(),new WardGuidancePayload(++sequence,false,p.event(),p.dimension(),p.serial(),0,p.charge(),p.helpers(),p.quorum(),p.role(),0,0,p.detail(),p.targetX(),p.targetY(),p.targetZ()));
 }
 static void clear() {for(var id:java.util.List.copyOf(viewers.keySet()))stop(id);last=0;}
}
