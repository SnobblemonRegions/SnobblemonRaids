package com.cobbleraids.worldboss;

import com.cobbleraids.fault.RaidFaultBarrier;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SolidBucketItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Nobody builds at a fallen star: while a meteor of the season is up, blocks, fluids and fire cannot be placed near it, so nobody arriving by
 * star ride lands in a trap. Operators in creative may. Blocks are refused where they are placed and
 * not at the click, so doors, beds and machines work with one in hand; a bucket is used on the air, so it has an event of its own.
 * Dispensers that pour or burn stay shut there ({@code MeteorDispenserMixin}). Pistons work: they move neither fluids nor fire, stopping them would
 * break the doors and farms of whoever lives nearby, and a star ride looks at the ground when it lands.
 */
public final class MeteorGuard {

    static final int RADIUS = 32;
    /** A bucket is aimed, so its player may stand further off than the block it fills. */
    private static final int REACH = 6;

    private MeteorGuard() {}

    public static void register() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            try {
                if (!lights(player.getItemInHand(hand)) || !guarded(player, level, hit.getBlockPos(), RADIUS)) return InteractionResult.PASS;
                // A chest or a machine still opens with a lighter in hand; sneaking is what would light it.
                if (!player.isSecondaryUseActive() && level.getBlockState(hit.getBlockPos()).getMenuProvider(level, hit.getBlockPos()) != null) {
                    return InteractionResult.PASS;
                }
                refuse((ServerPlayer) player);
                return InteractionResult.FAIL;
            } catch (Exception ex) {
                RaidFaultBarrier.report("meteor:no-building", ex);
                return InteractionResult.PASS;
            }
        });
        UseItemCallback.EVENT.register((player, level, hand) -> {
            ItemStack held = player.getItemInHand(hand);
            try {
                if (!pours(held) || !guarded(player, level, player.blockPosition(), RADIUS + REACH)) return InteractionResultHolder.pass(held);
                refuse((ServerPlayer) player);
                return InteractionResultHolder.fail(held);
            } catch (Exception ex) {
                RaidFaultBarrier.report("meteor:no-pouring", ex);
                return InteractionResultHolder.pass(held);
            }
        });
    }

    /** Asked by {@code MeteorBlockMixin} when a player is about to place a block, after the block they clicked had its say. Refuses and tells them. */
    public static boolean refusesBlock(Player player, Level level, BlockPos pos) {
        if (player == null || !guarded(player, level, pos, RADIUS)) return false;
        refuse((ServerPlayer) player);
        return true;
    }

    private static boolean lights(ItemStack held) {
        return held.getItem() instanceof FlintAndSteelItem || held.getItem() instanceof FireChargeItem;
    }

    private static boolean pours(ItemStack held) {
        return held.getItem() instanceof BucketItem && !held.is(Items.BUCKET);
    }

    private static boolean guarded(Player player, Level level, BlockPos pos, int radius) {
        if (level.isClientSide() || !(player instanceof ServerPlayer) || (player.isCreative() && player.hasPermissions(2))) return false;
        return near(level, pos, radius);
    }

    /** A dispenser here holds something that pours or burns. The field that knows whether a meteor is up is asked first, so elsewhere this costs nothing. */
    public static boolean keepsShut(Level level, BlockPos dispenser) {
        return near(level, dispenser, RADIUS + 1)   // it fills the block in front of it
                && level.getBlockEntity(dispenser, BlockEntityType.DISPENSER).map(holder -> holder.hasAnyMatching(MeteorGuard::poursOrBurns)).orElse(false);
    }

    private static boolean poursOrBurns(ItemStack held) {
        return pours(held) || held.getItem() instanceof SolidBucketItem || lights(held);
    }

    private static boolean near(Level level, BlockPos pos, int radius) {
        WorldBossState s = WorldBossService.seasonMeteor();
        return s != null && level.dimension().location().toString().equals(s.dimension())
                && WorldBossBorder.inside(s.x(), s.z(), radius, pos.getX() + 0.5, pos.getZ() + 0.5);
    }

    /** The client has already shown the item used up; vanilla tells it about the block, this about the item. */
    private static void refuse(ServerPlayer player) {
        player.containerMenu.sendAllDataToRemote();
        player.displayClientMessage(Component.literal("You cannot build near a fallen star.").withStyle(ChatFormatting.GOLD), true);
    }
}
