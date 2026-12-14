package com.cobbleraids.veilclient;
import static org.junit.jupiter.api.Assertions.*;
import com.cobbleraids.visual.protocol.CinematicVoicePayload;
import io.netty.buffer.Unpooled;
import java.util.UUID;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.junit.jupiter.api.Test;
class CinematicVoicePayloadTest {
 @Test void exactCueIdentityPreferencesAndScriptFingerprintSurviveTheWire() {
  for(int kind=0;kind<3;kind++) {
   var p=new CinematicVoicePayload(87,new UUID(1,2),new UUID(3,4),"cobbleraids:world_boss_realm",kind,"distortion_entrance_first_v2","a".repeat(64),14000,500,true,100);
   var buffer=new RegistryFriendlyByteBuf(Unpooled.buffer(),RegistryAccess.EMPTY);
   try {CinematicVoicePayload.CODEC.encode(buffer,p);assertEquals(p,CinematicVoicePayload.CODEC.decode(buffer));assertEquals(0,buffer.readableBytes());}
   finally {buffer.release();}
  }
 }
 @Test void unsafeAssetPathsInvalidHashesAndVolumeCannotReachNativePlayback() {
  assertThrows(IllegalArgumentException.class,()->new CinematicVoicePayload(1,new UUID(1,2),new UUID(3,4),"minecraft:overworld",0,"../bad","a".repeat(64),14000,0,true,100));
  assertThrows(IllegalArgumentException.class,()->new CinematicVoicePayload(1,new UUID(1,2),new UUID(3,4),"minecraft:overworld",0,"safe","bad",14000,0,true,100));
  assertThrows(IllegalArgumentException.class,()->new CinematicVoicePayload(1,new UUID(1,2),new UUID(3,4),"minecraft:overworld",0,"safe","a".repeat(64),14000,0,true,101));
 }
}
