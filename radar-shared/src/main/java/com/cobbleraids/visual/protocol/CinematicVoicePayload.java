package com.cobbleraids.visual.protocol;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Optional speech intent, keyed to the exact visual cue and frozen subtitle script. */
public record CinematicVoicePayload(long sequence,UUID cue,UUID event,String dimension,int kind,String script,String scriptHash,
 int duration,int elapsed,boolean active,int volume) implements CustomPacketPayload {
 public static final Type<CinematicVoicePayload> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("cobbleraids","cinematic_voice_v1"));
 public static final StreamCodec<RegistryFriendlyByteBuf,CinematicVoicePayload> CODEC=StreamCodec.of((b,p)->p.write(b),CinematicVoicePayload::read);
 public CinematicVoicePayload {
  new CinematicVoiceKey(cue,event,dimension,script,scriptHash,duration,kind);
  if(sequence<0 || elapsed<0 || elapsed>duration || volume<0 || volume>100)throw new IllegalArgumentException("Invalid cinematic voice intent");
 }
 @Override public Type<? extends CustomPacketPayload> type() {return TYPE;}
 private void write(RegistryFriendlyByteBuf b) {b.writeVarLong(sequence);b.writeUUID(cue);b.writeUUID(event);b.writeUtf(dimension,96);b.writeByte(kind);b.writeUtf(script,64);b.writeUtf(scriptHash,64);b.writeVarInt(duration);b.writeVarInt(elapsed);b.writeBoolean(active);b.writeByte(volume);}
 private static CinematicVoicePayload read(RegistryFriendlyByteBuf b) {return new CinematicVoicePayload(b.readVarLong(),b.readUUID(),b.readUUID(),b.readUtf(96),b.readUnsignedByte(),b.readUtf(64),b.readUtf(64),b.readVarInt(),b.readVarInt(),b.readBoolean(),b.readUnsignedByte());}
}
