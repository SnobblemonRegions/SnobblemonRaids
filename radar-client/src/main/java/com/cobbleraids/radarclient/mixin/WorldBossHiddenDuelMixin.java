package com.cobbleraids.radarclient.mixin;

import com.cobbleraids.veilclient.DistortionVeilClient;
import com.cobbleraids.veilclient.HiddenDuelClient;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dispatcher owns the complete draw, including native shadow, layers and send-out geometry. */
@Mixin(EntityRenderDispatcher.class)
public abstract class WorldBossHiddenDuelMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void cobbleraids$hidePrivateCopy(Entity entity, double x, double y, double z, float yaw, float partial,
            PoseStack poses, MultiBufferSource buffers, int light, CallbackInfo ci) {
        try { if (HiddenDuelClient.hidden(entity)) ci.cancel(); }
        catch (RuntimeException failure) { DistortionVeilClient.reportFault("hidden duel draw", failure); }
    }
}
