package com.cobbleraids.veilclient;

import static org.junit.jupiter.api.Assertions.*;
import com.cobbleraids.visual.protocol.WardGuidancePayload;
import com.cobbleraids.visual.protocol.WardGuidanceRole;
import io.netty.buffer.Unpooled;
import java.util.UUID;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.junit.jupiter.api.Test;

class WardGuidancePayloadTest {
 @Test void everyRoleSurvivesTheActualWireCodecWithoutChangingTheObjective() {
  for(var role:WardGuidanceRole.values()) {
   var p=new WardGuidancePayload(42,true,new UUID(1,2),"cobbleraids:world_boss_realm",2,43000,7,3,3,role,4000,1,2,1024.5,128,980.5);
   var buf=new RegistryFriendlyByteBuf(Unpooled.buffer(),RegistryAccess.EMPTY);
   try {WardGuidancePayload.CODEC.encode(buf,p);assertEquals(p,WardGuidancePayload.CODEC.decode(buf));assertEquals(0,buf.readableBytes());}
   finally {buf.release();}
  }
 }
 @Test void invalidTimeCoordinatesAndContributionCountsCannotReachTheHud() {
  assertThrows(IllegalArgumentException.class,()->new WardGuidancePayload(1,true,new UUID(1,2),"minecraft:overworld",1,45001,0,0,1,WardGuidanceRole.WAIT,0,0,2,0,0,0));
  assertThrows(IllegalArgumentException.class,()->new WardGuidancePayload(1,true,new UUID(1,2),"minecraft:overworld",1,45000,4,1,1,WardGuidanceRole.WAIT,0,0,2,0,0,0));
  assertThrows(IllegalArgumentException.class,()->new WardGuidancePayload(1,true,new UUID(1,2),"minecraft:overworld",1,45000,0,0,1,WardGuidanceRole.WAIT,0,0,2,Double.NaN,0,0));
 }
}
