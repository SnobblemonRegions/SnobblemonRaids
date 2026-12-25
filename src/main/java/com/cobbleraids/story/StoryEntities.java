package com.cobbleraids.story;

import com.cobbleraids.spawn.RaidBossEntityMarker;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * Which Pokemon stand in the world for one player only. The entity tracker asks {@link #hiddenFrom} before it shows an entity to somebody
 * (PrivateStoryEntityMixin), so nobody else's game ever hears of it: it cannot be seen, clicked or named by them.
 */
public final class StoryEntities {

    private static final Map<UUID, UUID> OWNER = new ConcurrentHashMap<>();
    /** Set while a private Pokemon is being created: it is shown to the players near it before the code that made it knows its id. */
    private static volatile UUID creatingFor;

    private StoryEntities() {}

    /** Asked for every entity a player comes near, so the answer for everything ordinary is one read. */
    public static boolean hiddenFrom(Entity entity, ServerPlayer viewer) {
        UUID creating = creatingFor;
        if (creating == null && OWNER.isEmpty()) return false;
        if (!(entity instanceof PokemonEntity pokemon)) return false;
        UUID owner = OWNER.get(entity.getUUID());
        // Marked before it is added to the world (RaidBossSpawner), so the player's own Pokemon sent out in the same call is not meant.
        if (owner == null && creating != null && RaidBossEntityMarker.isRaidBoss(pokemon)
                && RaidBossEntityMarker.spawnTick(pokemon).orElse(-1L) == entity.level().getGameTime()) owner = creating;
        return owner != null && !owner.equals(viewer.getUUID());
    }

    /** Runs {@code create}, in which every new raid boss belongs to {@code player} alone. Server thread. */
    public static <T> T creatingFor(UUID player, Supplier<T> create) {
        UUID before = creatingFor;
        creatingFor = player;
        try {
            return create.get();
        } finally {
            creatingFor = before;
        }
    }

    public static void give(Entity entity, UUID player) { OWNER.put(entity.getUUID(), player); }

    public static UUID ownerOf(Entity entity) { return entity == null ? null : OWNER.get(entity.getUUID()); }

    public static void forget(UUID entityId) { if (entityId != null) OWNER.remove(entityId); }

    static void clear() {
        OWNER.clear();
        creatingFor = null;
    }
}
