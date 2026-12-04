package com.cobbleraids.visual.protocol;

import java.util.Objects;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Version-three entrance presentation with frozen identity and authored text. No executable track, player move or arbitrary camera points. */
public record EntranceStoryPayload(long sequence,UUID scene,UUID event,String dimension,
 double x,double y,double z,int elapsedMillis,boolean active,boolean subtitles,String name,String line) implements CustomPacketPayload {
 public static final Type<EntranceStoryPayload> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("cobbleraids","entrance_preview_v3"));
 public static final StreamCodec<RegistryFriendlyByteBuf,EntranceStoryPayload> CODEC=StreamCodec.of((b,p)->p.write(b),EntranceStoryPayload::read);
 public EntranceStoryPayload {
  Objects.requireNonNull(scene);Objects.requireNonNull(event);Objects.requireNonNull(dimension);Objects.requireNonNull(name);Objects.requireNonNull(line);
  if(name.isBlank() || name.length()>96 || line.length()>256 || name.chars().anyMatch(Character::isISOControl) || line.chars().anyMatch(Character::isISOControl) || name.indexOf('\u00a7')>=0 || line.indexOf('\u00a7')>=0 || sequence<0 || dimension.length()>96 || ResourceLocation.tryParse(dimension)==null || elapsedMillis<0 || elapsedMillis>14000
   || !Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z) || Math.abs(x)>29999900 || Math.abs(z)>29999900 || Math.abs(y)>4000)
   throw new IllegalArgumentException("Invalid entrance preview");
 }
 @Override public Type<? extends CustomPacketPayload> type() {return TYPE;}
 private void write(RegistryFriendlyByteBuf b) {b.writeVarLong(sequence);b.writeUUID(scene);b.writeUUID(event);b.writeUtf(dimension,96);b.writeDouble(x);b.writeDouble(y);b.writeDouble(z);b.writeVarInt(elapsedMillis);b.writeBoolean(active);b.writeBoolean(subtitles);b.writeUtf(name,96);b.writeUtf(line,256);}
 private static EntranceStoryPayload read(RegistryFriendlyByteBuf b) {return new EntranceStoryPayload(b.readVarLong(),b.readUUID(),b.readUUID(),b.readUtf(96),b.readDouble(),b.readDouble(),b.readDouble(),b.readVarInt(),b.readBoolean(),b.readBoolean(),b.readUtf(96),b.readUtf(256));}
}
