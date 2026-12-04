package com.cobbleraids.visual.protocol;

import java.util.Objects;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** One viewer's current objective. Cosmetic, bounded, and refreshed while its real ward is active. */
public record WardGuidancePayload(long sequence,boolean active,UUID event,String dimension,int serial,
 int remaining,int charge,int helpers,int quorum,WardGuidanceRole role,int channelMillis,int feedback,int detail,
 double targetX,double targetY,double targetZ) implements CustomPacketPayload {
 public static final Type<WardGuidancePayload> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("cobbleraids","ward_guidance_v1"));
 public static final StreamCodec<RegistryFriendlyByteBuf,WardGuidancePayload> CODEC=StreamCodec.of((b,p)->p.write(b),WardGuidancePayload::read);
 public WardGuidancePayload {
  Objects.requireNonNull(event);Objects.requireNonNull(dimension);Objects.requireNonNull(role);
  if(sequence<0 || dimension.length()>96 || ResourceLocation.tryParse(dimension)==null || serial<1 || serial>2
   || remaining<0 || remaining>45000 || helpers<0 || helpers>50 || charge<helpers || charge>helpers*3
   || quorum<1 || quorum>5 || channelMillis<0 || channelMillis>6000 || feedback<0 || feedback>2 || detail<0 || detail>2
   || !Double.isFinite(targetX) || !Double.isFinite(targetY) || !Double.isFinite(targetZ)
   || Math.abs(targetX)>30000000 || Math.abs(targetZ)>30000000 || Math.abs(targetY)>4096)
   throw new IllegalArgumentException("Invalid ward guidance");
 }
 @Override public Type<? extends CustomPacketPayload> type() {return TYPE;}
 private void write(RegistryFriendlyByteBuf b) {
  b.writeVarLong(sequence);b.writeBoolean(active);b.writeUUID(event);b.writeUtf(dimension,96);b.writeByte(serial);
  b.writeVarInt(remaining);b.writeVarInt(charge);b.writeByte(helpers);b.writeByte(quorum);b.writeByte(role.ordinal());
  b.writeVarInt(channelMillis);b.writeByte(feedback);b.writeByte(detail);b.writeDouble(targetX);b.writeDouble(targetY);b.writeDouble(targetZ);
 }
 private static WardGuidancePayload read(RegistryFriendlyByteBuf b) {
  long sequence=b.readVarLong();boolean active=b.readBoolean();UUID event=b.readUUID();String dimension=b.readUtf(96);int serial=b.readUnsignedByte();
  int remaining=b.readVarInt(),charge=b.readVarInt(),helpers=b.readUnsignedByte(),quorum=b.readUnsignedByte(),role=b.readUnsignedByte();
  if(role>=WardGuidanceRole.values().length)throw new IllegalArgumentException("Invalid ward role");
  return new WardGuidancePayload(sequence,active,event,dimension,serial,remaining,charge,helpers,quorum,WardGuidanceRole.values()[role],
   b.readVarInt(),b.readUnsignedByte(),b.readUnsignedByte(),b.readDouble(),b.readDouble(),b.readDouble());
 }
}
