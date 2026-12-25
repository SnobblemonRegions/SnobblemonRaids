package com.cobbleraids.mixin.battle;

import com.cobbleraids.fault.RaidFaultBarrier;
import com.cobbleraids.raid.RaidRegistry;
import com.cobbleraids.raid.RaidSession;
import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Keeps an item used by hand out of a battle whose rules allow no items. RaidBattleSelectActionsMixin refuses the battle menu's items, but a
 * potion, berry or revive clicked in the world never sends that packet: Cobblemon puts it straight into the turn and takes it from the stack.
 *
 * <p>Every one of those ways asks BattleActor.canFitForcedAction first (checked with javap against Cobblemon 1.8.2), and with "no" says that the
 * item cannot be used now and leaves the stack alone. The method is final, so BattleActor itself is the class that runs.
 */
@Mixin(value = BattleActor.class, remap = false)
public abstract class RaidHandItemMixin {
    @Inject(method = "canFitForcedAction", at = @At("HEAD"), cancellable = true)
    private void cobbleRaids$noItemsByHand(CallbackInfoReturnable<Boolean> cir) {
        // Failing open lets one item through, as before.
        try {
            RaidSession raid = RaidRegistry.get(((BattleActor) (Object) this).getBattle());
            if (raid != null && !raid.rules().itemsAllowed()) cir.setReturnValue(false);
        } catch (Exception ex) {
            RaidFaultBarrier.report("mixin:hand-item", ex);
        }
    }
}
