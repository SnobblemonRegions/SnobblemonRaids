package com.cobbleraids.radarclient.mixin;

import com.cobbleraids.veilclient.EntrancePreviewClient;
import com.cobbleraids.veilclient.NotificationPause;
import com.cobbleraids.veilclient.ToastTiming;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** Bounded deferral during directed entrance or displayed finale; no queue entries are removed. */
@Mixin(ToastComponent.class)
public abstract class WorldBossToastMixin {
 @Shadow @Final private List<?> visible;
 @Unique private final NotificationPause cobbleraids$pause=new NotificationPause();
 @WrapMethod(method="render")
 private void cobbleraids$deferNotifications(GuiGraphics gui,Operation<Void> original) {
  boolean paused=false;
  try {
   long offset=cobbleraids$pause.update(EntrancePreviewClient.hidesHands() || com.cobbleraids.veilclient.FinaleClient.defersNotifications(),Util.getMillis());
   if(offset>0)for(Object toast:visible)if(toast instanceof ToastTiming timing)timing.cobbleraids$delayNotification(offset);
   paused=cobbleraids$pause.paused();
  } catch(RuntimeException failure) {EntrancePreviewClient.fault(failure);}
  if(!paused)original.call(gui);
 }
}
