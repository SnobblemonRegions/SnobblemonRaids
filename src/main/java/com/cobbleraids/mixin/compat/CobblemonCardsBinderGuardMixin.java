package com.cobbleraids.mixin.compat;

import com.cobbleraids.fault.RaidFaultBarrier;
import com.cobbleraids.spawn.RaidBossEntityMarker;
import com.cobbleraids.spawn.RaidBossSpawner;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps a raid boss the species its definition names. Cobblemon Cards' Binder turns any unowned Pokemon that loads near a player wearing one
 * into a random species of the Binder's type (up to a 30% chance), and a raid boss is an unowned Pokemon: a tower's Rillaboom came out as a
 * Klink. The swap runs from Fabric's ENTITY_LOAD, which fires inside the boss's own add-to-level, so the boss is caught by the spawn flag the
 * first time and by its tag on any later reload. Pseudo and require 0: without Cobblemon Cards installed this does nothing.
 */
@Pseudo
@Mixin(targets = "com.howlite.cobblemoncards.event.BinderSpawnModifier", remap = false)
public abstract class CobblemonCardsBinderGuardMixin {

    @Inject(method = "onEntityLoad", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void cobbleraids$keepBossSpecies(PokemonEntity entity, ServerLevel level, CallbackInfo ci) {
        // Fails open: if the check throws, the Binder runs as its mod wrote it.
        try {
            if (RaidBossSpawner.isSpawning() || RaidBossEntityMarker.isRaidBoss(entity)) ci.cancel();
        } catch (Exception ex) {
            RaidFaultBarrier.report("mixin:cardsBinderGuard", ex);
        }
    }
}
