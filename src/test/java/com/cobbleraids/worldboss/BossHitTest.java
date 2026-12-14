package com.cobbleraids.worldboss;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.netty.buffer.Unpooled;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** What the other fighters are told when somebody hits the World Boss. */
class BossHitTest {
    private final UUID ash = new UUID(0L, 1L), misty = new UUID(0L, 2L), brock = new UUID(0L, 3L);

    @Test
    @DisplayName("everyone else mid-duel hears of a hit, the one who landed it does not")
    void toldOfAHit() {
        Set<UUID> dueling = new LinkedHashSet<>(List.of(ash, misty, brock));
        assertEquals(List.of(ash, brock), WorldBossRules.toldOfHit(dueling, misty));
        assertEquals(List.of(), WorldBossRules.toldOfHit(Set.of(ash), ash));
    }

    @Test
    @DisplayName("a hit that landed never reads as 0")
    void shownDamage() {
        assertEquals(1, WorldBossRules.shownDamage(0.2f));
        assertEquals(63, WorldBossRules.shownDamage(63f));
        assertEquals(47, WorldBossRules.shownDamage(46.6f));
    }

    @Test
    @DisplayName("the numbers hang part way up the boss, never at its feet or out of sight")
    void anchorHeight() {
        assertEquals(2.5, WorldBossRules.hitAnchorHeight(1f), 1e-6);
        assertEquals(6.0, WorldBossRules.hitAnchorHeight(10f), 1e-6);
        assertEquals(9.0, WorldBossRules.hitAnchorHeight(40f), 1e-6);
    }

    @Test
    @DisplayName("the hit is written as name, damage, then the spot, which is what the client mod reads")
    void wireLayout() {
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        BossHitPayload.CODEC.encode(buffer, new BossHitPayload("Ash", 299, 10.5, -54.0, -3.25));
        assertEquals("Ash", buffer.readUtf(64));
        assertEquals(299, buffer.readVarInt());
        assertEquals(10.5, buffer.readDouble());
        assertEquals(-54.0, buffer.readDouble());
        assertEquals(-3.25, buffer.readDouble());
        assertEquals(0, buffer.readableBytes());
    }
}
