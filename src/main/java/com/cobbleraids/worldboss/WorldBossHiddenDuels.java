package com.cobbleraids.worldboss;

import com.cobbleraids.RaidLog;
import com.cobbleraids.visual.protocol.HiddenDuelPayload;
import com.cobbleraids.visual.protocol.VisualProtocol;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Presentation only; refreshes also reach observers and clients joining mid-duel. */
final class WorldBossHiddenDuels {
    private record Sent(ServerPlayer player, String dimension, Set<UUID> copies, long at) {}
    private static final Map<UUID, Sent> VIEWERS = new HashMap<>();
    private static long sequence;
    private WorldBossHiddenDuels() {}
    static void register() {
        VisualProtocol.once("hidden-duels", () -> PayloadTypeRegistry.playS2C().register(HiddenDuelPayload.TYPE, HiddenDuelPayload.CODEC));
    }
    static void publish(MinecraftServer server) {
        var copies = WorldBossService.hiddenDuelCopies();
        long now = server.overworld().getGameTime();
        for (var player : server.getPlayerList().getPlayers()) {
            String dimension = player.level().dimension().location().toString();
            var ids = copies.getOrDefault(dimension, Set.of());
            var old = VIEWERS.get(player.getUUID());
            if (ids.isEmpty() && old == null) continue;
            if (old != null && old.player() == player && old.dimension().equals(dimension) && old.copies().equals(ids)
                    && now >= old.at() && now - old.at() < 20) continue;
            try {
                if (ServerPlayNetworking.canSend(player, HiddenDuelPayload.TYPE)) {
                    ServerPlayNetworking.send(player, new HiddenDuelPayload(++sequence, dimension, ids));
                    if (ids.isEmpty()) VIEWERS.remove(player.getUUID());
                    else VIEWERS.put(player.getUUID(), new Sent(player, dimension, ids, now));
                }
            } catch (RuntimeException failure) {
                VIEWERS.remove(player.getUUID());
                RaidLog.warn("World Boss hidden-copy presentation unavailable: {}", failure.toString());
            }
        }
        VIEWERS.entrySet().removeIf(e -> e.getValue().player().hasDisconnected());
    }
    static void clear() {
        for (var old : VIEWERS.values()) {
            try {
                if (!old.player().hasDisconnected() && ServerPlayNetworking.canSend(old.player(), HiddenDuelPayload.TYPE))
                    ServerPlayNetworking.send(old.player(), new HiddenDuelPayload(++sequence, old.dimension(), Set.of()));
            } catch (RuntimeException failure) {
                RaidLog.warn("World Boss hidden-copy cleanup unavailable: {}", failure.toString());
            }
        }
        VIEWERS.clear();
    }
}
