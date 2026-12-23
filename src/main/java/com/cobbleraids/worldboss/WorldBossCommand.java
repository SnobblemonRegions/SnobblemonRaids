package com.cobbleraids.worldboss;

import com.cobbleraids.celestialboss.CelestialBoss;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code /cobbleraids worldboss ...}: players join, leave and check the fight; operators start,
 * stop and reload it.
 *
 * <p>Registered under the shared {@code cobbleraids} root by
 * {@link com.cobbleraids.command.RaidCommands}, which explains why each operator subcommand carries
 * its own permission check: a requirement on a shared root would be discarded when same-named
 * nodes merge.
 */
public final class WorldBossCommand {
    private static final int ADMIN_PERMISSION_LEVEL = 2;

    private WorldBossCommand() {}

    public static void build(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("cobbleraids")
                .then(Commands.literal("worldboss")
                        .then(Commands.literal("join").executes(WorldBossCommand::join))
                        .then(Commands.literal("leave").executes(WorldBossCommand::leave))
                        .then(Commands.literal("warp").executes(WorldBossCommand::warp))
                        .then(Commands.literal("ride").executes(ctx -> ride(ctx, false))
                                .then(Commands.literal("ask").executes(ctx -> ride(ctx, true))))
                        .then(Commands.literal("return").executes(WorldBossCommand::returnHome))
                        .then(Commands.literal("arena")
                                .requires(source -> source.hasPermission(ADMIN_PERMISSION_LEVEL))
                                .then(Commands.literal("list").executes(WorldBossCommand::arenaList))
                                .then(Commands.literal("clear").executes(WorldBossCommand::arenaClear))
                                .then(Commands.literal("scan").executes(ctx -> arenaScan(ctx, 64))
                                        .then(Commands.argument("radius", com.mojang.brigadier.arguments.IntegerArgumentType.integer(8, 128))
                                                .executes(ctx -> arenaScan(ctx, com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "radius"))))))
                        .then(Commands.literal("status").executes(WorldBossCommand::status))
                        .then(Commands.literal("me").executes(WorldBossCommand::me))
                        .then(Commands.literal("start")
                                .requires(source -> source.hasPermission(ADMIN_PERMISSION_LEVEL))
                                .executes(WorldBossCommand::start)
                                .then(Commands.literal("daily").executes(WorldBossCommand::startDaily))
                                .then(Commands.literal("meteor").executes(ctx -> startMeteor(ctx, null))
                                        .then(Commands.literal("small").executes(ctx -> startMeteor(ctx, "small")))
                                        .then(Commands.literal("medium").executes(ctx -> startMeteor(ctx, "medium")))
                                        .then(Commands.literal("large").executes(ctx -> startMeteor(ctx, "large")))))
                        .then(Commands.literal("stop")
                                .requires(source -> source.hasPermission(ADMIN_PERMISSION_LEVEL))
                                .executes(WorldBossCommand::stop))
                        .then(Commands.literal("win")
                                .requires(source -> source.hasPermission(ADMIN_PERMISSION_LEVEL))
                                .executes(ctx -> win(ctx, ctx.getSource().getPlayerOrException()))
                                .then(Commands.argument("player", net.minecraft.commands.arguments.EntityArgument.player())
                                        .executes(ctx -> win(ctx, net.minecraft.commands.arguments.EntityArgument.getPlayer(ctx, "player")))))
                        .then(Commands.literal("reload")
                                .requires(source -> source.hasPermission(ADMIN_PERMISSION_LEVEL))
                                .executes(WorldBossCommand::reload))));
    }

    private static int join(CommandContext<CommandSourceStack> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        String problem = WorldBossService.join(player);
        if (problem != null) {
            player.sendSystemMessage(Component.literal(problem).withStyle(ChatFormatting.RED));
            return 0;
        }
        return 1;
    }

    private static int warp(CommandContext<CommandSourceStack> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        String problem = WorldBossService.warp(player);
        if (problem != null) {
            player.sendSystemMessage(Component.literal(problem).withStyle(ChatFormatting.RED));
            return 0;
        }
        return 1;
    }

    /** The star ride to a meteor in the open, or the question to the player's party. */
    private static int ride(CommandContext<CommandSourceStack> ctx, boolean ask) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        String problem = ask ? StarRide.ask(player) : StarRide.ride(player);
        if (problem != null) {
            player.sendSystemMessage(Component.literal(problem).withStyle(ChatFormatting.RED));
            return 0;
        }
        return 1;
    }

    private static int returnHome(CommandContext<CommandSourceStack> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        String problem = WorldBossService.returnHome(player);
        if (problem != null) {
            player.sendSystemMessage(Component.literal(problem).withStyle(ChatFormatting.RED));
            return 0;
        }
        return 1;
    }

    /** Admin test tool: wins the active fight, crediting the rest of the pool to the chosen player (default: you). */
    private static int win(CommandContext<CommandSourceStack> ctx, ServerPlayer credit) {
        String problem = WorldBossService.forceWin(ctx.getSource().getServer(), credit);
        if (problem != null) {
            ctx.getSource().sendFailure(Component.literal(problem));
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.literal("World Boss won; the remaining damage went to " + credit.getGameProfile().getName()
                + ". Rewards are being paid through the normal defeat path.").withStyle(ChatFormatting.YELLOW), true);
        return 1;
    }

    private static int arenaList(CommandContext<CommandSourceStack> ctx) {
        var markers = com.cobbleraids.worldboss.arena.ArenaMarkers.get(ctx.getSource().getServer());
        for (var kind : com.cobbleraids.worldboss.arena.ArenaMarkers.Kind.values()) {
            var spots = markers.list(kind);
            ctx.getSource().sendSuccess(() -> Component.literal(kind.name().toLowerCase() + " markers: " + spots.size()).withStyle(ChatFormatting.YELLOW), false);
            for (var spot : spots) {
                ctx.getSource().sendSuccess(() -> Component.literal("  " + spot.dimension() + " " + spot.pos().getX() + " " + spot.pos().getY() + " "
                        + spot.pos().getZ()), false);
            }
        }
        return markers.list(com.cobbleraids.worldboss.arena.ArenaMarkers.Kind.SPAWN).size();
    }

    private static int arenaClear(CommandContext<CommandSourceStack> ctx) {
        var markers = com.cobbleraids.worldboss.arena.ArenaMarkers.get(ctx.getSource().getServer());
        markers.clear(com.cobbleraids.worldboss.arena.ArenaMarkers.Kind.SPAWN);
        markers.clear(com.cobbleraids.worldboss.arena.ArenaMarkers.Kind.ENTRANCE);
        markers.flush(ctx.getSource().getServer());
        ctx.getSource().sendSuccess(() -> Component.literal("Forgot every arena marker (the blocks stay where they are; /cobbleraids worldboss arena scan finds them again).")
                .withStyle(ChatFormatting.YELLOW), true);
        return 1;
    }

    /** Finds marker blocks that arrived without being placed by hand (a pasted schematic) in the loaded chunks round the operator and registers them. */
    private static int arenaScan(CommandContext<CommandSourceStack> ctx, int radius) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        var level = player.serverLevel();
        var markers = com.cobbleraids.worldboss.arena.ArenaMarkers.get(ctx.getSource().getServer());
        String dimension = level.dimension().location().toString();
        int minY = Math.max(level.getMinBuildHeight(), player.getBlockY() - 96), maxY = Math.min(level.getMaxBuildHeight() - 1, player.getBlockY() + 96);
        int added = 0;
        var pos = new net.minecraft.core.BlockPos.MutableBlockPos();
        int minX = player.getBlockX() - radius, maxX = player.getBlockX() + radius;
        int minZ = player.getBlockZ() - radius, maxZ = player.getBlockZ() + radius;
        // Walk the loaded chunks and skip every section that is only air: a marker is a block, so it is never in one. A radius of 128 is otherwise
        // some twelve million block reads on the server thread, nearly all of them air.
        for (int cx = minX >> 4; cx <= maxX >> 4; cx++) {
            for (int cz = minZ >> 4; cz <= maxZ >> 4; cz++) {
                var chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                var sections = chunk.getSections();
                for (int i = 0; i < sections.length; i++) {
                    if (sections[i].hasOnlyAir()) continue;
                    int baseY = (chunk.getMinSection() + i) << 4;
                    if (baseY + 15 < minY || baseY > maxY) continue;
                    for (int x = Math.max(minX, cx << 4); x <= Math.min(maxX, (cx << 4) + 15); x++) {
                        for (int z = Math.max(minZ, cz << 4); z <= Math.min(maxZ, (cz << 4) + 15); z++) {
                            for (int y = Math.max(minY, baseY); y <= Math.min(maxY, baseY + 15); y++) {
                                pos.set(x, y, z);
                                if (level.getBlockState(pos).getBlock() instanceof com.cobbleraids.worldboss.arena.ArenaMarkerBlock marker
                                        && markers.add(marker.kind(), new com.cobbleraids.worldboss.arena.ArenaMarkers.Spot(dimension, pos.immutable()))) added++;
                            }
                        }
                    }
                }
            }
        }
        if (added > 0) markers.flush(ctx.getSource().getServer());
        int found = added;
        ctx.getSource().sendSuccess(() -> Component.literal("Scan done: " + found + " new marker(s) registered (loaded chunks within " + radius + " blocks).")
                .withStyle(ChatFormatting.YELLOW), true);
        return found;
    }

    private static int leave(CommandContext<CommandSourceStack> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        boolean was = WorldBossService.leave(player);
        player.sendSystemMessage(Component.literal(was
                        ? "You will not start another duel by yourself. Your damage still counts."
                        : "You were not waiting for another duel.")
                .withStyle(ChatFormatting.YELLOW));
        return was ? 1 : 0;
    }

    private static int status(CommandContext<CommandSourceStack> ctx) {
        for (String line : WorldBossService.status()) {
            ctx.getSource().sendSystemMessage(Component.literal(line).withStyle(ChatFormatting.YELLOW));
        }
        return 1;
    }

    private static int me(CommandContext<CommandSourceStack> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        String share = WorldBossService.myShare(player.getUUID());
        player.sendSystemMessage(Component.literal(share == null
                        ? "There is no World Boss right now." : "You have dealt " + share + ".")
                .withStyle(ChatFormatting.YELLOW));
        return share == null ? 0 : 1;
    }

    /** Starts the daily renowned boss now, for testing; the scheduled one still comes at its time. */
    private static int startDaily(CommandContext<CommandSourceStack> ctx) {
        String problem = WorldBossService.startDaily(ctx.getSource().getServer(), ctx.getSource().getPlayer());
        if (problem != null) {
            ctx.getSource().sendFailure(Component.literal("Could not start the daily boss: " + problem));
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.literal("Daily boss started (the scheduled one still comes at its time)."), true);
        return 1;
    }

    /** Drops a meteor now, for testing; the scheduled ones still fall when their wait is over. Without a size one is drawn by weight. */
    private static int startMeteor(CommandContext<CommandSourceStack> ctx, String size) {
        String problem = CelestialBoss.drop(ctx.getSource().getServer(), ctx.getSource().getPlayer(), size);
        if (problem != null) {
            ctx.getSource().sendFailure(Component.literal("Could not drop a meteor: " + problem));
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.literal("Meteor dropped (the scheduled ones still fall when their wait is over)."), true);
        return 1;
    }

    private static int start(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer near = ctx.getSource().getPlayer();
        String problem = WorldBossService.start(ctx.getSource().getServer(), near);
        if (problem != null) {
            ctx.getSource().sendFailure(Component.literal("Could not start the World Boss: " + problem));
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.literal("World Boss started."), true);
        return 1;
    }

    private static int stop(CommandContext<CommandSourceStack> ctx) {
        var result = WorldBossService.stop(ctx.getSource().getServer());
        if (!result.wasActive() && result.swept() == 0) {
            ctx.getSource().sendFailure(Component.literal("No World Boss is active, and no leftover bosses stand at its last spot."));
            return 0;
        }
        String swept = result.swept() == 0 ? "" : " Removed " + result.swept() + " leftover boss(es) at its spot.";
        String message = (result.wasActive() ? "World Boss stopped." : "No World Boss was active.") + swept;
        ctx.getSource().sendSuccess(() -> Component.literal(message), true);
        return 1;
    }

    private static int reload(CommandContext<CommandSourceStack> ctx) {
        try {
            WorldBossConfig config = WorldBossConfigManager.reload();
            WorldBossService.refreshVisuals(ctx.getSource().getServer());
            ctx.getSource().sendSuccess(() -> Component.literal("World Boss config reloaded (enabled="
                    + config.enabled() + ")."), true);
            return 1;
        } catch (RuntimeException ex) {
            ctx.getSource().sendFailure(Component.literal("World Boss config not reloaded: " + ex.getMessage()));
            return 0;
        }
    }
}
