package com.cobbleraids.mixin.worldboss;

import com.cobbleraids.fault.RaidFaultBarrier;
import com.cobbleraids.worldboss.MeteorGuard;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nobody builds at a fallen star ({@link MeteorGuard}). Here rather than at the click, so whatever was clicked still opens. */
@Mixin(BlockItem.class)
public abstract class MeteorBlockMixin {
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void cobbleRaids$noBuildingAtAFallenStar(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> cir) {
        try {
            if (MeteorGuard.refusesBlock(context.getPlayer(), context.getLevel(), context.getClickedPos())) cir.setReturnValue(InteractionResult.FAIL);
        } catch (Exception ex) {
            RaidFaultBarrier.report("mixin:place", ex);
        }
    }
}
