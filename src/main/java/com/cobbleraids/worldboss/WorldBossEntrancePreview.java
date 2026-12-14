package com.cobbleraids.worldboss;

import com.cobblemon.mod.common.Cobblemon;
import com.cobbleraids.RaidLog;
import com.cobbleraids.visual.protocol.EntranceStoryPayload;
import com.cobbleraids.visual.protocol.VisualProtocol;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Operator-only Giratina/v10 rehearsal. Presentation never moves or changes a player. */
final class WorldBossEntrancePreview {
    private record Playback(ServerPlayer viewer, UUID scene, UUID event, long began,
                            double x, double y, double z, String dimension, WorldBossCinematicIdentity identity) {}
    private static final Map<UUID, Playback> PLAYING = new HashMap<>();
    private static long sequence;
    private static final Map<UUID,String> sentLines=new HashMap<>();
    private WorldBossEntrancePreview() {}

    static void register() {
        WorldBossCinematicVoiceBridge.register();
        VisualProtocol.once("entrance-preview-v3", () -> PayloadTypeRegistry.playS2C()
                .register(EntranceStoryPayload.TYPE, EntranceStoryPayload.CODEC));
    }
    static String start(ServerPlayer player) { return start(List.of(player)); }
    static boolean playing(ServerPlayer player) { return PLAYING.containsKey(player.getUUID()); }
    static String startTogether(ServerPlayer first, ServerPlayer second) {
        if (first == second) return "Choose a second viewer for the paired entrance rehearsal.";
        return start(List.of(first, second));
    }
    private static String readiness(WorldBossState state) {
        if (state == null || !DistortionVeilPrototype.enabled(state) || !state.active() || !state.arena()
                || state.isQuarantined() || state.closeReason() != null || state.clock() == null
                || state.clock().phase() != WorldBossClock.Phase.PREPARING
                || !"cobbleraids:giratina".equals(state.definitionId()))
            return "Entrance presentation requires isolated Giratina TEST preparation.";
        return null;
    }
    private static String viewerProblem(ServerPlayer player, WorldBossState state, boolean directed) {
        if (!player.level().dimension().location().toString().equals(state.dimension()) || !player.isAlive())
            return "Stand in the TEST arena to view this entrance.";
        if (directed && (player.isSpectator() || player.isPassenger()
                || Cobblemon.INSTANCE.getBattleRegistry().getBattleByParticipatingPlayer(player) != null))
            return "Leave the battle and stand at the TEST arena entrance in your normal game mode.";
        if (Math.hypot(player.getX() - state.x(), player.getZ() - state.z() - 68) > 8
                || Math.abs(player.getY() - state.y()) > 2)
            return "Stand within eight blocks of the TEST arena's processional entrance for this rehearsal.";
        if (!ServerPlayNetworking.canSend(player,EntranceStoryPayload.TYPE))
            return "The entrance prototype requires the updated optional visual companion.";
        if (PLAYING.containsKey(player.getUUID()))
            return "This entrance is already playing; use scene skip to dismiss it.";
        return null;
    }
    static String story(ServerPlayer player,String name,long awakening) {
        try {return start(List.of(player),WorldBossCinematicIdentity.rehearsal(name,awakening,WorldBossSceneScript.Kind.ENTRANCE));}
        catch(IllegalArgumentException invalid) {return invalid.getMessage();}
    }
    private static String start(List<ServerPlayer> viewers) {return start(viewers,null);}
    private static String start(List<ServerPlayer> viewers,WorldBossCinematicIdentity identity) {
        var state = WorldBossService.collectionState();
        String problem = readiness(state);
        if (problem != null) return problem;
        if (state.clock().phaseRemainingMillis() < 15000)
            return "At least fifteen seconds of TEST preparation must remain.";
        for (var player : viewers) {
            problem = viewerProblem(player, state, true);
            if (problem != null) return problem;
        }
        if(identity==null)identity=WorldBossCinematicIdentity.resolve(state.bossId(),state.definitionId(),state.testMode(),state.campaign(),state.scenesView(),WorldBossSceneScript.Kind.ENTRANCE);
        UUID scene = UUID.randomUUID();
        long began = System.nanoTime();
        for (var player : viewers) {
            var playback = new Playback(player, scene, state.bossId(), began,
                    state.x(), state.y(), state.z(), state.dimension(),identity);
            PLAYING.put(player.getUUID(), playback);
            send(playback, 0, true);
        }
        return null;
    }
    static String follow(ServerPlayer source, ServerPlayer viewer) {
        var state = WorldBossService.collectionState();
        String problem = readiness(state);
        if (problem != null) return problem;
        var origin = PLAYING.get(source.getUUID());
        if (origin == null || origin.viewer() != source || !origin.event().equals(state.bossId()))
            return "There is no current entrance rehearsal to follow.";
        long elapsed = (System.nanoTime() - origin.began()) / 1_000_000;
        if (elapsed < 0 || elapsed >= 14000) return "That entrance rehearsal has ended.";
        problem = viewerProblem(viewer, state, false);
        if (problem != null) return problem;
        var playback = new Playback(viewer, origin.scene(), origin.event(), origin.began(),
                origin.x(), origin.y(), origin.z(), origin.dimension(),origin.identity());
        PLAYING.put(viewer.getUUID(), playback);
        send(playback, (int) elapsed, true);
        return null;
    }
    static void tick(MinecraftServer server) {
        if (PLAYING.isEmpty()) return;
        var state = WorldBossService.collectionState();
        long now = System.nanoTime();
        for (var playback : List.copyOf(PLAYING.values())) {
            long elapsed = (now - playback.began()) / 1_000_000;
            boolean valid = readiness(state) == null && state.bossId().equals(playback.event())
                    && server.getPlayerList().getPlayer(playback.viewer().getUUID()) == playback.viewer()
                    && !playback.viewer().hasDisconnected() && playback.viewer().isAlive()
                    && playback.viewer().level().dimension().location().toString().equals(playback.dimension());
            if (!valid || elapsed < 0 || elapsed >= 14000) { stop(playback.viewer()); continue; }
            // Camera handoff is local. Moving, mounting or battling does not end the world's score.
            if (server.overworld().getGameTime() % 10 == 0 || !playback.identity().line((int)elapsed).equals(sentLines.get(playback.viewer().getUUID()))) send(playback, (int) elapsed, true);
        }
    }
    static void clear() {
        for (var playback : List.copyOf(PLAYING.values())) stop(playback.viewer());
    }
    static void stop(ServerPlayer player) {
        var playback = PLAYING.remove(player.getUUID());
        sentLines.remove(player.getUUID());
        if (playback != null) send(playback, 14000, false);
    }
    private static void send(Playback playback, int elapsed, boolean active) {
        try {
            var state = WorldBossService.collectionState();
            boolean subtitles = state != null && state.benefitsView()
                    .sceneOptions(playback.viewer().getUUID()).subtitles();
            if (!playback.viewer().hasDisconnected()
                    && ServerPlayNetworking.canSend(playback.viewer(), EntranceStoryPayload.TYPE)) {
                ServerPlayNetworking.send(playback.viewer(), new EntranceStoryPayload(++sequence,
                        playback.scene(), playback.event(), playback.dimension(), playback.x(),
                        playback.y(), playback.z(), elapsed, active, subtitles,playback.identity().displayName(),playback.identity().line(elapsed)));
                if(active)sentLines.put(playback.viewer().getUUID(),playback.identity().line(elapsed));
                WorldBossCinematicVoiceBridge.send(playback.viewer(),playback.scene(),playback.event(),playback.dimension(),playback.identity(),elapsed,active,state);
            }
        } catch (RuntimeException failure) {
            PLAYING.remove(playback.viewer().getUUID());
            sentLines.remove(playback.viewer().getUUID());
            RaidLog.warn("World Boss entrance preview unavailable: {}", failure.toString());
        }
    }
}
