package com.cobbleraids.encounter;

import com.cobbleraids.RaidLog;
import com.cobbleraids.api.encounter.EncounterListener;
import com.cobbleraids.api.encounter.EncounterRequest;
import com.cobbleraids.api.encounter.EncounterResult;
import com.cobbleraids.api.encounter.LeaveReason;
import com.cobbleraids.api.encounter.StartResult;
import com.cobbleraids.config.RaidDefinition;
import com.cobbleraids.config.RaidDefinitionRegistry;
import com.cobbleraids.fault.RaidFaultBarrier;
import com.cobbleraids.lifecycle.RaidLifecycleCoordinator;
import com.cobbleraids.pokemon.PokemonLeveling;
import com.cobbleraids.presentation.RaidBossNameplate;
import com.cobbleraids.raid.RaidFactory;
import com.cobbleraids.raid.RaidScalingPolicy;
import com.cobbleraids.raid.RaidSession;
import com.cobbleraids.renown.RenownRequest;
import com.cobbleraids.spawn.RaidBossEntityMarker;
import com.cobbleraids.spawn.RaidBossSpawner;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * The implementation behind {@link com.cobbleraids.api.encounter.CobbleRaidsEncounters}.
 *
 * <p>An owned encounter is an ordinary raid session with an {@link RaidSession.Ownership} attached.
 * Everything that makes a raid work -- the shared pool, the boss AI, the Showdown patches, the
 * finalization guard -- is reused unchanged; the lifecycle coordinator consults the ownership's
 * policy at each side effect and calls back here at the points the owner is told about.
 */
public final class EncounterService {

    /** Active owned encounters by the caller's id. Removed when the listener is told the encounter ended. */
    private static final Map<UUID, RaidSession> ACTIVE = new ConcurrentHashMap<>();

    private EncounterService() {}

    public static StartResult start(EncounterRequest request, EncounterListener listener) {
        return start(request, listener, boss -> {});
    }

    /**
     * As {@link #start(EncounterRequest, EncounterListener)}, letting the caller shape the boss's Pokemon before its
     * level is applied and its battle built, which is the only point a change to its stats can still reach the fight.
     * Internal: a duel raid uses it to give each copy what the raid boss it stands for was given.
     */
    public static StartResult start(EncounterRequest request, EncounterListener listener,
                                    java.util.function.Consumer<PokemonEntity> prepareBoss) {
        return startPrepared(request,listener,prepareBoss,boss -> true);
    }

    /** Internal native placement gate after dimensions/level are known, before a battle exists. */
    public static StartResult startChecked(EncounterRequest request, EncounterListener listener, java.util.function.Predicate<PokemonEntity> placement) {
        return startPrepared(request,listener,boss -> {},placement);
    }

    private static StartResult startPrepared(EncounterRequest request, EncounterListener listener,
            java.util.function.Consumer<PokemonEntity> prepareBoss, java.util.function.Predicate<PokemonEntity> placement) {
        Objects.requireNonNull(request, "request");
        Objects.requireNonNull(listener, "listener");
        Objects.requireNonNull(placement, "placement");
        requireServerThread(request.level().getServer());

        UUID encounterId = request.encounterId();
        if (ACTIVE.containsKey(encounterId)) return refused("encounter " + encounterId + " is already active");
        RaidDefinition definition = RaidDefinitionRegistry.get(request.definitionId());
        if (definition == null) return refused("no raid definition " + request.definitionId() + " is loaded");
        if (request.players().size() > definition.recruitment().maxPlayers()) {
            return refused(definition.id() + " allows at most " + definition.recruitment().maxPlayers()
                    + " players, not " + request.players().size());
        }
        for (var player : request.players()) {
            if (player.hasDisconnected()) return refused(player.getGameProfile().getName() + " is not online");
        }

        // Spawning also refuses when the Showdown integration is not installed, with its own message.
        PokemonEntity boss;
        try {
            boss = RaidBossSpawner.spawnAt(request.level(), request.position(), definition, RenownRequest.NONE);
        } catch (RuntimeException ex) {
            RaidLog.error("Owned encounter {} for {} could not spawn its boss", encounterId, request.owner(), ex);
            return refused("the boss could not be spawned: " + describe(ex));
        }

        try {
            // Before anything can fail and before the battle exists, so the boss is never recruitable
            // even for an instant.
            RaidBossEntityMarker.markOwned(boss, request.owner());
            // Its own barrier: a boss that could not be dressed up still fights as its definition made it.
            RaidFaultBarrier.guard("encounter:prepare-boss", () -> prepareBoss.accept(boss));
            applyLevel(boss, definition, request.bossLevel());
            if (!placement.test(boss)) {
                if (!boss.isRemoved()) boss.discard();
                return refused("The battle space is no longer clear or does not fit this boss. Spread out and try again.");
            }
            long derivedHealth = request.maxHealth().isPresent()
                    ? request.maxHealth().getAsLong()
                    : RaidScalingPolicy.maxHealth(definition, request.players().size(), request.bossLevel());
            // Applied to whichever pool was arrived at, named or derived. An owner scaling a pool
            // wants a proportion of the fight they would otherwise have had, and that is true either
            // way -- and it is the only way to scale a derived pool at all, since the owner is never
            // told the number it worked out.
            long health = request.rules().applyHealth(derivedHealth);
            RaidSession session = RaidFactory.startFromWildBoss(request.players(), definition, boss, health,
                    new RaidSession.Ownership(encounterId, request.owner(), request.policy(),
                            request.rules(), listener));
            ACTIVE.put(encounterId, session);
            // The pool carries its own baseline when an owner scaled it, so "130% was applied" is
            // readable from the line rather than needing a second, unscaled run to compare against.
            routineLog(request.owner(), "Owned encounter {} started for {}: {} at level {}, {} player(s), pool {}{}{}",
                    encounterId, request.owner(), definition.id(), request.bossLevel(),
                    request.players().size(), health,
                    request.rules().healthPercent() == 100
                            ? "" : " (" + request.rules().healthPercent() + "% of " + derivedHealth + ")",
                    request.rules().restrictsAnything() ? " rules=" + describeRules(request.rules()) : "");
            return new StartResult.Started(encounterId);
        } catch (RuntimeException ex) {
            // A refusal leaves nothing behind. The factory throws before it registers a session, so
            // the boss is the only thing that exists at this point.
            if (!boss.isRemoved()) boss.discard();
            return refused(describe(ex));
        }
    }

    /** Keep per-player world-boss traces diagnostic without changing other owners' operational logs. */
    private static void routineLog(net.minecraft.resources.ResourceLocation owner, String message, Object... args) {
        if (com.cobbleraids.worldboss.WorldBossService.OWNER.equals(owner)) RaidLog.debug(message, args);
        else RaidLog.info(message, args);
    }

    /** A one-line summary of an owner's battle rules, for the start log (TDS #60). */
    private static String describeRules(com.cobbleraids.api.encounter.EncounterRules rules) {
        StringBuilder text = new StringBuilder();
        if (!rules.bannedMoves().isEmpty()) text.append("banned=").append(rules.bannedMoves()).append(' ');
        if (!rules.switchingAllowed()) text.append("no-switch ");
        if (!rules.itemsAllowed()) text.append("no-items ");
        rules.weather().ifPresent(id -> text.append("weather=").append(id).append(' '));
        rules.terrain().ifPresent(id -> text.append("terrain=").append(id).append(' '));
        return text.toString().trim();
    }

    public static boolean abort(UUID encounterId) {
        return abort(encounterId, com.cobbleraids.telemetry.RaidEndReason.ABORTED);
    }

    /** Ends an owned encounter early; {@code reason} is what its {@code raid_end} records (a duel copy out of time: TIMEOUT). */
    public static boolean abort(UUID encounterId, com.cobbleraids.telemetry.RaidEndReason reason) {
        RaidSession session = encounterId == null ? null : ACTIVE.get(encounterId);
        if (session == null) return false;
        requireServerThread(session.getBossEntity().getServer());
        RaidLifecycleCoordinator.abort(session, reason);
        return true;
    }

    public static boolean withdraw(UUID encounterId, ServerPlayer player) {
        RaidSession session = participantEncounter(encounterId, player);
        if (session == null) return false;
        if (session.isActiveParticipant(player.getUUID())) {
            RaidLifecycleCoordinator.withdrawPlayer(session, player);
        }
        return true;
    }

    public static boolean hasWithdrawnParticipant(UUID encounterId, ServerPlayer player) {
        RaidSession session = participantEncounter(encounterId, player);
        return session != null && !session.isActiveParticipant(player.getUUID());
    }

    private static RaidSession participantEncounter(UUID encounterId, ServerPlayer player) {
        RaidSession session = encounterId == null ? null : ACTIVE.get(encounterId);
        if (session == null || player == null) return null;
        requireServerThread(player.getServer());
        if (!session.getParticipants().contains(player.getUUID())
                || session.getStatus() != RaidSession.Status.ACTIVE
                || session.getBattle().getEnded()
                || com.cobblemon.mod.common.battles.BattleRegistry.getBattleByParticipatingPlayer(player)
                        != session.getBattle()) return null;
        return session;
    }

    /** Immutable presentation identity, only for an active participant in this exact owned encounter. */
    public static UUID activeBattleIdOf(UUID encounterId,ServerPlayer player) {
        var session=participantEncounter(encounterId,player);
        return session==null || !session.isActiveParticipant(player.getUUID()) ? null : session.getBattle().getBattleId();
    }

    /** The boss entity of an active owned encounter, or null. For the owner's presentation only (a size, a nameplate); never a handle to the battle. */
    public static PokemonEntity bossOf(UUID encounterId) {
        RaidSession session = encounterId == null ? null : ACTIVE.get(encounterId);
        return session == null ? null : session.getBossEntity();
    }

    /**
     * Whether the encounter's battle is still being fought. False once it has reached a terminal state,
     * even in the moment before its finalization removes it -- when {@link #abort} can no longer end it.
     */
    public static boolean isFighting(UUID encounterId) {
        RaidSession session = encounterId == null ? null : ACTIVE.get(encounterId);
        return session != null && session.getStatus() == RaidSession.Status.ACTIVE;
    }

    public static boolean isActive(UUID encounterId) {
        return encounterId != null && ACTIVE.containsKey(encounterId);
    }

    /**
     * Tells an owned encounter's owner that the boss lost {@code applied} health to {@code playerId}.
     * A no-op for an ordinary raid, for damage nobody dealt, and for a hit that took nothing.
     */
    public static void notifyDamage(RaidSession raid, UUID playerId, float applied) {
        notifyDamage(raid, playerId, applied, 0, 0);
    }

    public static void notifyDamage(RaidSession raid, UUID playerId, float applied, int turn, long sequence) {
        RaidSession.Ownership ownership = raid == null ? null : raid.getOwnership();
        if (ownership == null || playerId == null || !(applied > 0f)) return;
        RaidFaultBarrier.guard("encounter:listener-damage", () ->
                ownership.listener().onDamageAction(ownership.encounterId(), playerId, applied, turn, sequence));
    }

    /** Called by the lifecycle coordinator when a participant leaves an owned encounter. */
    public static void notifyLeft(RaidSession raid, UUID playerId, LeaveReason reason) {
        RaidSession.Ownership ownership = raid == null ? null : raid.getOwnership();
        if (ownership == null) return;
        RaidFaultBarrier.guard("encounter:listener-left", () ->
                ownership.listener().onParticipantLeft(ownership.encounterId(), playerId, reason));
    }

    /**
     * Called by the lifecycle coordinator as the last cleanup step of an owned encounter, after the
     * battle has ended and the boss has been removed.
     */
    public static void notifyEnded(RaidSession raid) {
        RaidSession.Ownership ownership = raid == null ? null : raid.getOwnership();
        if (ownership == null) return;
        ACTIVE.remove(ownership.encounterId(), raid);
        EncounterResult result = new EncounterResult(ownership.encounterId(),
                EncounterOutcomes.of(raid.getOutcome()), raid.getContributionSnapshot(),
                raid.getActiveParticipants(), raid.getElapsedCombatTicks());
        routineLog(ownership.owner(), "Owned encounter {} for {} ended: {}", ownership.encounterId(), ownership.owner(), result.outcome());
        RaidFaultBarrier.guard("encounter:listener-ended", () -> ownership.listener().onEnded(result));
    }

    /**
     * Removes the boss of an owned encounter that no longer exists, when its chunk loads.
     *
     * <p>The SERVER_STARTED sweep in RaidSpawnScheduler only sees entities already loaded, and entity
     * sections load asynchronously after the server reports ready. So a boss left behind by a crash
     * usually reaches the world here, after that sweep has run -- proven on a live server, where the
     * sweep alone let one survive a hard kill and restart.
     *
     * <p>Bound to ServerEntityEvents.ENTITY_LOAD, which fires for every entity entering every loaded
     * chunk, so the tests run cheapest first. A freshly spawned owned boss is never caught: the event
     * fires inside sendOut, before start() tags it as owned. A boss whose encounter is still running
     * -- a chunk unloaded and reloaded mid-fight -- is battling and indexed, and is left alone.
     */
    public static void onEntityLoaded(Entity entity, ServerLevel level) {
        if (!isOrphanedBoss(entity)) return;
        PokemonEntity pokemon = (PokemonEntity) entity;
        RaidLog.info("Removed the boss of an owned encounter that no longer exists ({} in {})",
                pokemon.getUUID(), level.dimension().location());
        com.cobbleraids.spawn.RaidDeferredDiscard.discardSoon(pokemon, level, EncounterService::isOrphanedBoss);
    }

    private static boolean isOrphanedBoss(Entity entity) {
        return entity instanceof PokemonEntity pokemon && RaidBossEntityMarker.isRaidBoss(pokemon)
                && RaidBossEntityMarker.isOwned(pokemon) && !pokemon.isBattling() && !ownsBoss(pokemon.getUUID());
    }

    private static boolean ownsBoss(UUID bossId) {
        for (RaidSession session : ACTIVE.values()) {
            if (session.getBossEntity() != null && bossId.equals(session.getBossEntity().getUUID())) return true;
        }
        return false;
    }

    /** Cleared with the other per-server statics; see CobbleRaids' SERVER_STOPPED block. */
    public static int onServerStopped() {
        int active = ACTIVE.size();
        ACTIVE.clear();
        return active;
    }

    /** The caller's level, applied as given. See {@link PokemonLeveling} for the health-reset ordering. */
    private static void applyLevel(PokemonEntity boss, RaidDefinition definition, int level) {
        Pokemon pokemon = boss.getPokemon();
        PokemonLeveling.applyLevel(pokemon, level);
        boss.setCustomName(RaidBossNameplate.of(definition.rarityTier(),
                pokemon.getSpecies().getTranslatedName(), null));
        boss.setCustomNameVisible(true);
    }

    private static void requireServerThread(MinecraftServer server) {
        if (server != null && !server.isSameThread()) {
            throw new IllegalStateException("CobbleRaidsEncounters must be called on the server thread, not "
                    + Thread.currentThread().getName());
        }
    }

    private static StartResult refused(String reason) {
        return new StartResult.Refused(reason);
    }

    private static String describe(RuntimeException ex) {
        return ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
    }
}
