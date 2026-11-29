package com.cobbleraids.radarclient.mixin;

import com.cobbleraids.veilclient.WorldBossHud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Optional Cobblemon 1.8.2 helper, verified from its concrete drawScaledText overload.
 * Both named-development and intermediary-runtime descriptors are explicit because this
 * companion has no Cobblemon compile/runtime dependency to supply a remapping target.
 */
@Pseudo
@Mixin(targets="com.cobblemon.mod.common.client.render.RenderHelperKt",remap=false)
public abstract class WorldBossBattleHintMixin {
    @ModifyVariable(method={
        "drawScaledText(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/network/chat/MutableComponent;Ljava/lang/Number;Ljava/lang/Number;FLjava/lang/Number;IIZZLjava/lang/Integer;Ljava/lang/Integer;)V",
        "drawScaledText(Lnet/minecraft/class_332;Lnet/minecraft/class_2960;Lnet/minecraft/class_5250;Ljava/lang/Number;Ljava/lang/Number;FLjava/lang/Number;IIZZLjava/lang/Integer;Ljava/lang/Integer;)V"
    },at=@At("HEAD"),argsOnly=true,index=4,remap=false)
    private static Number cobbleraids$separateMovementHint(Number original,GuiGraphics gui,ResourceLocation font,
            MutableComponent text,Number x,Number y,float scale,Number opacity,int color,int shadow,
            boolean centered,boolean shadowed,Integer wrap,Integer spacing) {
        try { return WorldBossHud.battleHintY(gui,text,original); }
        catch(RuntimeException failure) { WorldBossHud.fault(failure);return original; }
    }
}
