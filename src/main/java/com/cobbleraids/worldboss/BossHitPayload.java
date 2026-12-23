package com.cobbleraids.worldboss;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Another fighter's hit on the World Boss: who, how much, and where over the boss to show it. The Snobblemon client mod reads the same
 * layout, so a change here is a change there too.
 */
public record BossHitPayload(String name, int damage, double x, double y, double z) implements CustomPacketPayload {
    public static final Type<BossHitPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("cobbleraids", "boss_hit"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BossHitPayload> CODEC = StreamCodec.of(
            (buffer, hit) -> {
                buffer.writeUtf(hit.name, 64);
                buffer.writeVarInt(hit.damage);
                buffer.writeDouble(hit.x);
                buffer.writeDouble(hit.y);
                buffer.writeDouble(hit.z);
            },
            buffer -> new BossHitPayload(buffer.readUtf(64), buffer.readVarInt(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble()));

    @Override
    public Type<BossHitPayload> type() {
        return TYPE;
    }
}
