package com.cobbleraids.story;

import com.cobbleraids.RaidLog;
import com.cobbleraids.api.encounter.EncounterListener;
import com.cobbleraids.api.encounter.EncounterPolicy;
import com.cobbleraids.api.encounter.EncounterRequest;
import com.cobbleraids.api.encounter.EncounterResult;
import com.cobbleraids.api.encounter.EncounterRules;
import com.cobbleraids.api.encounter.LeaveReason;
import com.cobbleraids.api.encounter.StartResult;
import com.cobbleraids.config.RaidDefinition;
import com.cobbleraids.config.RaidDefinitionRegistry;
import com.cobbleraids.encounter.EncounterService;
import com.cobbleraids.fault.RaidFaultBarrier;
import com.cobbleraids.raid.LevelCapHook;
import com.cobbleraids.renown.RenownRequest;
import com.cobbleraids.showdown.ShowdownIntegrationInstaller;
import com.cobbleraids.spawn.RaidBossEntityMarker;
import com.cobbleraids.spawn.RaidBossSpawner;
import com.cobbleraids.worldboss.WorldBossRules;
import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.battles.BattleSide;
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
import java.util.function.Consumer;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A fight that belongs to one player: the season's story uses it for the tiny crater. Nobody else sees the opponent, joins the battle or watches
 * it, and the fight pays nothing; the caller is told {@code win}, {@code loss} or {@code left} and decides what that is worth.
 *
 * <p>It is a World Boss duel for one: the opponent is fought through {@link EncounterService} on copies of the player's team, against a health
 * that lives here, so what was dealt stays dealt when the team faints. The rules are {@link StoryFight}; this class only connects them to the
 * game. Everything is in memory: after a restart the caller starts the fight again. Server thread only.
 *
 * <p>Other mods reach {@link #available}, {@link #start}, {@link #state}, {@link #stop}, {@link #calm},
 * {@link #guided}, {@link #opponent}, {@link #starLit} and {@link #dismiss} by reflection, so their signatures are fixed.
 */
public final class PrivateFight {

    /** Owns the copy that is fought. */
    public static final ResourceLocation OWNER = ResourceLocation.fromNamespaceAndPath("cobbleraids", "story");
    /** Owns the opponent that stands and waits. Owned, so a crash cannot leave one behind: EncounterService removes it when its chunk loads. */
    public static final ResourceLocation STANDING_OWNER = ResourceLocation.fromNamespaceAndPath("cobbleraids", "story_standing");

    /** On every story opponent's Pokemon. AscensionLib's season counters look for it and count nothing from such a fight, so the name is fixed. */
    private static final String STORY_MARK = "cobbleraids_story";
    private static final String LENT_STARS = "ascensionlib_lent_stars";
    private static final ResourceLocation CLICK_PHASE = ResourceLocation.fromNamespaceAndPath("cobbleraids", "story_interaction");
    private static final ResourceLocation RAID_CLICK_PHASE = ResourceLocation.fromNamespaceAndPath("cobbleraids", "raid_boss_interaction");
    /** After a lost try the opponent stays this long for the next start. */
    private static final int LINGER_TICKS = 2 * 60 * 20;
    private static final int KEEP_DAMAGE_TICKS = 60 * 60 * 20;
    /** Closer than this and the copy stands beside the player instead: Cobblemon divides by the distance between the two. */
    private static final double MIN_COPY_DISTANCE = StorySpot.NEAREST;
    /** A battle that takes longer than this to open says in the log which part did. */
    private static final long SLOW_MILLIS = 100;
    /** Shorter than the three seconds a line over the hotbar stays. */
    private static final int HINT_TICKS = 40;
    private static final double REACH = 3.5;

    private static final class Session {
        final UUID player;
        final String fightId;
        final StoryConfig.Fight config;
        final RaidDefinition definition;
        final StoryFight fight;
        final ResourceKey<Level> world;
        final Vec3 at;
        final float yaw;
        final List<Consumer<String>> listeners = new ArrayList<>();
        PokemonEntity standing;
        UUID encounter;
        UUID copy;
        boolean teamLeft;
        /** This try goes on from an earlier one: its damage was kept. */
        final boolean again;
        /** The simulator's battle, kept until the fight is closed: its last messages are read after it has ended. */
        PokemonBattle battle;
        int messagesRead;
        /** No hint over an answer the player has just been given. */
        long quietUntil;
        int age;
        /** The player as of this tick, for the last effect only. */
        ServerPlayer online;

        Session(UUID player, String fightId, StoryConfig.Fight config, RaidDefinition definition, StoryFight fight,
                boolean again, ResourceKey<Level> world, Vec3 at, float yaw) {
            this.player = player;
            this.fightId = fightId;
            this.config = config;
            this.definition = definition;
            this.fight = fight;
            this.again = again;
            this.world = world;
            this.at = at;
            this.yaw = yaw;
        }
    }

    private record Lingering(Session session, long until) {}
    private record KeptDamage(StoryFight.Saved saved, long until) {}
    private record Answer(Consumer<String> listener, String result) {}

    private static final Map<UUID, Session> SESSIONS = new LinkedHashMap<>();
    private static final Map<UUID, Session> BY_ENCOUNTER = new HashMap<>();
    private static final Map<UUID, Lingering> LINGERING = new HashMap<>();
    private static final Map<String, KeptDamage> DAMAGE = new HashMap<>();
    /** Player to the fight in which the opponent's star has lit. */
    private static final Map<UUID, String> LIT = new HashMap<>();
    private static final Set<UUID> CALM = new HashSet<>();
    private static final Set<UUID> GUIDED = new HashSet<>();
    /** Results wait for the end of the next tick, so a listener never runs inside {@link #start} or inside a battle packet. */
    private static List<Answer> answers = new ArrayList<>();
    private static long now;

    private PrivateFight() {}

    // ---- for other mods ----

    /** Whether a story fight can be started at all on this server. */
    public static boolean available() {
        try {
            StoryConfig config = StoryConfigManager.get();
            StoryConfig.Fight crater = config.fights().get(StoryConfig.TINY_CRATER);
            return config.enabled() && ShowdownIntegrationInstaller.isReady() && crater != null && definition(crater) != null;
        } catch (RuntimeException ex) {
            RaidFaultBarrier.report("story:available", ex);
            return false;
        }
    }

    /**
     * Starts {@code fightId} for this player: the opponent lands and stands, and the battle opens when the player clicks it or stays beside it.
     * Once a battle of the fight was fought, the next try waits for the click only; after a loss the opponent still stands there.
     * {@code result} hears {@code win}, {@code loss} or {@code left} exactly once, from a server tick, never from inside this call; {@code left}
     * also when the fight cannot start. A second start of the same fight while it runs starts nothing: both callers hear the one result.
     */
    public static void start(ServerPlayer player, String fightId, Consumer<String> result) {
        Consumer<String> listener = result == null ? ignored -> {} : result;
        MinecraftServer server = player == null ? null : player.getServer();
        if (server != null && !server.isSameThread()) {
            server.execute(() -> start(player, fightId, listener));
            return;
        }
        String problem;
        try {
            problem = begin(player, fightId, listener);
        } catch (RuntimeException ex) {
            RaidFaultBarrier.report("story:start", ex);
            problem = "an error, see above";
        }
        if (problem == null) return;
        RaidLog.info("Story fight {} did not start for {}: {}", fightId, player == null ? "nobody" : player.getGameProfile().getName(), problem);
        answers.add(new Answer(listener, StoryFight.Result.LEFT.id()));
    }

    /** {@code none}, {@code landing}, {@code waiting} or {@code battle}. */
    public static String state(ServerPlayer player) {
        Session session = player == null ? null : SESSIONS.get(player.getUUID());
        if (session == null) return "none";
        return switch (session.fight.phase()) {
            case LANDING -> "landing";
            case WAITING -> "waiting";
            case BATTLE -> "battle";
            case OVER -> "none";
        };
    }

    /** Ends the player's story fight, as {@code left}. False when there was none. */
    public static boolean stop(ServerPlayer player) {
        if (player == null) return false;
        dropLingering(player.getUUID());
        Session session = SESSIONS.get(player.getUUID());
        if (session == null) return false;
        session.fight.leave();
        close(session);
        return true;
    }

    /** Calm effects for this player: the sparkles hold still and no rock flies in. Kept until the server stops. */
    public static void calm(ServerPlayer player, boolean on) {
        if (player == null) return;
        if (on) CALM.add(player.getUUID());
        else CALM.remove(player.getUUID());
    }

    /** For this player another mod shows where the opponent is and what to do, so the line over the hotbar stays away. Kept until the server stops. */
    public static void guided(ServerPlayer player, boolean on) {
        if (player == null) return;
        if (on) GUIDED.add(player.getUUID());
        else GUIDED.remove(player.getUUID());
    }

    /** x, y, z of the opponent's feet while it lands or waits for this player, always in the player's own world; else null. */
    public static double[] opponent(ServerPlayer player) {
        Session session = player == null ? null : SESSIONS.get(player.getUUID());
        if (session == null || !player.level().dimension().equals(session.world)) return null;
        StoryFight.Phase phase = session.fight.phase();
        if (phase != StoryFight.Phase.LANDING && phase != StoryFight.Phase.WAITING) return null;
        return new double[] {session.at.x, session.at.y, session.at.z};
    }

    /**
     * Whether the opponent's star has lit in this player's latest story fight, or in an earlier try of it whose damage was kept. Right when the
     * result is heard; kept until the next fresh battle opens or the player logs out.
     */
    public static boolean starLit(ServerPlayer player) {
        return player != null && LIT.containsKey(player.getUUID());
    }

    /**
     * The opponent that still stands after a loss leaves with a small sparkle, and the damage kept for that fight is forgotten. Does nothing
     * when none stands there, or while a fight runs.
     */
    public static void dismiss(ServerPlayer player) {
        MinecraftServer server = player == null ? null : player.getServer();
        if (server == null) return;
        if (!server.isSameThread()) {
            server.execute(() -> dismiss(player));
            return;
        }
        UUID id = player.getUUID();
        Lingering lingering = SESSIONS.containsKey(id) ? null : LINGERING.get(id);
        if (lingering == null) return;
        Session session = lingering.session();
        DAMAGE.remove(key(id, session.fightId));
        dropLingering(id);
        if (player.level().dimension().equals(session.world)) {
            RaidFaultBarrier.guard("story:dismiss", () -> CraterEffects.leaving(player, session.at, CALM.contains(id)));
        }
    }

    // ---- hooks ----

    /** Everything this package listens to except its tick, which CobbleRaids registers with the others. */
    public static void register() {
        RaidFaultBarrier.guard("startup:story-config", StoryConfigManager::load);
        ServerLifecycleEvents.START_DATA_PACK_RELOAD.register((server, resources) ->
                RaidFaultBarrier.guard("story-config-reload", StoryConfigManager::load));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> RaidFaultBarrier.guard("shutdown:story-fights", PrivateFight::closeAll));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> RaidFaultBarrier.guard("shutdown:story-state", PrivateFight::clear));
        UseEntityCallback.EVENT.addPhaseOrdering(CLICK_PHASE, RAID_CLICK_PHASE);
        UseEntityCallback.EVENT.addPhaseOrdering(RAID_CLICK_PHASE, Event.DEFAULT_PHASE);
        UseEntityCallback.EVENT.register(CLICK_PHASE, (player, level, hand, entity, hit) -> {
            if (level.isClientSide() || hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (!(player instanceof ServerPlayer clicker) || !(entity instanceof PokemonEntity pokemon)) return InteractionResult.PASS;
            try {
                return clicked(clicker, pokemon) ? InteractionResult.SUCCESS : InteractionResult.PASS;
            } catch (Exception ex) {
                RaidFaultBarrier.report("story:click", ex);
                return InteractionResult.PASS;
            }
        });
    }

    /**
     * Somebody tried to start an ordinary battle with a story opponent: Cobblemon's own battle key, or a thrown ball. For its own player that is
     * the same wish as a click; anybody else, whose ball hit what they cannot see, changes nothing. True when it was a story opponent, so the
     * caller says nothing about raids.
     */
    public static boolean challenged(PokemonEntity opponent, BattleSide... sides) {
        if (!isStory(opponent)) return false;
        UUID owner = StoryEntities.ownerOf(opponent);
        Session session = owner == null ? null : SESSIONS.get(owner);
        if (session == null) return true;
        for (BattleSide side : sides) {
            if (side == null) continue;
            for (BattleActor actor : side.getActors()) {
                for (UUID player : actor.getPlayerUUIDs()) if (owner.equals(player)) session.fight.ask();
            }
        }
        return true;
    }

    /** The Run button of a story battle: it may always be left. True when it was one. */
    public static boolean ran(ServerPlayer player) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null || session.fight.phase() != StoryFight.Phase.BATTLE) return false;
        // Not from here: this is inside a battle packet.
        session.teamLeft = true;
        return true;
    }

    private static boolean clicked(ServerPlayer player, PokemonEntity opponent) {
        if (!isStory(opponent)) return false;
        Session session = SESSIONS.get(player.getUUID());
        if (session != null && player.getUUID().equals(StoryEntities.ownerOf(opponent)) && !player.isSpectator()) session.fight.ask();
        return true;
    }

    public static boolean isStory(PokemonEntity entity) {
        return RaidBossEntityMarker.isOwnedBy(entity, STANDING_OWNER) || RaidBossEntityMarker.isOwnedBy(entity, OWNER);
    }

    // ---- the fight ----

    /** Null when the listener was taken on, else why nothing starts. */
    private static String begin(ServerPlayer player, String fightId, Consumer<String> listener) {
        if (player == null || player.hasDisconnected()) return "the player is not online";
        StoryConfig config = StoryConfigManager.get();
        StoryConfig.Fight fight = fightId == null ? null : config.fights().get(fightId);
        if (!config.enabled()) return "story fights are switched off";
        if (fight == null) return "no such fight";
        if (!ShowdownIntegrationInstaller.isReady()) return "the Showdown integration is not installed";
        RaidDefinition definition = definition(fight);
        if (definition == null) return "raid definition " + fight.definition() + " is not loaded";

        UUID id = player.getUUID();
        Session running = SESSIONS.get(id);
        if (running != null) {
            if (!running.fightId.equals(fightId)) return "another story fight is running";
            running.listeners.add(listener);
            return null;
        }

        KeptDamage kept = DAMAGE.get(key(id, fightId));
        StoryFight.Saved saved = kept == null || kept.until() < now ? null : kept.saved();
        StoryFight.Rules rules = new StoryFight.Rules(Math.max(1f, definition.baseHealth()), fight.cannotBeLost(), fight.lossesToWin(),
                fight.autoStartSeconds() * 20, placeOf(fightId, fight) == null);
        Lingering lingering = LINGERING.remove(id);
        if (lingering != null && !(lingering.session().fightId.equals(fightId) && near(player, lingering.session()))) {
            removeStanding(lingering.session());
            lingering = null;
        }
        Session session;
        if (lingering != null) {
            Session last = lingering.session();
            session = new Session(id, fightId, fight, definition, new StoryFight(rules, saved, true), saved != null, last.world, last.at, last.yaw);
            session.standing = last.standing;
        } else {
            Session planned = placed(player, fightId, fight, definition, new StoryFight(rules, saved, false), saved != null);
            if (planned == null) {
                say(player, "There is no room for a battle here. Try again from another spot.");
                return "no free floor in the player's sight";
            }
            if (!near(player, planned)) return "the player is too far from the place of the fight";
            session = planned;
        }
        session.listeners.add(listener);
        SESSIONS.put(id, session);
        RaidLog.info("Story fight {} starts for {}: {} of {} health left, {} earlier losses", fightId, player.getGameProfile().getName(),
                session.fight.remaining(), rules.health(), session.fight.losses());
        return null;
    }

    /** Null for a fight that has no place of its own: its opponent stands near the player. */
    private static StoryConfig.Place placeOf(String fightId, StoryConfig.Fight fight) {
        return fight.place() == null && fightId.equals(StoryConfig.TINY_CRATER) ? HubPlace.crater() : fight.place();
    }

    private static Session placed(ServerPlayer player, String fightId, StoryConfig.Fight fight, RaidDefinition definition, StoryFight rules,
            boolean again) {
        StoryConfig.Place place = placeOf(fightId, fight);
        if (place != null) {
            ResourceLocation dimension = ResourceLocation.parse(place.dimension());
            return new Session(player.getUUID(), fightId, fight, definition, rules, again,
                    ResourceKey.create(Registries.DIMENSION, dimension), new Vec3(place.x(), place.y(), place.z()), place.yaw());
        }
        Vec3 spot = StoryGround.spot(player, definition, null);
        if (spot == null) return null;
        return new Session(player.getUUID(), fightId, fight, definition, rules, again, player.level().dimension(), spot, towards(player, spot));
    }

    private static float towards(ServerPlayer player, Vec3 spot) {
        return (float) Math.toDegrees(Math.atan2(-(player.getX() - spot.x), player.getZ() - spot.z));
    }

    /** Registered in CobbleRaids with the other ticks. */
    public static void tick(MinecraftServer server) {
        now++;
        if (!SESSIONS.isEmpty()) {
            for (Session session : List.copyOf(SESSIONS.values())) {
                try {
                    tick(server, session);
                } catch (RuntimeException ex) {
                    // One broken fight ends for its player; it must not hold them or anybody else.
                    RaidFaultBarrier.report("story:tick", ex);
                    session.fight.leave();
                    close(session);
                }
            }
        }
        if (!LINGERING.isEmpty()) tickLingering(server);
        if (!LIT.isEmpty()) LIT.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
        if (now % 1200 == 0) DAMAGE.values().removeIf(kept -> kept.until() < now);
        deliver();
    }

    private static void tick(MinecraftServer server, Session session) {
        ServerPlayer player = server.getPlayerList().getPlayer(session.player);
        session.online = player;
        session.age++;
        watchStar(session);
        if (session.teamLeft) session.fight.leave();
        // The battle ended and its owner was never told: do not keep the player in a fight that does not exist.
        if (session.fight.phase() == StoryFight.Phase.BATTLE && !EncounterService.isActive(session.encounter)) {
            session.fight.battleEnded(StoryFight.BattleEnd.STOPPED);
        }
        StoryFight.Step step = session.fight.tick(look(player, session));
        if (session.fight.isOver()) {
            close(session);
            return;
        }
        boolean calm = CALM.contains(session.player);
        switch (session.fight.phase()) {
            case LANDING -> {
                if (!calm) CraterEffects.falling(player, session.at, session.age);
            }
            case WAITING -> {
                if (step == StoryFight.Step.LANDED) CraterEffects.landed(player, session.at);
                if (session.standing == null || session.standing.isRemoved()) stand(server, session);
                CraterEffects.sparkle(player, session.at, now, calm);
                if (step == StoryFight.Step.OPEN_BATTLE) openBattle(session, player);
                else if (step == StoryFight.Step.CANNOT_OPEN) tellWhyNot(player, session);
                else hint(player, session);
            }
            case BATTLE -> {
                CraterEffects.sparkle(player, session.at, now, calm);
                sendSpectatorsAway(server, player);
            }
            case OVER -> { }
        }
    }

    private static StoryFight.Look look(ServerPlayer player, Session session) {
        if (player == null || player.hasDisconnected()) return StoryFight.Look.OFFLINE;
        return new StoryFight.Look(true, player.isAlive() && !player.isSpectator(), player.level().dimension().equals(session.world),
                player.position().distanceTo(session.at), Cobblemon.INSTANCE.getStorage().getParty(player).iterator().hasNext(),
                BattleRegistry.getBattleByParticipatingPlayer(player) != null,
                !session.fight.rules().besidePlayer() || session.fight.phase() == StoryFight.Phase.BATTLE || inSight(player, session));
    }

    private static boolean inSight(ServerPlayer player, Session session) {
        return StoryGround.inSight(player, session.at.add(0, 0.8, 0));
    }

    private static boolean near(ServerPlayer player, Session session) {
        return player.level().dimension().equals(session.world)
                && player.position().distanceTo(session.at) <= session.fight.rules().waitingLeash();
    }

    private static void stand(MinecraftServer server, Session session) {
        removeStanding(session);
        ServerLevel level = server.getLevel(session.world);
        // Loaded whenever the player is close enough to see it; a far one waits instead of loading the chunk.
        if (level == null || !level.hasChunk((int) Math.floor(session.at.x) >> 4, (int) Math.floor(session.at.z) >> 4)) return;
        PokemonEntity opponent = StoryEntities.creatingFor(session.player,
                () -> RaidBossSpawner.spawnAt(level, session.at, session.definition, RenownRequest.NONE));
        StoryEntities.give(opponent, session.player);
        RaidBossEntityMarker.markOwned(opponent, STANDING_OWNER);
        opponent.getPokemon().getPersistentData().putBoolean(STORY_MARK, true);
        opponent.setNoAi(true);
        dress(opponent, session.yaw);
        session.standing = opponent;
    }

    private static void dress(PokemonEntity opponent, float yaw) {
        opponent.setYRot(yaw);
        opponent.setYBodyRot(yaw);
        opponent.setYHeadRot(yaw);
        // The plain name: this is a small friend, not a raid.
        opponent.setCustomName(opponent.getPokemon().getSpecies().getTranslatedName());
    }

    private static void openBattle(Session session, ServerPlayer player) {
        if (!LevelCapHook.hasFighter(player) && session.config.healTeam()) {
            for (Pokemon pokemon : Cobblemon.INSTANCE.getStorage().getParty(player)) pokemon.heal();
        }
        String capped = LevelCapHook.refusal(player);
        if (capped != null || !LevelCapHook.hasFighter(player)) {
            session.fight.openFailed();
            answer(player, session, capped != null ? capped : "None of your Pokémon can fight. Heal them first.");
            return;
        }
        double dx = player.getX() - session.at.x;
        double dz = player.getZ() - session.at.z;
        boolean stays = Math.hypot(dx, dz) >= MIN_COPY_DISTANCE && (!session.fight.rules().besidePlayer() || inSight(player, session));
        Vec3 spot = stays ? session.at : StoryGround.spot(player, session.definition, session.standing);
        if (spot == null) {
            session.fight.openFailed();
            answer(player, session, "Take a few steps back, then try again.");
            return;
        }
        UUID encounter = UUID.randomUUID();
        float health = Math.max(1f, session.definition.baseHealth());
        EncounterRequest request = new EncounterRequest(OWNER, encounter, List.of(player), session.definition.id(), player.serverLevel(), spot,
                session.definition.level(), OptionalLong.of((long) health), EncounterPolicy.none(), EncounterRules.none());
        long asked = System.nanoTime();
        long[] made = {asked};
        StartResult started = StoryEntities.creatingFor(session.player, () -> EncounterService.start(request, LISTENER, copy -> {
            made[0] = System.nanoTime();
            session.copy = copy.getUUID();
            copy.getPokemon().getPersistentData().putBoolean(STORY_MARK, true);
            wearStars(copy, session.config);
            StoryEntities.give(copy, session.player);
        }));
        if (started instanceof StartResult.Refused refused) {
            StoryEntities.forget(session.copy);
            session.copy = null;
            session.fight.openFailed();
            RaidLog.warn("Story fight {} of {} could not open its battle: {}", session.fightId, player.getGameProfile().getName(), refused.reason());
            answer(player, session, "The battle could not start. Try again in a moment.");
            return;
        }
        long whole = (System.nanoTime() - asked) / 1_000_000L;
        if (whole > SLOW_MILLIS) {
            long copying = (made[0] - asked) / 1_000_000L;
            RaidLog.warn("A story battle was slow to open: {} ms to make the opponent, {} ms to start the battle", copying, whole - copying);
        }
        session.encounter = encounter;
        BY_ENCOUNTER.put(encounter, session);
        session.fight.opened();
        if (!session.again || !session.fightId.equals(LIT.get(session.player))) LIT.remove(session.player);
        session.battle = BattleRegistry.getBattleByParticipatingPlayer(player);
        if (!session.config.rule().isEmpty()) {
            player.sendSystemMessage(Component.literal("★ ").withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(session.config.rule()).withStyle(ChatFormatting.WHITE)));
        }
        PokemonEntity copy = EncounterService.bossOf(encounter);
        if (copy != null) dress(copy, stays ? session.yaw : towards(player, spot));
        removeStanding(session);
        // Health that lives here: no time limit, no healing back, and what earlier tries took off is already gone.
        EncounterService.shareBattle(encounter, health, session.fight.remaining(), WorldBossRules.VENOM_TICKS, WorldBossRules.VENOM_IMMUNE_TURNS);
    }

    /**
     * The stars the opponent fights with, left on the Pokemon as a note that AscensionLib reads when the battle is built. Without that mod, or
     * with one that does not know the note, it is an ordinary fight. The copy is never caught or kept, so no star leaves the battle.
     */
    private static void wearStars(PokemonEntity copy, StoryConfig.Fight config) {
        if (config.stars().isEmpty()) return;
        ListTag stars = new ListTag();
        config.stars().forEach(star -> stars.add(StringTag.valueOf(star)));
        copy.getPokemon().getPersistentData().put(LENT_STARS, stars);
    }

    /** Reads what the simulator has said since the last look. */
    private static void watchStar(Session session) {
        if (session.battle == null || session.config.stars().isEmpty()) return;
        List<String> messages = session.battle.getShowdownMessages();
        String opponent = session.definition.species().getPath();
        while (session.messagesRead < messages.size()) {
            if (StoryStar.lit(messages.get(session.messagesRead++), opponent)) LIT.put(session.player, session.fightId);
        }
    }

    private static final EncounterListener LISTENER = new EncounterListener() {
        @Override
        public void onDamage(UUID encounterId, UUID playerId, float applied) {
            Session session = BY_ENCOUNTER.get(encounterId);
            if (session != null) session.fight.damage(applied);
        }

        @Override
        public void onParticipantLeft(UUID encounterId, UUID playerId, LeaveReason reason) {
            Session session = BY_ENCOUNTER.get(encounterId);
            if (session != null) session.teamLeft = true;
        }

        @Override
        public void onEnded(EncounterResult result) {
            Session session = BY_ENCOUNTER.remove(result.encounterId());
            if (session == null) return;
            session.encounter = null;
            // The tick closes the session: this runs inside the battle's own cleanup.
            session.fight.battleEnded(switch (result.outcome()) {
                case VICTORY -> StoryFight.BattleEnd.WON;
                case ABORTED -> StoryFight.BattleEnd.STOPPED;
                case DEFEAT -> session.teamLeft ? StoryFight.BattleEnd.STOPPED : StoryFight.BattleEnd.TEAM_FAINTED;
            });
        }
    };

    /** Nobody watches a private fight. Cobblemon lets any player near a battle spectate it, so whoever got in is shown out the same tick. */
    private static void sendSpectatorsAway(MinecraftServer server, ServerPlayer player) {
        var battle = BattleRegistry.getBattleByParticipatingPlayer(player);
        if (battle == null || battle.getSpectators().isEmpty()) return;
        for (UUID id : List.copyOf(battle.getSpectators())) {
            ServerPlayer spectator = server.getPlayerList().getPlayer(id);
            if (spectator != null) new BattleEndPacket().sendToPlayer(spectator);
        }
        battle.getSpectators().clear();
    }

    /** The fight is over, whatever the reason: nothing of it stays but the kept damage and, after a lost try, the opponent. */
    private static void close(Session session) {
        if (!SESSIONS.remove(session.player, session)) return;
        RaidFaultBarrier.guard("story:star", () -> watchStar(session));
        session.battle = null;
        StoryFight.Result result = session.fight.result() == null ? StoryFight.Result.LEFT : session.fight.result();
        for (Consumer<String> listener : session.listeners) answers.add(new Answer(listener, result.id()));

        StoryFight.Saved saved = session.fight.saved();
        if (saved == null) DAMAGE.remove(key(session.player, session.fightId));
        else DAMAGE.put(key(session.player, session.fightId), new KeptDamage(saved, now + KEEP_DAMAGE_TICKS));

        UUID encounter = session.encounter;
        session.encounter = null;
        if (encounter != null) {
            BY_ENCOUNTER.remove(encounter);
            RaidFaultBarrier.guard("story:end-battle", () -> EncounterService.abort(encounter));
        }
        StoryEntities.forget(session.copy);
        if (result == StoryFight.Result.WIN && session.online != null && !session.online.hasDisconnected()) {
            RaidFaultBarrier.guard("story:beaten", () -> CraterEffects.beaten(session.online, session.at));
        }
        RaidFaultBarrier.guard("story:standing", () -> {
            if (result == StoryFight.Result.LOSS) LINGERING.put(session.player, new Lingering(session, now + LINGER_TICKS));
            else removeStanding(session);
        });
        RaidLog.info("Story fight {} of {} ended: {}", session.fightId, session.player, result.id());
    }

    /** A lost try leaves its opponent standing for the next start, so it does not vanish and land again. */
    private static void tickLingering(MinecraftServer server) {
        for (Lingering lingering : List.copyOf(LINGERING.values())) {
            Session session = lingering.session();
            RaidFaultBarrier.guard("story:linger", () -> {
                ServerPlayer player = server.getPlayerList().getPlayer(session.player);
                if (player == null || lingering.until() < now || !near(player, session)) {
                    dropLingering(session.player);
                    return;
                }
                if (session.standing == null || session.standing.isRemoved()) stand(server, session);
                CraterEffects.sparkle(player, session.at, now, CALM.contains(session.player));
            });
        }
    }

    private static void dropLingering(UUID player) {
        Lingering lingering = LINGERING.remove(player);
        if (lingering != null) removeStanding(lingering.session());
    }

    private static void removeStanding(Session session) {
        PokemonEntity standing = session.standing;
        session.standing = null;
        if (standing == null) return;
        StoryEntities.forget(standing.getUUID());
        if (!standing.isRemoved()) standing.discard();
    }

    private static void deliver() {
        if (answers.isEmpty()) return;
        List<Answer> due = answers;
        answers = new ArrayList<>();
        for (Answer answer : due) RaidFaultBarrier.guard("story:listener", () -> answer.listener().accept(answer.result()));
    }

    /** Before the world is saved: every fight is left, so no opponent is written to disk, and every caller hears it. */
    private static void closeAll() {
        for (Session session : List.copyOf(SESSIONS.values())) {
            session.fight.leave();
            RaidFaultBarrier.guard("story:close", () -> close(session));
        }
        for (UUID player : List.copyOf(LINGERING.keySet())) RaidFaultBarrier.guard("story:close", () -> dropLingering(player));
        deliver();
    }

    private static void clear() {
        SESSIONS.clear();
        BY_ENCOUNTER.clear();
        LINGERING.clear();
        DAMAGE.clear();
        LIT.clear();
        CALM.clear();
        GUIDED.clear();
        answers = new ArrayList<>();
        StoryEntities.clear();
    }

    private static RaidDefinition definition(StoryConfig.Fight fight) {
        ResourceLocation id = ResourceLocation.tryParse(fight.definition());
        return id == null ? null : RaidDefinitionRegistry.get(id);
    }

    private static String key(UUID player, String fightId) { return player + "|" + fightId; }

    private static void tellWhyNot(ServerPlayer player, Session session) {
        if (BattleRegistry.getBattleByParticipatingPlayer(player) != null) answer(player, session, "Finish your other battle first.");
        else if (!Cobblemon.INSTANCE.getStorage().getParty(player).iterator().hasNext()) answer(player, session, "You need a Pokémon first.");
        else if (player.position().distanceTo(session.at) > StoryFight.OPEN_RANGE) answer(player, session, "Come a little closer.");
    }

    /** What to do, said again and again while the opponent waits: nothing else tells a player who walked past the words of the scene. */
    private static void hint(ServerPlayer player, Session session) {
        if (GUIDED.contains(session.player) || session.age % HINT_TICKS != 0 || now < session.quietUntil || !player.isAlive() || player.isSpectator()) return;
        if (BattleRegistry.getBattleByParticipatingPlayer(player) != null || !Cobblemon.INSTANCE.getStorage().getParty(player).iterator().hasNext()) return;
        double distance = player.position().distanceTo(session.at);
        if (distance > StoryFight.BESIDE_LEASH || session.standing == null) return;
        Component name = session.standing.getPokemon().getSpecies().getTranslatedName();
        Component text = distance > REACH ? Component.literal("Walk up to ").append(name).append(" and right-click it.")
                : Component.literal("Right-click ").append(name).append(" to battle.");
        player.displayClientMessage(text.copy().withStyle(ChatFormatting.YELLOW), true);
    }

    private static void answer(ServerPlayer player, Session session, String text) {
        session.quietUntil = now + 60;
        say(player, text);
    }

    private static void say(ServerPlayer player, String text) {
        player.displayClientMessage(Component.literal(text).withStyle(ChatFormatting.YELLOW), true);
    }

    // ---- for the staff command ----

    /** One line per running fight. */
    static List<String> status() {
        List<String> lines = new ArrayList<>();
        lines.add("story fights: " + (available() ? "available" : "NOT available") + ", running " + SESSIONS.size() + ", waiting for a new try "
                + LINGERING.size());
        for (Session session : SESSIONS.values()) {
            lines.add(session.player + " " + session.fightId + ": " + session.fight.phase().name().toLowerCase(java.util.Locale.ROOT) + ", "
                    + session.fight.remaining() + " health left, " + session.fight.losses() + " losses");
        }
        return lines;
    }

    /** Forgets the damage kept for a player, so a test starts from full health. */
    static void forgetDamage(UUID player) {
        DAMAGE.keySet().removeIf(key -> key.startsWith(player + "|"));
        dropLingering(player);
    }
}
