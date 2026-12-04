package com.cobbleraids.radarclient.mixin;

import com.cobbleraids.veilclient.EntrancePreviewClient;
import com.cobbleraids.veilclient.EntranceHudLayer;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;

/** Crossfades the native HUD without changing options or extending camera ownership. */
@Mixin(Gui.class)
public abstract class WorldBossEntranceGuiMixin {
 @WrapMethod(method="render")
 private void cobbleraids$entranceHud(GuiGraphics gui,DeltaTracker delta,Operation<Void> original) {
  boolean[] called={false};RuntimeException[] nativeFailure={null};
  Runnable nativeHud=()-> {called[0]=true;try {original.call(gui,delta);}catch(RuntimeException failure) {nativeFailure[0]=failure;throw failure;}};
  try {
   double opacity=EntrancePreviewClient.hudOpacity();
   EntranceHudLayer.render(gui,opacity,nativeHud);
   if(opacity<.999) {EntrancePreviewClient.draw(gui,1-opacity);EntrancePreviewClient.drawAmbient(gui);}
  } catch(RuntimeException failure) {
   if(nativeFailure[0]!=null)throw nativeFailure[0];
   EntrancePreviewClient.fault(failure);
   if(!called[0])nativeHud.run();
  }
 }
}
