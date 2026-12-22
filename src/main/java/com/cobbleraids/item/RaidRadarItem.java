package com.cobbleraids.item;

import com.cobbleraids.radar.RaidRadarService;
import com.cobbleraids.raidio.RaidioMode;
import eu.pb4.polymer.core.api.item.PolymerItem;
import eu.pb4.polymer.resourcepack.api.PolymerModelData;
import eu.pb4.polymer.resourcepack.api.PolymerResourcePackUtils;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

/** Uses the vanilla filled-map renderer when open; no client code or core shaders. */
public final class RaidRadarItem extends Item implements PolymerItem {
    public static final RaidRadarItem INSTANCE = new RaidRadarItem();
    private static final String OPEN = "cobbleraids_radar_open";
    private static final String FLAT_MAP = "cobbleraids_radar_flat_map";
    /** The Raidio's model under {@code assets/cobbleraids/models/item/}, drawn by the resource pack Polymer builds ({@link RaidItemPack}). A player without it sees a clock. */
    static final String MODEL_PATH = "raidio";
    /** Requested when this class loads, which is before Polymer builds the pack. It sits on the clock the item is sent as. */
    private static final PolymerModelData MODEL = PolymerResourcePackUtils.requestModel(Items.CLOCK,
            ResourceLocation.fromNamespaceAndPath("cobbleraids", "item/" + MODEL_PATH));
    private RaidRadarItem() { super(new Properties().stacksTo(1)); }
    public static void register() {
        Registry.register(BuiltInRegistries.ITEM, ResourceLocation.fromNamespaceAndPath("cobbleraids", "raid_radar"), INSTANCE);
    }
    public static boolean isOpen(ItemStack stack) {
        return stack.is(INSTANCE) && stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBoolean(OPEN);
    }
    /** Whether the owner chose the flat map instead of the hologram (a choice in the radar menu, kept on the item). */
    public static boolean prefersFlatMap(ItemStack stack) {
        return stack.is(INSTANCE) && stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBoolean(FLAT_MAP);
    }
    /** Open with the hologram: the item stays a compass, because a held map would cover the hologram. Open with the map: a filled map, as before. */
    private static boolean showsMap(ItemStack stack, ServerPlayer player) {
        return player == null || RaidRadarService.showsFlatMap(stack, player);
    }
    @Override public Item getPolymerItem(ItemStack stack, ServerPlayer player) {
        // Raidio is heard, not seen. A clock stands in for the dial; a vanilla compass would point at world spawn and mislead.
        if (RaidioMode.enabled()) return Items.CLOCK;
        return isOpen(stack) && showsMap(stack, player) ? Items.FILLED_MAP : Items.COMPASS;
    }
    @Override public int getPolymerCustomModelData(ItemStack stack, ServerPlayer player) {
        return RaidioMode.enabled() ? MODEL.value() : -1;
    }
    @Override public ItemStack getPolymerItemStack(ItemStack stack, TooltipFlag flag,
                                                  HolderLookup.Provider lookup, ServerPlayer player) {
        ItemStack visual = PolymerItem.super.getPolymerItemStack(stack, flag, lookup, player);
        // Polymer 0.9.19's default component allow-list does not copy MAP_ID.
        // Without this the held map has no texture despite receiving the correct pixel packets.
        if (isOpen(stack)) {
            if (RaidioMode.enabled()) visual.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);   // a tuned-in Raidio glows
            else if (showsMap(stack, player)) visual.set(DataComponents.MAP_ID, stack.get(DataComponents.MAP_ID));
            else visual.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);   // an open radar projecting a hologram glows
        }
        return visual;
    }
    @Override public Component getName(ItemStack stack) { return Component.literal(RaidioMode.enabled() ? "Raidio" : "Raid Radar"); }
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.addAll(RaidioMode.enabled()
                ? CharterTooltip.lines("tool", "Raid finder", List.of("Use|tune in, or menu", "Sneak + use|next raid"),
                        List.of("Turn slowly: a clear tune means a raid is that way. It quickens and rises as you close in."), null, null, plainLines())
                : CharterTooltip.lines("tool", "Raid finder", List.of("Use|the radar menu", "Sneak + use|next raid"),
                        List.of("Shows the ground around you and the way to the raid."), null, null, plainLines()));
    }

    private static List<Component> plainLines() {
        List<Component> plain = new java.util.ArrayList<>();
        if (RaidioMode.enabled()) {
            plain.add(Component.literal("Use: tune in, or open the menu").withStyle(ChatFormatting.AQUA));
            plain.add(Component.literal("Turn around slowly: a clear tune means a raid is that way").withStyle(ChatFormatting.GRAY));
            plain.add(Component.literal("Sneak + use: next raid").withStyle(ChatFormatting.GRAY));
            plain.add(Component.literal("Each tier has its own tune; it quickens and rises as you close in").withStyle(ChatFormatting.DARK_GRAY));
            return plain;
        }
        plain.add(Component.literal("Use: raid charges / radar menu").withStyle(ChatFormatting.AQUA));
        plain.add(Component.literal("Sneak + use: next raid").withStyle(ChatFormatting.GRAY));
        plain.add(Component.literal("Topography of loaded terrain; direct bearing").withStyle(ChatFormatting.DARK_GRAY));
        return plain;
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) {
            boolean open = isOpen(stack);
            if (open && player.isShiftKeyDown()) {
                RaidRadarService.nextTarget(serverPlayer);
            } else {
                com.cobbleraids.radar.RaidRadarMenu.open(serverPlayer,hand);
            }
            player.getCooldowns().addCooldown(this, 10);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
    /** Switches this radar between the hologram and the flat map, and makes it resend whatever it now shows. */
    public static void toggleDisplayMode(ServerPlayer player,InteractionHand hand) {
        ItemStack stack=player.getItemInHand(hand);
        if(!stack.is(INSTANCE)) return;
        boolean flat=prefersFlatMap(stack);
        CustomData.update(DataComponents.CUSTOM_DATA,stack,tag -> tag.putBoolean(FLAT_MAP,!flat));
        RaidRadarService.forget(player.getUUID());
        player.displayClientMessage(Component.literal(flat?"Raid Radar: 3D hologram":"Raid Radar: flat map").withStyle(ChatFormatting.AQUA),true);
    }
    public static void toggle(ServerPlayer player,InteractionHand hand) {
        ItemStack stack=player.getItemInHand(hand);
        if(!stack.is(INSTANCE)) return;
        boolean open=isOpen(stack);
        if(!open && !stack.has(DataComponents.MAP_ID)) stack.set(DataComponents.MAP_ID,player.server.overworld().getFreeMapId());
        if(!open) {
            ItemStack other=player.getItemInHand(hand==InteractionHand.MAIN_HAND?InteractionHand.OFF_HAND:InteractionHand.MAIN_HAND);
            if(isOpen(other)) CustomData.update(DataComponents.CUSTOM_DATA,other,tag -> tag.putBoolean(OPEN,false));
        }
        CustomData.update(DataComponents.CUSTOM_DATA,stack,tag -> tag.putBoolean(OPEN,!open));
        RaidRadarService.forget(player.getUUID());
        String name=RaidioMode.enabled()?"Raidio":"Raid Radar";
        player.displayClientMessage(Component.literal(open?name+" closed":name+" online - sneak + use to cycle raids").withStyle(ChatFormatting.AQUA),true);
    }

}
