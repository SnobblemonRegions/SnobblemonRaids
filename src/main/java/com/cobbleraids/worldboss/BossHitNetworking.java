package com.cobbleraids.worldboss;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

/** Sends hits only to clients that draw them: a player without the Snobblemon client update is sent nothing. */
public final class BossHitNetworking {
    private BossHitNetworking() {}

    public static void register() {
        PayloadTypeRegistry.playS2C().register(BossHitPayload.TYPE, BossHitPayload.CODEC);
    }

    public static void send(ServerPlayer player, BossHitPayload hit) {
        if (ServerPlayNetworking.canSend(player, BossHitPayload.TYPE)) ServerPlayNetworking.send(player, hit);
    }
}
