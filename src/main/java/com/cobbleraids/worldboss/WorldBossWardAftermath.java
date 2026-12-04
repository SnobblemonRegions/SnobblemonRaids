package com.cobbleraids.worldboss;
import com.cobbleraids.RaidLog;
import com.cobbleraids.visual.protocol.WardAftermathPayload;
import com.cobbleraids.visual.protocol.VisualProtocol;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Stable cosmetic state from completed ward receipts; restart restores it without replaying beats. */
final class WorldBossWardAftermath {
 private record Viewer(ServerPlayer player,WardAftermathPayload frame,long sent) {}
 private static final Map<UUID,Viewer> viewers=new HashMap<>();
 private static long sequence;
 private WorldBossWardAftermath() {}
 static void register() {VisualProtocol.once("ward-aftermath-v1",()->PayloadTypeRegistry.playS2C().register(WardAftermathPayload.TYPE,WardAftermathPayload.CODEC));}
 static void tick(MinecraftServer server,WorldBossState state,long now) {
  if(state==null || !DistortionVeilPrototype.enabled(state) || !state.active() || state.wards()==null) {clear();return;}
  var completed=state.wards().snapshot().completed();
  int first=completed.isEmpty()?0:result(completed.getFirst()),second=completed.size()<2?0:result(completed.get(1));
  boolean held=state.clock().phase()==WorldBossClock.Phase.HELD || state.clock().phase()==WorldBossClock.Phase.REGROUP;
  for(var player:server.getPlayerList().getPlayers()) {
   var id=player.getUUID();var old=viewers.get(id);
   if(!player.isAlive() || !player.level().dimension().location().toString().equals(state.dimension()) || !WorldBossService.audienceViews(player)
    || !ServerPlayNetworking.canSend(player,WardAftermathPayload.TYPE)) {stop(player);continue;}
   if(old!=null && old.player()==player && old.frame().event().equals(state.bossId()) && old.frame().first()==first && old.frame().second()==second && old.frame().held()==held && now-old.sent()<1000)continue;
   var packet=new WardAftermathPayload(++sequence,true,state.bossId(),state.dimension(),first,second,held);
   if(send(player,packet))viewers.put(id,new Viewer(player,packet,now));
  }
  viewers.keySet().removeIf(id->server.getPlayerList().getPlayer(id)==null);
 }
 private static int result(WorldBossWards.Window window) {return switch(window.status()) {case SUCCESS->1;case FAILED->2;default->0;};}
 private static void stop(ServerPlayer player) {
  var old=viewers.remove(player.getUUID());if(old==null || old.player()!=player)return;
  var p=old.frame();send(player,new WardAftermathPayload(++sequence,false,p.event(),p.dimension(),0,0,false));
 }
 static void clear() {for(var v:java.util.List.copyOf(viewers.values()))stop(v.player());viewers.clear();}
 private static boolean send(ServerPlayer player,WardAftermathPayload p) {
  try {
   if(player.hasDisconnected() || !ServerPlayNetworking.canSend(player,WardAftermathPayload.TYPE))return false;
   ServerPlayNetworking.send(player,p);return true;
  }catch(RuntimeException failure) {RaidLog.warn("World Boss ward aftermath unavailable: {}",failure.toString());return false;}
 }
}
