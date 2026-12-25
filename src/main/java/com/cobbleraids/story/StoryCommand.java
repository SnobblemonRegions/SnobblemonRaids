package com.cobbleraids.story;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.io.IOException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code /cobbleraids story ...}: staff start, stop and place the private story fights. Under the shared root, so the whole branch carries its
 * own permission check; see {@link com.cobbleraids.command.RaidCommands}.
 */
public final class StoryCommand {
    private static final int ADMIN_PERMISSION_LEVEL = 2;

    private StoryCommand() {}

    public static void build(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("cobbleraids").then(Commands.literal("story")
                .requires(source -> source.hasPermission(ADMIN_PERMISSION_LEVEL))
                .then(Commands.literal("start").then(Commands.argument("player", EntityArgument.player())
                        .executes(ctx -> start(ctx, StoryConfig.TINY_CRATER))
                        .then(fight().executes(ctx -> start(ctx, StringArgumentType.getString(ctx, "fight"))))))
                .then(Commands.literal("stop").then(Commands.argument("player", EntityArgument.player()).executes(StoryCommand::stop)))
                .then(Commands.literal("reset").then(Commands.argument("player", EntityArgument.player()).executes(StoryCommand::reset)))
                .then(Commands.literal("status").executes(StoryCommand::status))
                .then(Commands.literal("place").then(fight().executes(ctx -> place(ctx, true))
                        .then(Commands.literal("clear").executes(ctx -> place(ctx, false)))))
                .then(Commands.literal("reload").executes(StoryCommand::reload))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> fight() {
        return Commands.argument("fight", StringArgumentType.word())
                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(StoryConfigManager.get().fights().keySet(), builder));
    }

    private static int start(CommandContext<CommandSourceStack> ctx, String fightId) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
        String name = player.getGameProfile().getName();
        CommandSourceStack source = ctx.getSource();
        PrivateFight.start(player, fightId, result ->
                source.sendSuccess(() -> Component.literal("Story fight " + fightId + " of " + name + ": " + result), true));
        return reply(ctx, "Asked for " + fightId + " for " + name + ". The result follows here.");
    }

    private static int stop(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        return reply(ctx, PrivateFight.stop(EntityArgument.getPlayer(ctx, "player")) ? "Stopped." : "That player has no story fight.");
    }

    private static int reset(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
        PrivateFight.stop(player);
        PrivateFight.forgetDamage(player.getUUID());
        return reply(ctx, "Stopped, and the damage of earlier tries is forgotten.");
    }

    private static int status(CommandContext<CommandSourceStack> ctx) {
        for (String line : PrivateFight.status()) reply(ctx, line);
        return 1;
    }

    /** The opponent will stand where the caller stands and look where the caller looks. */
    private static int place(CommandContext<CommandSourceStack> ctx, boolean here) throws CommandSyntaxException {
        String fightId = StringArgumentType.getString(ctx, "fight");
        if (!StoryConfigManager.get().fights().containsKey(fightId)) return fail(ctx, "There is no story fight " + fightId + ".");
        ServerPlayer player = here ? ctx.getSource().getPlayerOrException() : null;
        StoryConfig.Place place = player == null ? null : new StoryConfig.Place(player.level().dimension().location().toString(),
                tenth(player.getX()), tenth(player.getY()), tenth(player.getZ()), Math.round(player.getYRot()));
        try {
            StoryConfigManager.place(fightId, place);
        } catch (IOException ex) {
            return fail(ctx, "Could not write " + StoryConfig.FILE_NAME + ": " + ex.getMessage());
        }
        return reply(ctx, place == null ? fightId + " now stands in front of whoever starts it."
                : fightId + " now stands at " + place.x() + " " + place.y() + " " + place.z() + " in " + place.dimension() + ".");
    }

    private static int reload(CommandContext<CommandSourceStack> ctx) {
        try {
            StoryConfigManager.load();
        } catch (RuntimeException ex) {
            return fail(ctx, ex.getMessage() + " (the settings from before still count)");
        }
        return reply(ctx, StoryConfig.FILE_NAME + " loaded.");
    }

    private static double tenth(double value) { return Math.round(value * 10.0) / 10.0; }

    private static int reply(CommandContext<CommandSourceStack> ctx, String text) {
        ctx.getSource().sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static int fail(CommandContext<CommandSourceStack> ctx, String text) {
        ctx.getSource().sendFailure(Component.literal(text));
        return 0;
    }
}
