package com.cobbleraids.worldboss;

import com.cobbleraids.RaidLog;
import com.cobbleraids.visual.protocol.VisualProtocol;
import com.cobbleraids.visual.protocol.WorldBossBattlePayload;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Optional exact-battle presentation lease. Never starts, changes or authorizes combat. */
public final class WorldBossBattleBridge {
    private record Sent(ServerPlayer player,UUID event,UUID battle,String dimension) {}
    private static final Map<UUID,Sent> VIEWERS=new HashMap<>();
    private static long sequence;
    private static boolean failed;
    private WorldBossBattleBridge() {}
    public static void register() {
        WorldBossHiddenDuels.register();
        VisualProtocol.once("worldboss-battle",()->PayloadTypeRegistry.playS2C().register(WorldBossBattlePayload.TYPE,WorldBossBattlePayload.CODEC));
    }
    static void tick(MinecraftServer server) {
        WorldBossHiddenDuels.publish(server);
        for(var player:server.getPlayerList().getPlayers()) publish(player);
        VIEWERS.entrySet().removeIf(e->e.getValue().player().hasDisconnected());
    }
    static void publish(ServerPlayer player) {
        if(failed) return;
        try {
            var old=VIEWERS.get(player.getUUID());
            if(old!=null && old.player()!=player) {VIEWERS.remove(player.getUUID());old=null;}
            if(!ServerPlayNetworking.canSend(player,WorldBossBattlePayload.TYPE)) {VIEWERS.remove(player.getUUID());return;}
            var binding=WorldBossService.battlePresentation(player);
            if(binding==null) {if(old!=null) revoke(player.getUUID());return;}
            ServerPlayNetworking.send(player,new WorldBossBattlePayload(++sequence,true,binding.event(),binding.battle(),binding.dimension(),6000));
            VIEWERS.put(player.getUUID(),new Sent(player,binding.event(),binding.battle(),binding.dimension()));
        } catch(RuntimeException failure) {fail(failure);}
    }
    static void revoke(UUID playerId) {
        var old=VIEWERS.remove(playerId);
        if(old==null || failed || old.player().hasDisconnected()) return;
        try {
            if(ServerPlayNetworking.canSend(old.player(),WorldBossBattlePayload.TYPE))
                ServerPlayNetworking.send(old.player(),new WorldBossBattlePayload(++sequence,false,old.event(),old.battle(),old.dimension(),0));
        } catch(RuntimeException failure) {fail(failure);}
    }
    static void clear() {
        WorldBossHiddenDuels.clear();
        for(var id:new ArrayList<>(VIEWERS.keySet())) revoke(id);
        VIEWERS.clear();failed=false;
    }
    private static void fail(RuntimeException failure) {
        failed=true;VIEWERS.clear();
        RaidLog.warn("World Boss battle UI metadata unavailable; native UI remains active: {}",failure.toString());
    }
}
