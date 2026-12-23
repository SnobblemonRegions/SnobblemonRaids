package com.cobbleraids.worldboss;

import com.cobbleraids.RaidLog;
import com.cobbleraids.celestialboss.CelestialBoss;
import com.cobbleraids.worldboss.arena.ArenaSpot;
import com.cobblemon.mod.common.Cobblemon;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The star ride: while the season is on, a click takes a player to the edge of a meteor's crater out in the open, once for each meteor, and
 * {@code return} takes them back, once. Offered only for a crater they may fight at and that has room; the ground is checked at the moment of the
 * ride. Their party is asked too, and each member says yes for themselves. Server thread only.
 */
public final class StarRide {

    private static final String COMMAND = "/cobbleraids worldboss ride";
    /** Rings round the boss to look for ground on, nearest to the crater's edge first. */
    private static final int[] RINGS = {14, 18, 22, 26, 30, 10};
    private static final int VERTICAL = 24;
    private static final long ASK_AGAIN_MILLIS = 60_000L;
    /** How far below the saved place its ground may be: somebody who rode off in flight is set down. */
    private static final int BACK_DROP = 24;
    private static final Set<Block> HARMFUL = Set.of(Blocks.MAGMA_BLOCK, Blocks.CACTUS, Blocks.SWEET_BERRY_BUSH, Blocks.WITHER_ROSE,
            Blocks.POWDER_SNOW, Blocks.LAVA_CAULDRON, Blocks.POINTED_DRIPSTONE, Blocks.NETHER_PORTAL, Blocks.END_PORTAL, Blocks.END_GATEWAY,
            Blocks.TNT, Blocks.TRIPWIRE);

    private static final Map<UUID, Long> ASKED = new HashMap<>();
    private static boolean partyLooked;
    private static Method partyMembers;

    private StarRide() {}

    static void reset() { ASKED.clear(); }

    /** Takes the player to the crater's edge. Returns null on success, else why not. */
    public static String ride(ServerPlayer player) {
        WorldBossState s = WorldBossService.standingMeteor();
        String why = cannotRide(player, s);
        if (why != null) return why;
        ResourceLocation id = ResourceLocation.tryParse(s.dimension());
        ServerLevel level = id == null ? null : player.server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        if (level == null) return "The meteor's world is not loaded.";
        BlockPos boss = BlockPos.containing(s.x(), s.y(), s.z());
        BlockPos target = landing(level, boss).orElse(null);
        if (target == null) return "There is no safe ground at this crater. You have to walk.";
        WorldBossService.saveOrigin(player);
        s.fighters().rode(player.getUUID());
        s.touch();
        float yaw = (float) Math.toDegrees(Math.atan2(target.getX() - boss.getX(), boss.getZ() - target.getZ()));
        player.stopRiding();
        player.teleportTo(level, target.getX() + 0.5, target.getY(), target.getZ() + 0.5, yaw, 0f);
        player.resetFallDistance();
        WorldBossService.say(player, "The star set you down at the crater. Right-click the boss to duel. /cobbleraids worldboss return takes you back once.",
                ChatFormatting.LIGHT_PURPLE);
        askParty(player, s);
        return null;
    }

    /** Asks the player's party, without moving anybody. Returns null when somebody was asked, else why not. */
    public static String ask(ServerPlayer player) {
        WorldBossState s = WorldBossService.standingMeteor();
        if (s == null) return "There is no meteor to ride to right now.";
        if (askedLately(player.getUUID())) return "You asked your party a moment ago.";
        if (askParty(player, s) == 0) return "Nobody in your party can ride along right now.";
        WorldBossService.say(player, "Your party was asked. Each member decides alone.", ChatFormatting.LIGHT_PURPLE);
        return null;
    }

    /** The line that offers the ride, for a player who may take it now; empty for anyone else. */
    public static Optional<MutableComponent> offer(ServerPlayer player) {
        return cannotRide(player, WorldBossService.standingMeteor()) != null ? Optional.empty()
                : Optional.of(button("[Ride the star to the crater]"));
    }

    private static MutableComponent button(String text) {
        return Component.literal("\u00bb ").withStyle(ChatFormatting.DARK_AQUA).append(Component.literal(text)
                .withStyle(Style.EMPTY.withColor(ChatFormatting.AQUA).withBold(true)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, COMMAND))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                                Component.literal("Takes you to the edge of the crater. /cobbleraids worldboss return takes you back.")))));
    }

    /** Asked again for every ride: what was true when the offer was sent may not be any more. */
    private static String cannotRide(ServerPlayer player, WorldBossState s) {
        if (s == null) return "There is no meteor to ride to right now.";
        if (!player.isAlive() || player.isSpectator()) return "You cannot ride right now.";
        if (Cobblemon.INSTANCE.getBattleRegistry().getBattleByParticipatingPlayer(player) != null
                || com.cobbleraids.duel.RaidDuelService.isInRaid(player.getUUID())) return "Finish your current battle first.";
        if (inRun(player)) return "Finish or leave this run first.";
        if (WorldBossService.atTheBoss(player, s)) return "You are already at the crater.";
        if (s.fighters().hasRidden(player.getUUID())) return "You already rode to this meteor. The star carries you once.";
        String locked = WorldBossService.meteorRefusal(player, s);
        if (locked != null) return locked;
        if (!WorldBossService.hasPlace(player.getUUID(), s)) return "The crater is full right now.";
        return null;
    }

    private static boolean askedLately(UUID player) {
        Long last = ASKED.get(player);
        return last != null && System.currentTimeMillis() - last < ASK_AGAIN_MILLIS;
    }

    /** @return how many were asked */
    private static int askParty(ServerPlayer player, WorldBossState s) {
        if (askedLately(player.getUUID())) return 0;
        int asked = 0;
        for (UUID id : party(player.getUUID())) {
            ServerPlayer member = id.equals(player.getUUID()) ? null : player.server.getPlayerList().getPlayer(id);
            if (member == null || cannotRide(member, s) != null) continue;
            member.sendSystemMessage(CelestialBoss.prefix().append(Component.literal(player.getGameProfile().getName() + " is going to the "
                    + s.meteorSize() + " meteor. Do you want to come along?\n").withStyle(ChatFormatting.YELLOW)).append(button("[Yes, take me there]")));
            asked++;
        }
        if (asked > 0) ASKED.put(player.getUUID(), System.currentTimeMillis());
        return asked;
    }

    /** The members of the player's hub party, as CobbleTowers knows them; empty without it. */
    @SuppressWarnings("unchecked")
    private static List<UUID> party(UUID player) {
        if (!partyLooked) {
            partyLooked = true;
            try {
                partyMembers = Class.forName("com.cobbletowers.season.PartyLookup").getMethod("members", UUID.class);
            } catch (ReflectiveOperationException | LinkageError absent) {
                partyMembers = null;
            }
        }
        if (partyMembers == null) return List.of();
        try {
            List<UUID> members = (List<UUID>) partyMembers.invoke(null, player);
            return members == null ? List.of() : List.copyOf(members);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            partyMembers = null;
            RaidLog.error("Reading the hub party failed; star rides no longer ask it", ex);
            return List.of();
        }
    }

    static boolean inRun(ServerPlayer player) { return WorldBossRules.runWorld(player.level().dimension().location().getNamespace()); }

    /** Where to set a player down who goes back to {@code saved}: there, or on the ground below it. Empty when it is walled up, or not safe. */
    static Optional<Vec3> wayBackSpot(ServerPlayer player, ServerLevel level, Vec3 saved) {
        for (int side = 0; side < 4; side++) {   // collisions are only seen in loaded chunks
            level.getChunkAt(BlockPos.containing(saved.add((side & 1) * 2 - 1, 0, (side & 2) - 1)));
        }
        OptionalInt down = ArenaSpot.drop(BACK_DROP, fall -> {
            Vec3 at = saved.subtract(0, fall, 0);
            return at.y > level.getMinBuildHeight() && level.noCollision(player.getDimensions(Pose.STANDING).makeBoundingBox(at));
        }, fall -> level.getFluidState(BlockPos.containing(saved.subtract(0, fall, 0))).is(FluidTags.WATER));
        if (down.isEmpty()) return Optional.empty();
        Vec3 spot = saved.subtract(0, down.getAsInt(), 0);
        BlockPos feet = BlockPos.containing(spot);
        boolean safe = spot.y - 1 > level.getMinBuildHeight() && ArenaSpot.clear(feet, pos -> hot(level.getBlockState(pos)))
                && !HARMFUL.contains(level.getBlockState(feet).getBlock()) && !HARMFUL.contains(level.getBlockState(feet.below()).getBlock());
        return safe ? Optional.of(spot) : Optional.empty();
    }

    private static boolean hot(BlockState state) { return state.getFluidState().is(FluidTags.LAVA) || state.is(BlockTags.FIRE); }

    /** Under the open sky if there is such a place, so that a hill beside the crater does not put anybody in the cave inside it. */
    private static Optional<BlockPos> landing(ServerLevel level, BlockPos boss) {
        Optional<BlockPos> open = landing(level, boss, level::canSeeSky);
        return open.isPresent() ? open : landing(level, boss, feet -> true);
    }

    private static Optional<BlockPos> landing(ServerLevel level, BlockPos boss, Predicate<BlockPos> wanted) {
        return ArenaSpot.near(boss, RINGS, VERTICAL,
                pos -> level.getBlockState(pos).isFaceSturdy(level, pos, Direction.UP) && level.getWorldBorder().isWithinBounds(pos),
                pos -> level.getBlockState(pos).getCollisionShape(level, pos).isEmpty(),
                feet -> wanted.test(feet) && ArenaSpot.clear(feet, pos -> harmful(level.getBlockState(pos))));
    }

    /** Any fluid, fire, or a block that hurts, traps or moves whoever touches it. */
    private static boolean harmful(BlockState state) {
        return !state.getFluidState().isEmpty() || state.is(BlockTags.FIRE) || state.is(BlockTags.CAMPFIRES)
                || state.is(BlockTags.PRESSURE_PLATES) || HARMFUL.contains(state.getBlock());
    }
}
