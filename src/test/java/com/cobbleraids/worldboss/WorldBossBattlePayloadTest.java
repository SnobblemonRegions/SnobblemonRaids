package com.cobbleraids.worldboss;

import com.cobbleraids.visual.protocol.WorldBossBattlePayload;
import io.netty.buffer.Unpooled;
import java.util.HexFormat;
import java.util.UUID;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WorldBossBattlePayloadTest {
    @Test void exactBattleGrantMatchesThePublishedWireVectorAndRoundTrips() {
        var source=new WorldBossBattlePayload(1,true,new UUID(0,1),new UUID(0,2),"minecraft:overworld",6000);
        var buffer=new RegistryFriendlyByteBuf(Unpooled.buffer(),RegistryAccess.EMPTY);
        try {
            WorldBossBattlePayload.CODEC.encode(buffer,source);
            var bytes=new byte[buffer.readableBytes()];buffer.getBytes(buffer.readerIndex(),bytes);
            assertEquals("01010000000000000000000000000000000100000000000000000000000000000002136d696e6563726166743a6f766572776f726c64f02e",HexFormat.of().formatHex(bytes));
            assertEquals(source,WorldBossBattlePayload.CODEC.decode(buffer));
            assertEquals(0,buffer.readableBytes());
        } finally {buffer.release();}
    }
    @Test void invalidPresentationLeasesCannotBecomePackets() {
        var event=new UUID(0,1);var battle=new UUID(0,2);
        assertThrows(IllegalArgumentException.class,()->new WorldBossBattlePayload(-1,true,event,battle,"minecraft:overworld",6000));
        assertThrows(IllegalArgumentException.class,()->new WorldBossBattlePayload(1,true,event,battle,"minecraft:overworld",0));
        assertThrows(IllegalArgumentException.class,()->new WorldBossBattlePayload(1,true,event,battle,"minecraft:overworld",6001));
        assertThrows(IllegalArgumentException.class,()->new WorldBossBattlePayload(1,true,event,battle,":overworld",6000));
        assertThrows(IllegalArgumentException.class,()->new WorldBossBattlePayload(1,true,event,battle,"INVALID SPACE",6000));
    }
}
