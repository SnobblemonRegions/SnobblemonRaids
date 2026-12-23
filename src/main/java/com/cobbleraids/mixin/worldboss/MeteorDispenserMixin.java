package com.cobbleraids.mixin.worldboss;

import com.cobbleraids.fault.RaidFaultBarrier;
import com.cobbleraids.worldboss.MeteorGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps a dispenser from pouring or lighting anything at a fallen star, which players may not do there either ({@link MeteorGuard}). It stays
 * shut as a whole: which slot it would use is drawn inside the method. A dropper has its own version of this method and only throws items.
 */
@Mixin(DispenserBlock.class)
public abstract class MeteorDispenserMixin {
    @Inject(method = "dispenseFrom", at = @At("HEAD"), cancellable = true)
    private void cobbleRaids$shutAtAFallenStar(ServerLevel level, BlockState state, BlockPos pos, CallbackInfo ci) {
        try {
            if (MeteorGuard.keepsShut(level, pos)) ci.cancel();
        } catch (Exception ex) {
            RaidFaultBarrier.report("mixin:dispenseFrom", ex);
        }
    }
}
