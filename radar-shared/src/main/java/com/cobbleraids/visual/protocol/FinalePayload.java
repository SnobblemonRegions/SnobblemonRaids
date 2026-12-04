package com.cobbleraids.visual.protocol;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Bounded, world-only post-event presentation. No dependency on a surviving boss or bubble entity. */
public record FinalePayload(long sequence,UUID cue,UUID event,String dimension,double x,double y,double z,int kind,int elapsed,
 boolean active,boolean rehearsal,int detail,boolean subtitles,String title,String line) implements CustomPacketPayload {
 public static final Type<FinalePayload> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("cobbleraids","finale_v1"));
 public static final StreamCodec<RegistryFriendlyByteBuf,FinalePayload> CODEC=StreamCodec.of((b,p)->p.write(b),FinalePayload::read);
 public FinalePayload {
  Objects.requireNonNull(cue);Objects.requireNonNull(event);Objects.requireNonNull(dimension);Objects.requireNonNull(title);Objects.requireNonNull(line);
  if(sequence<0 || dimension.length()>96 || ResourceLocation.tryParse(dimension)==null || kind<0 || kind>1 || elapsed<0 || elapsed>(kind==0?11000:8000) || detail<0 || detail>2
   || !Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z) || Math.abs(x)>29999900 || Math.abs(z)>29999900 || Math.abs(y)>4000
   || title.isBlank() || title.length()>128 || line.length()>256 || title.chars().anyMatch(Character::isISOControl) || line.chars().anyMatch(Character::isISOControl))throw new IllegalArgumentException("Invalid finale presentation");
 }
 @Override public Type<? extends CustomPacketPayload> type() {return TYPE;}
 private void write(RegistryFriendlyByteBuf b) {b.writeVarLong(sequence);b.writeUUID(cue);b.writeUUID(event);b.writeUtf(dimension,96);b.writeDouble(x);b.writeDouble(y);b.writeDouble(z);b.writeByte(kind);b.writeVarInt(elapsed);b.writeBoolean(active);b.writeBoolean(rehearsal);b.writeByte(detail);b.writeBoolean(subtitles);b.writeUtf(title,128);b.writeUtf(line,256);}
 private static FinalePayload read(RegistryFriendlyByteBuf b) {return new FinalePayload(b.readVarLong(),b.readUUID(),b.readUUID(),b.readUtf(96),b.readDouble(),b.readDouble(),b.readDouble(),b.readUnsignedByte(),b.readVarInt(),b.readBoolean(),b.readBoolean(),b.readUnsignedByte(),b.readBoolean(),b.readUtf(128),b.readUtf(256));}
}
