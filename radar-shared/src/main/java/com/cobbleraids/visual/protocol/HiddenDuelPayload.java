package com.cobbleraids.visual.protocol;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Exact server-owned entity identities; no client authority over combat. */
public record HiddenDuelPayload(long sequence, String dimension, Set<UUID> copies) implements CustomPacketPayload {
    public static final Type<HiddenDuelPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("cobbleraids", "hidden_duels_v1"));
    public static final StreamCodec<RegistryFriendlyByteBuf, HiddenDuelPayload> CODEC = StreamCodec.of(
            (b, p) -> p.write(b), HiddenDuelPayload::read);
    public HiddenDuelPayload {
        copies = Set.copyOf(copies);
        if (sequence < 0 || dimension.length() > 96 || ResourceLocation.tryParse(dimension) == null || copies.size() > 64)
            throw new IllegalArgumentException("Invalid hidden duel presentation");
    }
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    private void write(RegistryFriendlyByteBuf b) {
        b.writeVarLong(sequence); b.writeUtf(dimension, 96); b.writeVarInt(copies.size());
        for (var id : copies) b.writeUUID(id);
    }
    private static HiddenDuelPayload read(RegistryFriendlyByteBuf b) {
        long sequence = b.readVarLong(); String dimension = b.readUtf(96); int size = b.readVarInt();
        if (size < 0 || size > 64) throw new IllegalArgumentException("Too many hidden duel copies");
        var copies = new HashSet<UUID>();
        for (int i = 0; i < size; i++) copies.add(b.readUUID());
        return new HiddenDuelPayload(sequence, dimension, copies);
    }
}
