package com.cobbleraids.radarclient.mixin;

import com.cobbleraids.veilclient.ToastTiming;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(targets="net.minecraft.client.gui.components.toasts.ToastComponent$ToastInstance")
public abstract class WorldBossToastTimingMixin implements ToastTiming {
 @Shadow private long animationTime;
 @Shadow private long visibleTime;
 @Override public void cobbleraids$delayNotification(long millis) {
  if(animationTime>=0)animationTime+=millis;
  if(visibleTime>=0)visibleTime+=millis;
 }
}
