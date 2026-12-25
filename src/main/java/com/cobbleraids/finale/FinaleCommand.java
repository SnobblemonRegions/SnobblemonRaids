package com.cobbleraids.finale;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** {@code /cobbleraids finale join|leave} for players, and {@code status} for staff. The show itself is AscensionLib's {@code /season finale}. */
public final class FinaleCommand {
    private static final int ADMIN_PERMISSION_LEVEL = 2;

    private FinaleCommand() {}

    public static void build(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("cobbleraids").then(Commands.literal("finale")
                .then(Commands.literal("join").executes(FinaleCommand::join))
                .then(Commands.literal("leave").executes(FinaleCommand::leave))
                .then(Commands.literal("status").requires(source -> source.hasPermission(ADMIN_PERMISSION_LEVEL)).executes(ctx -> {
                    for (String line : FinaleFights.status()) ctx.getSource().sendSuccess(() -> Component.literal(line), false);
                    return 1;
                }))));
    }

    private static int join(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        String problem = FinaleFights.join(player);
        if (problem == null) return 1;
        player.sendSystemMessage(Component.literal(problem).withStyle(ChatFormatting.RED));
        return 0;
    }

    private static int leave(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        boolean was = FinaleFights.leave(player);
        player.sendSystemMessage(Component.literal(was ? "You are out of the line. You can still bring sparks to a lamp."
                : "You were not in line for a battle.").withStyle(ChatFormatting.YELLOW));
        return was ? 1 : 0;
    }
}
