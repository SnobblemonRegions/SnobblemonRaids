package com.cobbleraids.visual.protocol;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Current ward results only: zero none/cancelled, one success, two failed. No replay or commands. */
public record WardAftermathPayload(long sequence,boolean active,UUID event,String dimension,int first,int second,boolean held) implements CustomPacketPayload {
 public static final Type<WardAftermathPayload> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("cobbleraids","ward_aftermath_v1"));
 public static final StreamCodec<RegistryFriendlyByteBuf,WardAftermathPayload> CODEC=StreamCodec.of((b,p)->p.write(b),WardAftermathPayload::read);
 public WardAftermathPayload {
  Objects.requireNonNull(event);Objects.requireNonNull(dimension);
  if(sequence<0 || dimension.length()>96 || ResourceLocation.tryParse(dimension)==null || first<0 || first>2 || second<0 || second>2 || second!=0 && first==0)
   throw new IllegalArgumentException("Invalid ward aftermath snapshot");
 }
 @Override public Type<? extends CustomPacketPayload> type() {return TYPE;}
 private void write(RegistryFriendlyByteBuf b) {b.writeVarLong(sequence);b.writeBoolean(active);b.writeUUID(event);b.writeUtf(dimension,96);b.writeByte(first);b.writeByte(second);b.writeBoolean(held);}
 private static WardAftermathPayload read(RegistryFriendlyByteBuf b) {return new WardAftermathPayload(b.readVarLong(),b.readBoolean(),b.readUUID(),b.readUtf(96),b.readUnsignedByte(),b.readUnsignedByte(),b.readBoolean());}
}
