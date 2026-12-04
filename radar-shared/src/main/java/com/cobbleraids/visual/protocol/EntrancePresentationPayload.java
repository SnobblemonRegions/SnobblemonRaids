package com.cobbleraids.visual.protocol;

import java.util.Objects;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Version-two entrance presentation preferences. No executable track, player move or arbitrary camera points. */
public record EntrancePresentationPayload(long sequence,UUID scene,UUID event,String dimension,
 double x,double y,double z,int elapsedMillis,boolean active,boolean subtitles) implements CustomPacketPayload {
 public static final Type<EntrancePresentationPayload> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("cobbleraids","entrance_preview_v2"));
 public static final StreamCodec<RegistryFriendlyByteBuf,EntrancePresentationPayload> CODEC=StreamCodec.of((b,p)->p.write(b),EntrancePresentationPayload::read);
 public EntrancePresentationPayload {
  Objects.requireNonNull(scene);Objects.requireNonNull(event);Objects.requireNonNull(dimension);
  if(sequence<0 || dimension.length()>96 || ResourceLocation.tryParse(dimension)==null || elapsedMillis<0 || elapsedMillis>14000
   || !Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z) || Math.abs(x)>29999900 || Math.abs(z)>29999900 || Math.abs(y)>4000)
   throw new IllegalArgumentException("Invalid entrance preview");
 }
 @Override public Type<? extends CustomPacketPayload> type() {return TYPE;}
 private void write(RegistryFriendlyByteBuf b) {b.writeVarLong(sequence);b.writeUUID(scene);b.writeUUID(event);b.writeUtf(dimension,96);b.writeDouble(x);b.writeDouble(y);b.writeDouble(z);b.writeVarInt(elapsedMillis);b.writeBoolean(active);b.writeBoolean(subtitles);}
 private static EntrancePresentationPayload read(RegistryFriendlyByteBuf b) {return new EntrancePresentationPayload(b.readVarLong(),b.readUUID(),b.readUUID(),b.readUtf(96),b.readDouble(),b.readDouble(),b.readDouble(),b.readVarInt(),b.readBoolean(),b.readBoolean());}
}
