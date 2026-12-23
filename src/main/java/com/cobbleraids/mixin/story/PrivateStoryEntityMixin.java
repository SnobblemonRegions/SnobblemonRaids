package com.cobbleraids.mixin.story;

import com.cobbleraids.fault.RaidFaultBarrier;
import com.cobbleraids.story.StoryEntities;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Shows a story fight's Pokemon to its own player only.
 *
 * <p>ChunkMap.TrackedEntity.updatePlayer asks Entity.broadcastToPlayer before it sends an entity to a player. Neither LivingEntity, Mob nor
 * PokemonEntity overrides it (checked with javap against 1.21.1 and Cobblemon 1.8.2), so Entity itself is the class that runs.
 */
@Mixin(Entity.class)
public abstract class PrivateStoryEntityMixin {
    @Inject(method = "broadcastToPlayer", at = @At("HEAD"), cancellable = true)
    private void cobbleRaids$onlyForItsPlayer(ServerPlayer viewer, CallbackInfoReturnable<Boolean> cir) {
        // Failing open shows somebody a Cleffa that is not theirs, which they still cannot fight.
        try {
            if (StoryEntities.hiddenFrom((Entity) (Object) this, viewer)) cir.setReturnValue(false);
        } catch (Exception ex) {
            RaidFaultBarrier.report("mixin:private-story-entity", ex);
        }
    }
}
