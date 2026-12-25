package com.cobbleraids.finale;

import com.cobbleraids.RaidLog;
import com.cobbleraids.api.encounter.EncounterListener;
import com.cobbleraids.api.encounter.EncounterOutcome;
import com.cobbleraids.api.encounter.EncounterPolicy;
import com.cobbleraids.api.encounter.EncounterRequest;
import com.cobbleraids.api.encounter.EncounterResult;
import com.cobbleraids.api.encounter.EncounterRules;
import com.cobbleraids.api.encounter.LeaveReason;
import com.cobbleraids.api.encounter.StartResult;
import com.cobbleraids.config.RaidDefinition;
import com.cobbleraids.config.RaidDefinitionRegistry;
import com.cobbleraids.duel.RaidDuelService;
import com.cobbleraids.encounter.EncounterService;
import com.cobbleraids.fault.RaidFaultBarrier;
import com.cobbleraids.lobby.RaidLobbyManager;
import com.cobbleraids.raid.LevelCapHook;
import com.cobbleraids.raid.SeasonLink;
import com.cobbleraids.showdown.ShowdownIntegrationInstaller;
import com.cobbleraids.showdown.ShowdownWarmup;
import com.cobbleraids.story.StoryEntities;
import com.cobbleraids.worldboss.MeteorWeights;
import com.cobbleraids.worldboss.WorldBossConfigManager;
import com.cobbleraids.worldboss.WorldBossRules;
import com.cobbleraids.worldboss.WorldBossService;
import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.api.pokemon.stats.Stat;
import com.cobblemon.mod.common.api.pokemon.stats.Stats;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.net.messages.client.battle.BattleEndPacket;
import com.cobblemon.mod.common.pokemon.Pokemon;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * The battles of the season's finale: in each round up to {@link WorldBossRules#MAX_PLAYERS} people fight the star, each alone, at their own level
 * cap, and every hit is told to AscensionLib, which owns the show and its one bar. Whose turn it is, is {@link StarTurns}; when a round begins
 * and ends, is {@link RoundWatch}; this class only connects them to the game.
 *
 * <p>A battle costs nothing and pays nothing. It is fought on copies of the team (so no health, move points, held item or faint reaches the real
 * one), bag items are refused, and {@link EncounterPolicy#none} gives no loot, experience, catch or history. Everything is in memory: after a
 * restart the round begins again and people are asked again. Server thread only.
 */
public final class FinaleFights {

    /** Owns the copies. Owned, so one left by a crash is removed when its chunk loads (EncounterService). */
    public static final ResourceLocation OWNER = ResourceLocation.fromNamespaceAndPath("cobbleraids", "finale");
    /** A Minior, because it has a model (not every species has one). Named so that a wild raid of the species, should there be one, sorts before it. */
    private static final ResourceLocation STAR = ResourceLocation.fromNamespaceAndPath("cobbleraids", "star_finale_minior");
    /** AscensionLib's season counters count nothing from a fight that carries it; the finale has its own counting there. */
    private static final String NOT_COUNTED = "cobbleraids_story";
    private static final String NAME = "The Fallen Star";
    static final String JOIN = "/cobbleraids finale join";

    private static final int SECOND = 20;
    /** While a show runs it is asked for this often, so battles end within a quarter of a second of their round. */
    private static final int ASK_TICKS = 5;
    /** Throwaway battles in the simulator, one a second: when the doors open, half an hour early, and some more just before the rounds. */
    private static final int WARM_UPS_AT_DOORS = 3, WARM_UPS = 5;
    /** An opening that takes longer than this is told in the log, with where the time went. */
    private static final long SLOW_NANOS = 100_000_000L;

    private static final class Battle {
        final UUID player;
        final UUID encounter;
        final float weight;
        UUID copy;
        /** They pressed Run or used the leave command. */
        boolean left;
        EncounterOutcome outcome;

        Battle(UUID player, UUID encounter, float weight) {
            this.player = player;
            this.encounter = encounter;
            this.weight = weight;
        }
    }

    private static final RoundWatch WATCH = new RoundWatch();
    private static final StarTurns TURNS = new StarTurns(WorldBossRules.MAX_PLAYERS);
    private static final Map<UUID, Battle> BATTLES = new LinkedHashMap<>();
    private static final Map<UUID, Battle> BY_ENCOUNTER = new HashMap<>();
    /** Told to end, and not gone yet: asked again every second until they are. */
    private static final List<Battle> CLOSING = new ArrayList<>();
    /** Place holders whose star fell a moment before the bar did: they get another. */
    private static final Set<UUID> AGAIN = new HashSet<>();
    /** Whom the question was put to, before the rounds and in them. */
    private static final Set<UUID> ASKED_EARLY = new HashSet<>(), ASKED = new HashSet<>();
    private static long ticks;
    private static boolean complained;
    private static int warmed;

    private FinaleFights() {}

    // ---- for the rest of this mod, and for others by reflection ----

    /** Whether the finale's show runs, its opening doors included: no World Boss of any kind starts. */
    public static boolean showRunning() { return WATCH.show().running(); }

    /** Whether the show itself runs, so that nothing else is announced. */
    public static boolean quiet() { return WATCH.show().quiet(); }

    /**
     * Whether this player is in their finale battle or could start one now. SnobblemonServer reads it by reflection for its line "Battle!" or "Bring
     * sparks to a lamp!", so the signature is fixed.
     */
    public static boolean mayBattle(ServerPlayer player) {
        try {
            if (player == null || !WATCH.show().inRound()) return false;
            UUID id = player.getUUID();
            return TURNS.hasPlace(id) || !TURNS.isOut(id) && TURNS.taken() < WorldBossRules.MAX_PLAYERS && ready(player);
        } catch (RuntimeException ex) {
            RaidFaultBarrier.report("finale:may-battle", ex);
            return false;
        }
    }

    public static boolean isStar(PokemonEntity entity) {
        return com.cobbleraids.spawn.RaidBossEntityMarker.isOwnedBy(entity, OWNER);
    }

    /** The Run button of a finale battle: it may always be left. True when it was one. */
    public static boolean ran(ServerPlayer player) {
        Battle battle = BATTLES.get(player.getUUID());
        if (battle == null) return false;
        battle.left = true;   // ended by the next tick: this is inside a battle packet
        return true;
    }

    // ---- commands ----

    /** @return null when they are in line now, else why not */
    static String join(ServerPlayer player) {
        FinaleShow show = WATCH.show();
        if (!show.mayJoin()) return "There is no star to battle right now.";
        if (!FinaleHub.contains(player)) return "Come to the hub to battle the star.";
        UUID id = player.getUUID();
        if (FinaleTower.climbing(id)) return "You are in a tower run. Finish or leave it first to battle the star.";
        if (BATTLES.containsKey(id)) return "You are in your battle already.";
        boolean first = TURNS.join(id);
        if (!show.inRound()) {
            say(player, first ? "You are in! Your battle starts when the star dives." : "You are in already. Your battle starts when the star dives.");
        } else if (TURNS.isOut(id)) {
            say(player, show.round() < 3 ? "You battle again in the next round. Bring sparks to a lamp until then!" : "Bring sparks to a lamp!");
        } else if (TURNS.taken() >= WorldBossRules.MAX_PLAYERS) {
            say(player, "You are in line. All " + WorldBossRules.MAX_PLAYERS + " places are taken. Bring sparks to a lamp until it is your turn!");
        } else if (BattleRegistry.getBattleByParticipatingPlayer(player) != null) {
            say(player, "You are in line. Finish your other battle first.");
        }
        return null;
    }

    static boolean leave(ServerPlayer player) {
        UUID id = player.getUUID();
        boolean was = TURNS.quit(id);
        if (AGAIN.remove(id)) TURNS.ended(id, StarTurns.End.OUT, System.currentTimeMillis());
        return ran(player) || was;
    }

    static List<String> status() {
        FinaleShow show = WATCH.show();
        return List.of("finale: beat " + (show.beat().isEmpty() ? "none" : show.beat()) + ", round " + show.round() + ", bar "
                        + Math.round(show.left()) + " of " + Math.round(show.size()),
                "battles " + BATTLES.size() + ", still ending " + CLOSING.size() + ", places " + TURNS.taken() + " of " + WorldBossRules.MAX_PLAYERS
                        + ", waiting " + TURNS.waiting());
    }

    // ---- hooks ----

    /** Everything this package listens to except its tick, which CobbleRaids registers with the others. */
    public static void register() {
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> RaidFaultBarrier.guard("shutdown:finale-fights", FinaleFights::closeAll));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> RaidFaultBarrier.guard("shutdown:finale-state", FinaleFights::clear));
    }

    /** Registered in CobbleRaids, before the World Boss's. */
    public static void tick(MinecraftServer server) {
        long tick = ticks++;
        if (tick % (WATCH.show().running() ? ASK_TICKS : SECOND) == 0) look(server);
        if (!CLOSING.isEmpty() && tick % SECOND == 0) CLOSING.removeIf(FinaleFights::gone);
        if (BATTLES.isEmpty() && !WATCH.show().running()) return;
        long now = System.currentTimeMillis();
        boolean second = tick % SECOND == 0;
        for (Battle battle : List.copyOf(BATTLES.values())) {
            try {
                tick(server, battle, second, now);
            } catch (RuntimeException ex) {
                // One broken battle ends for its player; it must not hold them or anybody else.
                RaidFaultBarrier.report("finale:battle", ex);
                close(battle);
                TURNS.ended(battle.player, StarTurns.End.OUT, now);
            }
        }
        if (second && !WATCH.show().inRound() && warmed < (WATCH.show().quiet() ? WARM_UPS : WARM_UPS_AT_DOORS)) {
            warmed++;
            ShowdownWarmup.once();
        }
        if (second && WATCH.show().mayJoin()) RaidFaultBarrier.guard("finale:ask", () -> askAll(server));
        if (WATCH.show().inRound() && WATCH.show().left() > 0) fill(server, second, now);
    }

    private static void look(MinecraftServer server) {
        RoundWatch.Change change = WATCH.see(FinaleShow.parse(SeasonLink.finaleShow()), System.currentTimeMillis());
        if (change.roundEnded()) endRound(server);
        if (change.showBegan()) forgetPeople();
        if (change.roundBegan()) {
            TURNS.newRound();
            AGAIN.clear();
            RaidFaultBarrier.guard("finale:heal", () -> healAll(server));
        }
        if (change.showEnded()) {
            closeAll();
            forgetPeople();
        }
    }

    // ---- a round ----

    private static void endRound(MinecraftServer server) {
        for (Battle battle : List.copyOf(BATTLES.values())) {
            ServerPlayer player = server.getPlayerList().getPlayer(battle.player);
            close(battle);
            if (player != null) say(player, "The round is over. Your team is safe.");
        }
        AGAIN.clear();
    }

    private static void fill(MinecraftServer server, boolean second, long now) {
        if (!ShowdownIntegrationInstaller.isReady() || star() == null) {
            if (!complained) RaidLog.error("The finale has no battles: {}", star() == null ? "raid definition " + STAR + " is not loaded"
                    : "the Showdown integration is not installed");
            complained = true;
            return;
        }
        if (second) {
            for (UUID id : TURNS.idle(other -> ready(server, other), now)) {
                Battle battle = BATTLES.get(id);
                if (battle != null) close(battle);
                TURNS.ended(id, StarTurns.End.OUT, now);
                tell(server, id, "Somebody else gets a turn now. Bring sparks to a lamp!");
            }
        }
        if (second) {
            for (UUID id : List.copyOf(AGAIN)) {
                ServerPlayer player = server.getPlayerList().getPlayer(id);
                if (player != null && FinaleHub.contains(player) && !FinaleTower.climbing(id)) continue;
                AGAIN.remove(id);
                TURNS.ended(id, StarTurns.End.AWAY, now);
            }
        }
        OpenPace.run(() -> nextOne(server, now), one -> open(server.getPlayerList().getPlayer(one.id()), one.turn(), now), System::nanoTime);
    }

    /** @param turn see {@link #open} */
    private record Next(UUID id, boolean turn) {}

    /** Whose battle opens next, their place taken; null when nobody's can. Those whose star fell a moment before the bar did go first. */
    private static Next nextOne(MinecraftServer server, long now) {
        for (UUID id : AGAIN) {
            if (!ready(server, id)) continue;   // the last battle is still closing; one who left is let go in fill
            AGAIN.remove(id);
            return new Next(id, false);
        }
        List<UUID> next = TURNS.next(other -> ready(server, other), now, 1);
        return next.isEmpty() ? null : new Next(next.getFirst(), true);
    }

    private static boolean ready(MinecraftServer server, UUID id) {
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        return player != null && ready(player);
    }

    /** Whether a battle could open for them this moment. */
    private static boolean ready(ServerPlayer player) {
        return !player.hasDisconnected() && player.isAlive() && !player.isSpectator()
                && BattleRegistry.getBattleByParticipatingPlayer(player) == null
                && !RaidDuelService.isInRaid(player.getUUID()) && !RaidLobbyManager.isInLobby(player.getUUID()) && FinaleHub.contains(player)
                && !FinaleTower.climbing(player.getUUID());
    }

    // ---- one battle ----

    /** @param turn whether this is a new turn, and not the same one going on with another star */
    private static void open(ServerPlayer player, boolean turn, long now) {
        UUID id = player.getUUID();
        String problem;
        try {
            heal(player);
            int cap = LevelCapHook.capFor(player);
            String team = LevelCapHook.refusal(player);
            if (team == null && !LevelCapHook.hasFighter(player)) team = "None of your Pokémon can battle.";
            if (team != null) {
                TURNS.ended(id, StarTurns.End.OUT, now);
                say(player, team + " Bring sparks to a lamp!");
                return;
            }
            problem = start(player, cap);
        } catch (RuntimeException ex) {
            RaidFaultBarrier.report("finale:open", ex);
            problem = "an error, see above";
        }
        if (problem != null) {
            TURNS.ended(id, StarTurns.End.FAILED, now);
            RaidLog.warn("The finale battle of {} could not open: {}", player.getGameProfile().getName(), problem);
            return;
        }
        if (!turn) {
            TURNS.hit(id, now);
            return;
        }
        TURNS.opened(id, now);
        say(player, "Your battle begins! Every hit slows the star down.");
    }

    /** @return null when the battle is open */
    private static String start(ServerPlayer player, int cap) {
        RaidDefinition star = star();
        int level = Math.min(star.level(), cap);
        float weight = MeteorWeights.weight(WorldBossConfigManager.get().meteor().season().hitWeights(), level);
        long began = System.nanoTime();
        Vec3 spot = WorldBossService.clearDuelPosition(player);
        long placed = System.nanoTime();
        long[] spawned = {placed};
        if (spot == null) return "there is no room around the player";
        Battle battle = new Battle(player.getUUID(), UUID.randomUUID(), weight);
        EncounterRequest request = new EncounterRequest(OWNER, battle.encounter, List.of(player), star.id(), player.serverLevel(), spot, level,
                OptionalLong.of((long) Math.ceil(max(weight))), EncounterPolicy.none(), EncounterRules.none().withItems(false));
        StartResult started;
        try {
            started = StoryEntities.creatingFor(battle.player, () -> EncounterService.start(request, LISTENER, copy -> {
                spawned[0] = System.nanoTime();
                battle.copy = copy.getUUID();
                copy.getPokemon().getPersistentData().putBoolean(NOT_COUNTED, true);
                StoryEntities.give(copy, battle.player);
                dress(copy.getPokemon(), StarLook.of(WATCH.show().round()));
            }));
        } catch (RuntimeException ex) {
            StoryEntities.forget(battle.copy);
            throw ex;
        }
        if (started instanceof StartResult.Refused refused) {
            StoryEntities.forget(battle.copy);
            return refused.reason();
        }
        long ended = System.nanoTime();
        if (ended - began > SLOW_NANOS) {
            RaidLog.warn("A finale battle was slow to open: {} ms to find a place, {} ms to make the star, {} ms to start the battle",
                    (placed - began) / 1_000_000L, (spawned[0] - placed) / 1_000_000L, (ended - spawned[0]) / 1_000_000L);
        }
        BATTLES.put(battle.player, battle);
        BY_ENCOUNTER.put(battle.encounter, battle);
        PokemonEntity copy = EncounterService.bossOf(battle.encounter);
        if (copy != null) copy.setCustomName(Component.literal(NAME).withStyle(ChatFormatting.GOLD));
        // No time limit but the round's, and the health is the show's bar.
        EncounterService.shareBattle(battle.encounter, max(weight), left(weight), WorldBossRules.VENOM_TICKS, WorldBossRules.VENOM_IMMUNE_TURNS);
        return null;
    }

    /** Its look in this round. Before the battle is built, and before the level is applied: a look is a form, with stats of its own. */
    private static void dress(Pokemon star, StarLook look) {
        PokemonProperties.Companion.parse(look.properties()).apply(star);
        for (Stat guard : List.of(Stats.DEFENCE, Stats.SPECIAL_DEFENCE)) {
            star.setIV(guard, look.guardIv());
            star.setEV(guard, look.guardEv());
        }
        for (Stat strike : List.of(Stats.ATTACK, Stats.SPECIAL_ATTACK, Stats.SPEED)) star.setIV(strike, look.strikeIv());
        star.setScaleModifier(StarLook.SCALE);
        // For the battle tile and its lines. This Pokemon exists for this battle only and nobody can catch it.
        star.setNickname(Component.literal(NAME));
    }

    /** The bar in the size of this battle's own hits, as at the season's meteors. */
    private static float max(float weight) { return Math.max(1f, (float) (WATCH.show().size() / weight)); }

    /** Never under one point: then the hit that takes the last of it takes all of it, and no sliver is left behind. */
    private static float left(float weight) { return Math.clamp((float) (WATCH.show().left() / weight), 1f, max(weight)); }

    private static void tick(MinecraftServer server, Battle battle, boolean second, long now) {
        ServerPlayer player = server.getPlayerList().getPlayer(battle.player);
        boolean here = player != null && !player.hasDisconnected();
        if (battle.left) {
            close(battle);
            TURNS.ended(battle.player, StarTurns.End.OUT, now);
            if (here) say(player, "You left the battle. Bring sparks to a lamp!");
        } else if (!here || !player.isAlive() || second && !FinaleHub.contains(player)) {
            // Not kept for a player who may come back: the place is wanted, and the battle cost them nothing.
            close(battle);
            TURNS.ended(battle.player, StarTurns.End.AWAY, now);
            if (here) say(player, "Your battle ended because you left the hub. Your team is safe.");
        } else if (battle.outcome != null || !EncounterService.isActive(battle.encounter)) {
            close(battle);
            if (battle.outcome == EncounterOutcome.VICTORY) {
                AGAIN.add(battle.player);
            } else if (battle.outcome == EncounterOutcome.DEFEAT) {
                TURNS.ended(battle.player, StarTurns.End.OUT, now);
                say(player, "Your team needs a rest. Great hits! Now bring sparks to a lamp!");
            } else {
                TURNS.ended(battle.player, StarTurns.End.FAILED, now);
            }
        } else if (second) {
            EncounterService.shareHealth(battle.encounter, max(battle.weight), left(battle.weight));
            sendSpectatorsAway(server, player);
        }
    }

    private static final EncounterListener LISTENER = new EncounterListener() {
        @Override
        public void onDamage(UUID encounterId, UUID playerId, float applied) {
            Battle battle = BY_ENCOUNTER.get(encounterId);
            if (battle == null) return;
            TURNS.hit(battle.player, System.currentTimeMillis());
            SeasonLink.finaleHit(battle.player, applied * (double) battle.weight);
        }

        @Override
        public void onParticipantLeft(UUID encounterId, UUID playerId, LeaveReason reason) {
            Battle battle = BY_ENCOUNTER.get(encounterId);
            if (battle != null && reason != LeaveReason.DISCONNECTED) battle.left = true;
        }

        @Override
        public void onEnded(EncounterResult result) {
            // The tick does the rest: this runs inside the battle's own cleanup.
            Battle battle = BY_ENCOUNTER.get(result.encounterId());
            if (battle != null) battle.outcome = result.outcome();
        }
    };

    /** Ends the battle, whatever state it is in. Hits that still arrive count for nothing. Says nothing about the player's turn. */
    private static void close(Battle battle) {
        BATTLES.remove(battle.player, battle);
        BY_ENCOUNTER.remove(battle.encounter);
        if (!gone(battle)) CLOSING.add(battle);
    }

    /** Asks a battle to end. False while it has not: one that is just being won ends by itself a moment later. */
    private static boolean gone(Battle battle) {
        RaidFaultBarrier.guard("finale:end-battle", () -> EncounterService.abort(battle.encounter));
        if (EncounterService.isActive(battle.encounter)) return false;
        StoryEntities.forget(battle.copy);
        return true;
    }

    /** Cobblemon lets any player near a battle spectate it, but nobody else has this star in their game. */
    private static void sendSpectatorsAway(MinecraftServer server, ServerPlayer player) {
        var battle = BattleRegistry.getBattleByParticipatingPlayer(player);
        if (battle == null || battle.getSpectators().isEmpty()) return;
        for (UUID id : List.copyOf(battle.getSpectators())) {
            ServerPlayer spectator = server.getPlayerList().getPlayer(id);
            if (spectator != null) new BattleEndPacket().sendToPlayer(spectator);
        }
        battle.getSpectators().clear();
    }

    private static void closeAll() {
        for (Battle battle : List.copyOf(BATTLES.values())) RaidFaultBarrier.guard("finale:close", () -> close(battle));
    }

    private static void forgetPeople() {
        TURNS.clear();
        AGAIN.clear();
        ASKED_EARLY.clear();
        ASKED.clear();
        complained = false;
        warmed = 0;
    }

    private static void clear() {
        forgetPeople();
        BATTLES.clear();
        BY_ENCOUNTER.clear();
        CLOSING.clear();
        WATCH.clear();
        ticks = 0L;
    }

    // ---- people ----

    /** Everybody in the hub who is not in a battle or a tower run: a battle fights with copies of the team as it was. */
    private static void healAll(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (BattleRegistry.getBattleByParticipatingPlayer(player) == null && FinaleHub.contains(player)
                    && !FinaleTower.climbing(player.getUUID())) heal(player);
        }
    }

    private static void heal(ServerPlayer player) {
        for (Pokemon pokemon : Cobblemon.INSTANCE.getStorage().getParty(player)) pokemon.heal();
    }

    /** Asks everybody in the hub who has not said yes: once before the rounds, and once in them. */
    private static void askAll(MinecraftServer server) {
        Set<UUID> asked = WATCH.show().inRound() ? ASKED : ASKED_EARLY;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            UUID id = player.getUUID();
            if (asked.contains(id) || TURNS.inLine(id) || !FinaleHub.contains(player) || FinaleTower.climbing(id)) continue;
            asked.add(id);
            player.sendSystemMessage(prefix().append(Component.literal("Do you want to battle the star? You meet it at your own level.\n")
                    .withStyle(ChatFormatting.YELLOW)).append(button()));
        }
    }

    private static MutableComponent button() {
        return Component.literal("» ").withStyle(ChatFormatting.DARK_AQUA).append(Component.literal("[Yes, I want to battle]")
                .withStyle(Style.EMPTY.withColor(ChatFormatting.AQUA).withBold(true)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, JOIN))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                                Component.literal("Your team is healed first, and you cannot lose anything.")))));
    }

    private static MutableComponent prefix() { return Component.literal("★ ").withStyle(ChatFormatting.GOLD); }

    private static void say(ServerPlayer player, String text) {
        player.sendSystemMessage(prefix().append(Component.literal(text).withStyle(ChatFormatting.YELLOW)));
    }

    private static void tell(MinecraftServer server, UUID id, String text) {
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player != null) say(player, text);
    }

    private static RaidDefinition star() { return RaidDefinitionRegistry.get(STAR); }
}
