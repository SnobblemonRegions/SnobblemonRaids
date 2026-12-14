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
    private static Object owned(MinecraftServer server) throws ReflectiveOperationException {
        if (!Boolean.getBoolean("cobbleraids.voicePackProbe") || !"127.0.0.1".equals(server.getLocalIp()) || server.getPort() != 25741)
            throw new IllegalStateException("Owned loopback rehearsal required");
        return method(type("WorldBossService"), "collectionState").invoke(null);
    }
    private static Object nativeValue(Object owner, String name) throws ReflectiveOperationException {
        return owner.getClass().getMethod(name).invoke(owner);
    }
    private static Object nativeBattle(ServerPlayer viewer) throws ReflectiveOperationException {
        return Class.forName("com.cobblemon.mod.common.battles.BattleRegistry").getMethod("getBattleByParticipatingPlayer", ServerPlayer.class).invoke(null, viewer);
    }
    private static Object actor(Object battle, ServerPlayer viewer) throws ReflectiveOperationException {
        for (Object candidate : (Iterable<?>) nativeValue(battle, "getActors"))
            for (Object id : (Iterable<?>) nativeValue(candidate, "getPlayerUUIDs")) if (viewer.getUUID().equals(id)) return candidate;
        throw new IllegalStateException("Native player actor required");
    }
    static String snapshot(MinecraftServer server) throws ReflectiveOperationException {
        Object state = owned(server);
        if (state == null) throw new IllegalStateException("Readable fixture state required");
        var data = new java.util.LinkedHashMap<String, Object>();
        for (String name : new String[]{"active", "testMode", "bossId", "closeReason"}) data.put(name, value(state, name));
        Object pool = value(state, "pool");
        if (pool != null) for (String name : new String[]{"max", "current", "contributions"}) data.put(name, value(pool, name));
        Object campaign = value(state, "campaign");
        for (String name : new String[]{"activeSeason", "dailyEnabled", "staged", "occurrences"}) data.put(name, value(campaign, name));
        Map<?, ?> receipts = (Map<?, ?>) value(value(state, "scenesView"), "receipts"); data.put("sceneCount", receipts.size());
        var hashes = new java.util.LinkedHashMap<String, Object>();
        for (var receipt : receipts.entrySet()) hashes.put(receipt.getKey().toString(), value(receipt.getValue(), "voiceHash"));
        data.put("receiptHashes", hashes);
        Field consumed = type("WorldBossScenes").getDeclaredField("consumed"); consumed.setAccessible(true);
        data.put("consumedReceiptCount", ((java.util.Set<?>) consumed.get(null)).size());
        data.put("playingCount", map(type("WorldBossScenes"), "playing").size());
        data.put("rewardPlan", value(state, "rewardPlan"));
        var rows = new java.util.ArrayList<Object>();
        for (var entry : map(type("WorldBossService"), "DUELS").entrySet()) {
            ServerPlayer viewer = server.getPlayerList().getPlayer((UUID) entry.getKey());
            var row = new java.util.LinkedHashMap<String, Object>(); row.put("player", entry.getKey()); row.put("encounter", value(entry.getValue(), "encounterId"));
            Object held = map(Class.forName("com.cobbleraids.encounter.EncounterService"), "ACTIVE").get(value(entry.getValue(), "encounterId"));
            if (held != null) {
                row.put("encounterStatus", nativeValue(held, "getStatus").toString());
                row.put("nativeEnded", nativeValue(nativeValue(held, "getBattle"), "getEnded"));
            }
            Object battle = viewer == null ? null : nativeBattle(viewer);
            if (battle != null) {
                row.put("battle", nativeValue(battle, "getBattleId")); Object actor = actor(battle, viewer);
                row.put("mustChoose", nativeValue(actor, "getMustChoose"));
                Object request = nativeValue(actor, "getRequest"); var moves = new java.util.ArrayList<String>();
                if (request != null) {
                    Object active = nativeValue(request, "getActive");
                    if (active instanceof java.util.List<?> slots && !slots.isEmpty() && slots.getFirst() != null)
                        for (Object move : (Iterable<?>) nativeValue(slots.getFirst(), "getMoves")) moves.add((String) nativeValue(move, "getId"));
                }
                row.put("moves", moves);
            }
            rows.add(row);
        }
        data.put("duels", rows); return "VOICE_QA_STATE " + new com.google.gson.Gson().toJson(data);
    }
    static String move(MinecraftServer server, ServerPlayer viewer, String move) throws ReflectiveOperationException {
        Object state = owned(server);
        if (state == null || !Boolean.TRUE.equals(value(state, "active")) || !Boolean.TRUE.equals(value(state, "testMode")))
            throw new IllegalStateException("Active TEST World Boss required");
        Object binding = method(type("WorldBossService"), "battlePresentation", ServerPlayer.class).invoke(null, viewer);
        Object battle = nativeBattle(viewer);
        if (binding == null || battle == null || !value(binding, "battle").equals(nativeValue(battle, "getBattleId")))
            throw new IllegalStateException("Exact owned World Boss battle required");
        Object actor = actor(battle, viewer);
        if (!Boolean.TRUE.equals(nativeValue(actor, "getMustChoose"))) throw new IllegalStateException("A native move request is required");
        Object response = Class.forName("com.cobblemon.mod.common.battles.MoveActionResponse").getConstructor(String.class, String.class, String.class).newInstance(move, null, null);
        actor.getClass().getMethod("setActionResponses", java.util.List.class).invoke(actor, java.util.List.of(response));
        return "VOICE_QA_MOVE " + nativeValue(battle, "getBattleId") + " " + move;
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
    static String dispatchFixture(MinecraftServer server, ServerPlayer first, ServerPlayer second) throws ReflectiveOperationException {
        Object state = prepared(server, first, second), oldCampaign = value(state, "campaign");
        Object season = value(oldCampaign, "staged");
        if (season == null || !((String) value(season, "id")).startsWith("qa-") || value(oldCampaign, "activeSeason") != null
                || !((Map<?, ?>) value(oldCampaign, "occurrences")).isEmpty() || nativeBattle(first) != null || nativeBattle(second) != null)
            throw new IllegalStateException("Fresh staged qa- season and free TEST viewers required");
        // Fixture context only: native activation/preflight is never bypassed or reported accepted.
        Class<?> campaignType = type("WorldBossCampaign"), eventType = type("WorldBossCampaign$Occurrence"), statusType = type("WorldBossCampaign$Status");
        Class<?> schedule = type("WorldBossSchedule"), slotType = type("WorldBossSchedule$Occurrence");
        Object slot = method(schedule, "next", java.time.Instant.class).invoke(null, java.time.Instant.now());
        var combat = (java.time.Instant) value(slot, "combatAt"); var entrance = (java.time.Instant) value(slot, "entranceAt");
        String id = (String) value(season, "id"), key = (String) method(campaignType, "key", String.class, slotType).invoke(null, id, slot);
        Object preparing = java.util.Arrays.stream(statusType.getEnumConstants()).filter(x -> x.toString().equals("PREPARING")).findFirst().orElseThrow();
        Object event = construct(eventType, new Class<?>[]{String.class, String.class, UUID.class, String.class, String.class, long.class, long.class, int.class, UUID.class, statusType, int.class, String.class},
                key, id, value(season, "characterId"), value(season, "name"), value(season, "definition"), 1L, combat.toEpochMilli(), combat.atZone(java.time.ZoneId.of("America/New_York")).getOffset().getTotalSeconds(), value(state, "bossId"), preparing, 8, "");
        Object campaign = construct(campaignType, new Class<?>[]{Map.class, season.getClass(), String.class, boolean.class, long.class, long.class, Map.class},
                Map.of(id, season), null, id, false, 0L, System.currentTimeMillis(), Map.of(key, event));
        Class<?> kindType = type("WorldBossSceneScript$Kind"), ledgerType = type("WorldBossSceneLedger");
        Object kind = java.util.Arrays.stream(kindType.getEnumConstants()).filter(x -> x.toString().equals("ENTRANCE")).findFirst().orElseThrow();
        Object ledger = method(ledgerType, "record", eventType, kindType, long.class, String.class, double.class, double.class, double.class, double.class).invoke(value(state, "scenesView"), event, kind, entrance.toEpochMilli(), value(state, "dimension"), value(state, "x"), value(state, "y"), value(state, "z"), value(state, "sceneRadius"));
        method(ledgerType, "validate", campaignType).invoke(ledger, campaign);
        method(state.getClass(), "campaign", campaignType).invoke(state, campaign); method(state.getClass(), "scenes", ledgerType).invoke(state, ledger);
        if (!Boolean.TRUE.equals(method(type("WorldBossService"), "flushCampaign", MinecraftServer.class).invoke(null, server)))
            throw new IllegalStateException("Fixture journal commit failed; discard this disposable rig");
        Class<?> keyType = type("WorldBossSceneLedger$Key"), scenes = type("WorldBossScenes");
        Object receiptKey = construct(keyType, new Class<?>[]{UUID.class, kindType}, value(state, "bossId"), kind);
        Method dispatch = method(scenes, "dispatch", MinecraftServer.class, keyType); dispatch.invoke(null, server, receiptKey);
        Object firstPlayback = map(scenes, "playing").get(first.getUUID()), secondPlayback = map(scenes, "playing").get(second.getUUID());
        if (firstPlayback == null || secondPlayback == null) throw new IllegalStateException("Both journalled scene viewers required");
        dispatch.invoke(null, server, receiptKey);
        if (map(scenes, "playing").get(first.getUUID()) != firstPlayback || map(scenes, "playing").get(second.getUUID()) != secondPlayback)
            throw new IllegalStateException("Duplicate dispatch restarted a viewer");
        Object receipt = ((Map<?, ?>) value(ledger, "receipts")).get(receiptKey);
        String hash = (String) value(receipt, "voiceHash"); if (hash.isEmpty()) throw new IllegalStateException("Pinned private recording required");
        return "VOICE_QA_DISPATCH " + new com.google.gson.Gson().toJson(Map.of("key", key, "hash", hash, "duplicateSuppressed", true, "testMode", value(state, "testMode")));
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
