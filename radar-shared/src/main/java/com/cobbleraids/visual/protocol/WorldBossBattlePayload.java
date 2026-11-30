package com.cobbleraids.visual.protocol;

import java.util.Objects;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Optional presentation ownership of one exact native World Boss battle; no action authority. */
public record WorldBossBattlePayload(long sequence,boolean active,UUID event,UUID battle,String dimension,int leaseMillis)
        implements CustomPacketPayload {
    public static final Type<WorldBossBattlePayload> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("cobbleraids","worldboss_battle_v1"));
    public static final StreamCodec<RegistryFriendlyByteBuf,WorldBossBattlePayload> CODEC=StreamCodec.of((b,p)->p.write(b),WorldBossBattlePayload::read);
    public WorldBossBattlePayload {
        Objects.requireNonNull(event);Objects.requireNonNull(battle);Objects.requireNonNull(dimension);
        var id=ResourceLocation.tryParse(dimension);
        if(sequence<0 || dimension.length()>96 || id==null || !id.toString().equals(dimension)
                || leaseMillis<0 || leaseMillis>6000 || active && leaseMillis==0)
            throw new IllegalArgumentException("Invalid World Boss battle presentation");
    }
    @Override public Type<? extends CustomPacketPayload> type() {return TYPE;}
    private void write(RegistryFriendlyByteBuf b) {
        b.writeVarLong(sequence);b.writeBoolean(active);b.writeUUID(event);b.writeUUID(battle);b.writeUtf(dimension,96);b.writeVarInt(leaseMillis);
    }
    private static WorldBossBattlePayload read(RegistryFriendlyByteBuf b) {
        return new WorldBossBattlePayload(b.readVarLong(),b.readBoolean(),b.readUUID(),b.readUUID(),b.readUtf(96),b.readVarInt());
    }
}
