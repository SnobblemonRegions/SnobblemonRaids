package com.cobbleraids.voicepackprobe;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Opt-in presentation-only bound-receipt fixture. It never changes a ledger or campaign. */
final class PinnedSceneProbe {
    private static final String ROOT = "com.cobbleraids.worldboss.";
    private PinnedSceneProbe() {}
    private static Class<?> type(String name) throws ClassNotFoundException { return Class.forName(ROOT + name); }
    private static Object value(Object owner, String name) throws ReflectiveOperationException {
        Method method = owner.getClass().getDeclaredMethod(name); method.setAccessible(true); return method.invoke(owner);
    }
    private static Method method(Class<?> owner, String name, Class<?>... args) throws ReflectiveOperationException {
        Method method = owner.getDeclaredMethod(name, args); method.setAccessible(true); return method;
    }
    private static Object construct(Class<?> owner, Class<?>[] signature, Object... args) throws ReflectiveOperationException {
        Constructor<?> constructor = owner.getDeclaredConstructor(signature); constructor.setAccessible(true); return constructor.newInstance(args);
    }
    private static Map<?, ?> map(Class<?> owner, String name) throws ReflectiveOperationException {
        Field field = owner.getDeclaredField(name); field.setAccessible(true); return (Map<?, ?>) field.get(null);
    }
    private static Object prepared(MinecraftServer server, ServerPlayer first, ServerPlayer second) throws ReflectiveOperationException {
        if (!Boolean.getBoolean("cobbleraids.voicePackProbe") || !"127.0.0.1".equals(server.getLocalIp()) || server.getPort() != 25741 || first == second)
            throw new IllegalStateException("Owned paired loopback rehearsal required");
        Object state = method(type("WorldBossService"), "collectionState").invoke(null);
        if (state == null || !Boolean.TRUE.equals(value(state, "testMode")) || !Boolean.TRUE.equals(value(state, "active"))
                || !Boolean.TRUE.equals(value(state, "arena")) || Boolean.TRUE.equals(value(state, "isQuarantined"))
                || !"cobbleraids:giratina".equals(value(state, "definitionId")) || !"PREPARING".equals(value(value(state, "clock"), "phase").toString()))
            throw new IllegalStateException("Giratina TEST preparation required");
        String dimension = (String) value(state, "dimension");
        for (ServerPlayer viewer : new ServerPlayer[]{first, second})
            if (!viewer.isAlive() || viewer.hasDisconnected() || !viewer.level().dimension().location().toString().equals(dimension))
                throw new IllegalStateException("Connected arena viewers required");
        return state;
    }
    static String duel(MinecraftServer server, ServerPlayer first, ServerPlayer second) throws ReflectiveOperationException {
        prepared(server, first, second);
        Class<?> registry = Class.forName("com.cobblemon.mod.common.battles.BattleRegistry");
        Method current = registry.getMethod("getBattleByParticipatingPlayer", ServerPlayer.class);
        if (current.invoke(null, first) != null || current.invoke(null, second) != null)
            throw new IllegalStateException("Both fixture viewers must be free of battle");
        Class<?> builder = Class.forName("com.cobblemon.mod.common.battles.BattleBuilder"), format = Class.forName("com.cobblemon.mod.common.battles.BattleFormat");
        Object companion = format.getField("Companion").get(null);
        Object singles = companion.getClass().getMethod("getGEN_9_SINGLES").invoke(companion);
        // Native defaults validate parties/busy actors. Clone and heal the battle teams only.
        builder.getMethod("pvp1v1", ServerPlayer.class, ServerPlayer.class, UUID.class, UUID.class, format, boolean.class, boolean.class)
                .invoke(builder.getField("INSTANCE").get(null), first, second, null, null, singles, true, true);
        Object battle = current.invoke(null, first);
        if (battle == null || battle != current.invoke(null, second)) throw new IllegalStateException("Native paired battle did not start");
        return "PINNED_VOICE_QA_DUEL " + battle.getClass().getMethod("getBattleId").invoke(battle);
    }
    @SuppressWarnings("unchecked")
    static String start(MinecraftServer server, ServerPlayer first, ServerPlayer second) throws ReflectiveOperationException {
        Object state = prepared(server, first, second);
        String dimension = (String) value(state, "dimension");
        Class<?> kindType = type("WorldBossSceneScript$Kind"), scriptType = type("WorldBossSceneScript");
        Object kind = java.util.Arrays.stream(kindType.getEnumConstants()).filter(x -> x.toString().equals("ENTRANCE")).findFirst().orElseThrow();
        Object script = method(scriptType, "select", String.class, long.class, kindType).invoke(null, "cobbleraids:giratina", 1L, kind);
        Object recording = method(type("WorldBossVoicePack"), "recording", scriptType).invoke(null, script);
        if (recording == null) throw new IllegalStateException("Registered performance required");
        String hash = (String) value(recording, "sha256");
        if (!Boolean.TRUE.equals(method(type("WorldBossVoicePack"), "compatible", recording.getClass(), scriptType, String.class).invoke(null, recording, script, hash)))
            throw new IllegalStateException("Exact recording pin required");
        UUID event = (UUID) value(state, "bossId"), cue = UUID.randomUUID();
        Class<?> keyType = type("WorldBossSceneLedger$Key"), receiptType = type("WorldBossSceneLedger$Receipt"), identityType = type("WorldBossCinematicIdentity");
        Object key = construct(keyType, new Class<?>[]{UUID.class, kindType}, event, kind);
        Object receipt = construct(receiptType, new Class<?>[]{keyType, UUID.class, String.class, long.class, long.class, String.class, double.class, double.class, double.class, double.class, scriptType, String.class},
                key, new UUID(0, 1), "Pinned QA Giratina", 1L, System.currentTimeMillis(), dimension, value(state, "x"), value(state, "y"), value(state, "z"), value(state, "sceneRadius"), script, hash);
        Object identity = construct(identityType, new Class<?>[]{String.class, long.class, scriptType, String.class}, "Pinned QA Giratina I", 1L, script, hash);
        if (!Boolean.FALSE.equals(value(identity, "visualVoiceAllowed"))) throw new IllegalStateException("Unpinned adapter must stay disabled");
        Object ledger = value(state, "scenesView"); Map<?, ?> receipts = (Map<?, ?>) value(ledger, "receipts"); int ledgerSize = receipts.size();
        Class<?> scenes = type("WorldBossScenes"), entrance = type("WorldBossEntrancePreview"), playback = type("WorldBossEntrancePreview$Playback");
        Method start = method(scenes, "start", ServerPlayer.class, receiptType, boolean.class), send = method(entrance, "send", playback, int.class, boolean.class);
        long began = System.nanoTime();
        for (ServerPlayer viewer : new ServerPlayer[]{first, second}) {
            start.invoke(null, viewer, receipt, false);
            Object audio = map(scenes, "playing").get(viewer.getUUID());
            if (audio == null) throw new IllegalStateException("Native scene did not start");
            Field voice = audio.getClass().getDeclaredField("voice"); voice.setAccessible(true);
            if (!value(recording, "soundId").equals(String.valueOf(voice.get(audio)))) throw new IllegalStateException("Registered legacy route required");
            Object frame = construct(playback, new Class<?>[]{ServerPlayer.class, UUID.class, UUID.class, long.class, double.class, double.class, double.class, String.class, identityType},
                    viewer, cue, event, began, value(state, "x"), value(state, "y"), value(state, "z"), dimension, identity);
            ((Map<UUID, Object>) map(entrance, "PLAYING")).put(viewer.getUUID(), frame); send.invoke(null, frame, 0, true);
        }
        if (receipts.size() != ledgerSize) throw new IllegalStateException("Fixture must not write scene history");
        return "PINNED_VOICE_QA_STARTED " + cue + " " + value(script, "id") + " " + hash + " ledger=" + ledgerSize;
    }
}
