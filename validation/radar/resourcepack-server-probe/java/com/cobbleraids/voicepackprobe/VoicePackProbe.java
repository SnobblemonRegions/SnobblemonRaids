package com.cobbleraids.voicepackprobe;

import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ClientboundResourcePackPopPacket;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;

/** Optional native packet fixture; never included in either shipping mod. */
public final class VoicePackProbe implements ModInitializer {
    private final Map<UUID, UUID> owned = new HashMap<>();
    @Override public void onInitialize() {
        if (!Boolean.getBoolean("cobbleraids.voicePackProbe")) return;
        CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> {
            var root = Commands.literal("voicepackqa").requires(source -> source.hasPermission(4) && source.getEntity() == null);
            for (String operation : new String[]{"offer", "pop"}) {
                root.then(Commands.literal(operation).then(Commands.argument("viewer", EntityArgument.player()).executes(ctx -> {
                    try {
                        var server = ctx.getSource().getServer();
                        if (!"127.0.0.1".equals(server.getLocalIp()) || server.getPort() != 25741) throw new IllegalStateException("Owned loopback rig required");
                        var file = Path.of(System.getProperty("cobbleraids.voicePackProbe.control"));
                        if (Files.size(file) > 4096) throw new IllegalStateException("Bounded control file required");
                        var request = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                        var id = UUID.fromString(request.get("id").getAsString());
                        var player = EntityArgument.getPlayer(ctx, "viewer");
                        if (operation.equals("offer")) {
                            var uri = URI.create(request.get("url").getAsString());
                            String hash = request.get("sha1").getAsString();
                            if (!"http".equals(uri.getScheme()) || !"127.0.0.1".equals(uri.getHost()) || uri.getPort() != 25743
                                    || uri.getUserInfo() != null || uri.getQuery() != null || uri.getFragment() != null
                                    || !uri.getPath().matches("/voice-qa/[0-9a-f-]{36}/voice\\.zip") || !hash.matches("[0-9a-f]{40}")) throw new IllegalStateException("Private bounded URL/hash required");
                            if (owned.size() >= 16 || owned.containsKey(id)) throw new IllegalStateException("Fresh bounded offer required");
                            player.connection.send(new ClientboundResourcePackPushPacket(id, uri.toString(), hash, false, Optional.of(Component.literal("PRIVATE WORLD BOSS VOICE TEST"))));
                            owned.put(id, player.getUUID());
                        } else {
                            if (!player.getUUID().equals(owned.get(id))) throw new IllegalStateException("Pack not owned by this viewer fixture");
                            player.connection.send(new ClientboundResourcePackPopPacket(Optional.of(id))); owned.remove(id);
                        }
                        ctx.getSource().sendSuccess(() -> Component.literal("QA pack " + operation + " " + id), false); return 1;
                    } catch (Exception failure) { ctx.getSource().sendFailure(Component.literal("QA pack fixture failed: " + failure.getClass().getSimpleName())); return 0; }
                })));
            }
            for (String operation : new String[]{"pinned", "duel", "dispatch-fixture"}) {
                root.then(Commands.literal(operation).then(Commands.argument("first", EntityArgument.player())
                        .then(Commands.argument("second", EntityArgument.player()).executes(ctx -> {
                            try {
                                var server = ctx.getSource().getServer();
                                var first = EntityArgument.getPlayer(ctx, "first"); var second = EntityArgument.getPlayer(ctx, "second");
                                String result = switch (operation) {
                                    case "pinned" -> PinnedSceneProbe.start(server, first, second);
                                    case "duel" -> PinnedSceneProbe.duel(server, first, second);
                                    default -> PinnedSceneProbe.dispatchFixture(server, first, second);
                                };
                                ctx.getSource().sendSuccess(() -> Component.literal(result), false); return 1;
                            } catch (ReflectiveOperationException | RuntimeException failure) {
                                ctx.getSource().sendFailure(Component.literal("Pinned scene fixture rejected: " + failure.getClass().getSimpleName())); return 0;
                            }
                        }))));
            }
            root.then(Commands.literal("state").executes(ctx -> {
                try { String result = PinnedSceneProbe.snapshot(ctx.getSource().getServer()); ctx.getSource().sendSuccess(() -> Component.literal(result), false); return 1; }
                catch (ReflectiveOperationException | RuntimeException failure) { ctx.getSource().sendFailure(Component.literal("QA state rejected: " + failure.getClass().getSimpleName())); return 0; }
            }));
            root.then(Commands.literal("move").then(Commands.argument("viewer", EntityArgument.player())
                    .then(Commands.argument("move", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(ctx -> {
                        try {
                            String result = PinnedSceneProbe.move(ctx.getSource().getServer(), EntityArgument.getPlayer(ctx, "viewer"), com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "move"));
                            ctx.getSource().sendSuccess(() -> Component.literal(result), false); return 1;
                        } catch (ReflectiveOperationException | RuntimeException failure) { ctx.getSource().sendFailure(Component.literal("QA move rejected: " + failure.getClass().getSimpleName())); return 0; }
                    }))));
            dispatcher.register(root);
        });
    }
}
