package com.cobbleraids.veilclient;

import com.cobbleraids.visual.protocol.HiddenDuelPayload;
import com.cobbleraids.visual.protocol.VisualProtocol;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

public final class HiddenDuelClient {
    private static final HiddenDuelLease LEASE = new HiddenDuelLease();
    private static Object world;
    private HiddenDuelClient() {}
    static void register() {
        VisualProtocol.once("hidden-duels", () -> PayloadTypeRegistry.playS2C().register(HiddenDuelPayload.TYPE, HiddenDuelPayload.CODEC));
        ClientPlayNetworking.registerGlobalReceiver(HiddenDuelPayload.TYPE, (p, c) -> c.client().execute(() -> {
            if (world != c.client().level) LEASE.clear();
            world = c.client().level;
            LEASE.accept(p.sequence(), p.dimension(), p.copies(), DistortionVeilClient.millis());
        }));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> { LEASE.clear(); world = null; });
    }
    public static boolean hidden(Entity entity) {
        var level = Minecraft.getInstance().level;
        if (level == null || level != world) { LEASE.clear(); world = null; return false; }
        return LEASE.hidden(entity.getUUID(), level.dimension().location().toString(), DistortionVeilClient.millis());
    }
}
