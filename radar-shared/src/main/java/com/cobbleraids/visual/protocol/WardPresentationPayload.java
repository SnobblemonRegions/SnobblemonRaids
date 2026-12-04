package com.cobbleraids.visual.protocol;

import java.util.Objects;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Bounded cosmetic phase cue. Pylon coordinates are relative to the matching Veil anchor. */
public record WardPresentationPayload(long sequence,UUID cue,UUID event,String dimension,int serial,int kind,
 int elapsed,boolean active,boolean rehearsal,boolean subtitles,float pylonX,float pylonY,float pylonZ) implements CustomPacketPayload {
 public static final Type<WardPresentationPayload> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("cobbleraids","ward_presentation_v1"));
 public static final StreamCodec<RegistryFriendlyByteBuf,WardPresentationPayload> CODEC=StreamCodec.of((b,p)->p.write(b),WardPresentationPayload::read);
 public WardPresentationPayload {
  Objects.requireNonNull(cue);Objects.requireNonNull(event);Objects.requireNonNull(dimension);
  if(sequence<0 || dimension.length()>96 || ResourceLocation.tryParse(dimension)==null || serial<1 || serial>2 || kind<0 || kind>2 || elapsed<0 || elapsed>3000
   || !Float.isFinite(pylonX) || !Float.isFinite(pylonY) || !Float.isFinite(pylonZ) || Math.abs(pylonX)>256 || Math.abs(pylonY)>256 || Math.abs(pylonZ)>256)
   throw new IllegalArgumentException("Invalid ward presentation");
 }
 @Override public Type<? extends CustomPacketPayload> type() {return TYPE;}
 private void write(RegistryFriendlyByteBuf b) {b.writeVarLong(sequence);b.writeUUID(cue);b.writeUUID(event);b.writeUtf(dimension,96);b.writeByte(serial);b.writeByte(kind);b.writeVarInt(elapsed);b.writeBoolean(active);b.writeBoolean(rehearsal);b.writeBoolean(subtitles);b.writeFloat(pylonX);b.writeFloat(pylonY);b.writeFloat(pylonZ);}
 private static WardPresentationPayload read(RegistryFriendlyByteBuf b) {return new WardPresentationPayload(b.readVarLong(),b.readUUID(),b.readUUID(),b.readUtf(96),b.readUnsignedByte(),b.readUnsignedByte(),b.readVarInt(),b.readBoolean(),b.readBoolean(),b.readBoolean(),b.readFloat(),b.readFloat(),b.readFloat());}
}
