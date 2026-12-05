package com.cobbleraids.stats;

import com.cobbleraids.api.worldboss.WorldBossListener;
import com.cobbleraids.fault.RaidFaultBarrier;
import com.cobbleraids.raid.RaidRegistry;
import com.cobbleraids.raid.RaidSession;
import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.battles.BattleFaintedEvent;
import com.cobblemon.mod.common.api.events.battles.BattleVictoryEvent;
import com.cobblemon.mod.common.api.events.battles.instruction.MegaEvolutionEvent;
import com.cobblemon.mod.common.api.events.battles.instruction.TerastallizationEvent;
import com.cobblemon.mod.common.api.events.battles.instruction.ZMoveUsedEvent;
import com.cobblemon.mod.common.battles.actor.PlayerBattleActor;
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.Commands;
import net.minecraft.resources.ResourceLocation;

/**
 * Wires {@link RaidStatsLog} into the server: opens it at start and closes it after the world stops (so raids ended by
 * the shutdown are recorded), adds {@code /cobbleraids devstats}, listens to World Bosses, and reads Cobblemon's battle
 * events for raid battles only. A battle counts when it belongs to an ordinary raid, a duel raid's copy, or a World
 * Boss duel; another mod's owned encounter (a tower boss floor) is that mod's to record.
 */
public final class RaidStatsHooks {

    private static final ResourceLocation DUEL = ResourceLocation.fromNamespaceAndPath("cobbleraids", "duel_raid");
    private static final ResourceLocation WORLD_BOSS = ResourceLocation.fromNamespaceAndPath("cobbleraids", "world_boss");
    private static boolean installed;

    private RaidStatsHooks() {}

    public static synchronized void install() {
        if (installed) return;
        installed = true;
        ServerLifecycleEvents.SERVER_STARTING.register(server -> RaidFaultBarrier.guard("startup:dev-stats", () -> RaidStatsLog.open(server)));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> RaidFaultBarrier.guard("shutdown:dev-stats", RaidStatsLog::close));
        // Its own requirement on its own node: the shared root's is lost when it merges (see RaidAdminCommand).
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) ->
                dispatcher.register(Commands.literal("cobbleraids").then(StatsCommand.node(RaidStatsLog::sink))));
        com.cobbleraids.worldboss.WorldBossService.addListener(new WorldBossListener() {
            @Override
            public void onDefeated(UUID bossId, String definitionId, Map<UUID, Float> damage, float totalDamage) {
                RaidFaultBarrier.guard("dev-stats:world-boss", () -> RaidStatsLog.worldBossEnded(definitionId, true, damage, totalDamage));
            }

            @Override
            public void onEnded(UUID bossId, String definitionId, Map<UUID, Float> damage, float totalDamage) {
                RaidFaultBarrier.guard("dev-stats:world-boss", () -> RaidStatsLog.worldBossEnded(definitionId, false, damage, totalDamage));
            }
        });
        // HIGHEST: the raid's own victory handler finalizes the raid at once and removes the battle from RaidRegistry, so a later
        // handler no longer sees a raid battle and every battle's turns went unrecorded. Read it first, while the raid is still registered.
        CobblemonEvents.BATTLE_VICTORY.subscribe(Priority.HIGHEST, RaidStatsHooks::onVictory);
        CobblemonEvents.BATTLE_FAINTED.subscribe(RaidStatsHooks::onFainted);
        CobblemonEvents.MEGA_EVOLUTION.subscribe(RaidStatsHooks::onMega);
        CobblemonEvents.TERASTALLIZATION.subscribe(RaidStatsHooks::onTera);
        CobblemonEvents.ZPOWER_USED.subscribe(RaidStatsHooks::onZMove);
    }

    /** Whether this battle is one raid stats count (see the class comment). */
    static boolean isRaidBattle(PokemonBattle battle) {
        RaidSession raid = RaidRegistry.get(battle);
        if (raid == null) return false;
        if (!raid.isOwned()) return true;
        ResourceLocation owner = raid.getOwnership().owner();
        return DUEL.equals(owner) || WORLD_BOSS.equals(owner);
    }

    private static List<UUID> players(Iterable<BattleActor> actors) {
        List<UUID> out = new ArrayList<>();
        for (BattleActor actor : actors) if (actor instanceof PlayerBattleActor) actor.getPlayerUUIDs().forEach(out::add);
        return out;
    }

    /** The player behind a battle Pokemon, or null for the boss's side. */
    private static UUID owner(BattlePokemon pokemon) {
        if (pokemon == null || !(pokemon.getActor() instanceof PlayerBattleActor actor)) return null;
        return actor.getUuid();
    }

    private static String species(BattlePokemon pokemon) {
        try {
            return pokemon.getOriginalPokemon().getSpecies().getResourceIdentifier().getPath();
        } catch (RuntimeException ex) {
            return "unknown";
        }
    }

    // Cobblemon calls these from its battle loop; nothing may escape back into it.
    private static void onVictory(BattleVictoryEvent event) {
        RaidFaultBarrier.guard("dev-stats:battle-victory", () -> {
            PokemonBattle battle = event.getBattle();
            if (!isRaidBattle(battle)) return;
            int turns = battle.getTurn();
            RaidStatsLog.battleTurns(players(event.getWinners()), turns, true);
            RaidStatsLog.battleTurns(players(event.getLosers()), turns, false);
        });
    }

    private static void onFainted(BattleFaintedEvent event) {
        RaidFaultBarrier.guard("dev-stats:battle-fainted", () -> {
            if (!isRaidBattle(event.getBattle())) return;
            UUID player = owner(event.getKilled());
            if (player != null) RaidStatsLog.ownFainted(player, species(event.getKilled()));
        });
    }

    private static void onMega(MegaEvolutionEvent event) {
        mechanic(event.getBattle(), event.getPokemon(), "mega");
    }

    private static void onTera(TerastallizationEvent event) {
        mechanic(event.getBattle(), event.getPokemon(), "tera");
    }

    private static void onZMove(ZMoveUsedEvent event) {
        mechanic(event.getBattle(), event.getPokemon(), "zmove");
    }

    private static void mechanic(PokemonBattle battle, BattlePokemon pokemon, String what) {
        RaidFaultBarrier.guard("dev-stats:battle-" + what, () -> {
            if (!isRaidBattle(battle)) return;
            UUID player = owner(pokemon);
            if (player != null) RaidStatsLog.battleMechanic(player, what, species(pokemon));
        });
    }
}
