package com.cobbleraids.radarclient.mixin;

import com.cobbleraids.veilclient.EntrancePreviewClient;
import com.cobbleraids.veilclient.EntranceCameraTrack;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Camera is the concrete pinned 1.21.1 render camera; Cobblemon wraps positions inside setup. */
@Mixin(Camera.class)
public abstract class WorldBossEntranceCameraMixin {
 @Shadow protected abstract void setPosition(double x,double y,double z);
 @Shadow protected abstract void setRotation(float yaw,float pitch);
 @Shadow private boolean detached;
 @Inject(method="setup",at=@At("TAIL"))
 private void cobbleraids$entranceFrame(BlockGetter level,Entity entity,boolean detached,boolean mirrored,float partialTick,CallbackInfo ci) {
  try {
   var pose=EntrancePreviewClient.pose((Camera)(Object)this);
   if(pose!=null) {
    setPosition(pose.x(),pose.y(),pose.z());setRotation(pose.yaw(),pose.pitch());
    double dx=pose.x()-entity.getX(),dy=pose.y()-entity.getEyeY(),dz=pose.z()-entity.getZ();
    this.detached=EntranceCameraTrack.detached(Math.sqrt(dx*dx+dy*dy+dz*dz));
   }
  } catch(RuntimeException failure) {EntrancePreviewClient.fault(failure);}
 }
}
