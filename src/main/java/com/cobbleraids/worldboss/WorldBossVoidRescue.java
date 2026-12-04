package com.cobbleraids.worldboss;

import com.cobbleraids.worldboss.arena.ArenaMarkers;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;

/** Dedicated-realm fall recovery; never replaces the durable original return ticket. */
public final class WorldBossVoidRescue {
    private record Held(ServerPlayer player,Vec3 position) {}
    private static final Map<UUID,Held> HELD=new HashMap<>();
    private static final TicketType<UUID> FOYER=TicketType.create("cobbleraids_void_foyer",java.util.Comparator.comparing(UUID::toString),300);
    private static ServerLevel level;
    private static BlockPos origin;
    private static ChunkPos chunk;
    private static UUID token;
    private static int ticks;
    private WorldBossVoidRescue() {}
    public static void tick(MinecraftServer server) {
        if(++ticks%20==1) refresh(server);
        HELD.entrySet().removeIf(e->{
            var h=e.getValue();var p=h.player();
            boolean release=server.getPlayerList().getPlayer(e.getKey())!=p || level==null || origin==null
                    || !WorldBossVoidRules.fallen(p.serverLevel().dimension().location().toString(),p.getY(),origin.getY(),p.isAlive(),p.isSpectator());
            return release;
        });
        if(level==null || origin==null) return;
        for(var player:server.getPlayerList().getPlayers()) {
            if(!WorldBossVoidRules.fallen(player.serverLevel().dimension().location().toString(),player.getY(),origin.getY(),player.isAlive(),player.isSpectator())) continue;
            if(!HELD.containsKey(player.getUUID())) {
                HELD.put(player.getUUID(),new Held(player,player.position()));
                WorldBossService.suspendForVoidRecovery(player);
                player.stopRiding();
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("[World Boss] Returning you to the sanctuary's safe arrival area. Battles are paused; your contribution and original return are kept."));
            }
            player.setDeltaMovement(Vec3.ZERO);player.fallDistance=0;
            var landing=landing(player);
            if(landing==null) {
                // A native position correction holds the player without persisting NoGravity on crash/logout.
                var at=HELD.get(player.getUUID()).position();
                player.connection.teleport(at.x,at.y,at.z,player.getYRot(),player.getXRot());
                continue;
            }
            if(player.teleportTo(level,landing.x(),landing.y(),landing.z(),Set.of(),180,0)
                    && landing.matches(player.serverLevel().dimension().location().toString(),player.getX(),player.getY(),player.getZ())
                    && WorldBossTravelService.safeLoaded(level,landing,player.getBbWidth(),player.getBbHeight())) {
                player.setDeltaMovement(Vec3.ZERO);player.fallDistance=0;
                HELD.remove(player.getUUID());
            }
        }
    }
    private static WorldBossTravel.Position landing(ServerPlayer player) {
        for(int z:new int[]{92,96,100,104,108,112,116}) for(int x:new int[]{0,-2,2,-4,4}) {
            var point=new WorldBossTravel.Position(WorldBossVoidRules.DIMENSION,origin.getX()+x+.5,origin.getY(),origin.getZ()+z+.5,180,0);
            if(WorldBossTravelService.safeLoaded(level,point,player.getBbWidth(),player.getBbHeight())) return point;
        }
        return null;
    }
    private static void refresh(MinecraftServer server) {
        var realm=server.getLevel(ResourceKey.create(Registries.DIMENSION,ResourceLocation.parse(WorldBossVoidRules.DIMENSION)));
        if(realm==null) {releaseTicket();return;}
        var spots=ArenaMarkers.get(server).list(ArenaMarkers.Kind.SPAWN).stream().filter(s->s.dimension().equals(WorldBossVoidRules.DIMENSION)).toList();
        if(spots.size()!=1) {releaseTicket();return;}
        var next=spots.getFirst().pos();
        if(level!=realm || !next.equals(origin)) {
            releaseTicket();level=realm;origin=next;chunk=new ChunkPos(origin.offset(0,0,92));token=UUID.randomUUID();
            level.getChunkSource().addRegionTicket(FOYER,chunk,2,token);
            level.getChunkSource().getChunkFuture(chunk.x,chunk.z,ChunkStatus.FULL,true);
        } else level.getChunkSource().addRegionTicket(FOYER,chunk,2,token);
    }
    private static void releaseTicket() {
        if(level!=null && chunk!=null && token!=null) level.getChunkSource().removeRegionTicket(FOYER,chunk,2,token);
        level=null;origin=null;chunk=null;token=null;
    }
    public static void clear() {HELD.clear();releaseTicket();ticks=0;}
}
