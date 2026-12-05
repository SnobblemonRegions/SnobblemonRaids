package com.cobbleraids.stats;

import com.cobbleraids.RaidLog;
import com.cobbleraids.config.RaidDefinition;
import com.cobbleraids.config.RaidRarityTier;
import com.cobbleraids.reward.PendingRaidReward;
import com.cobbleraids.reward.RewardGrantResult;
import com.cobbleraids.shop.ShopEntry;
import com.cobbleraids.shop.ShopPurchaseResult;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.snobble.stats.Stats;
import com.snobble.stats.StatsSink;
import com.snobble.stats.Tally;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

/**
 * CobbleRaids' developer statistics, kept by Snobble Stats under {@code <world>/snobblestats/cobbleraids/}: per-player counters
 * and an event log naming players by UUID and name. Players never see these (see {@link StatsCommand}); the leaderboards
 * keep their own book ({@link RaidStatsStore}), which this does not touch.
 *
 * <p>Every method is a few map writes and one queue hand-over on the server thread; the disk is the writer thread's.
 * Every method contains its own failures, so a caller needs no barrier of its own, though most have one anyway.
 */
public final class RaidStatsLog {
    public static final String MOD = "cobbleraids";

    private static volatile StatsSink sink = StatsSink.inert(MOD);
    private static volatile MinecraftServer server;

    private RaidStatsLog() {}

    public static StatsSink sink() {
        return sink;
    }

    public static void open(MinecraftServer started) {
        close();
        try {
            server = started;
            sink = StatsSink.open(MOD, started.getWorldPath(LevelResource.ROOT).normalize().resolve(StatsSink.FOLDER), FabricLoader.getInstance().getConfigDir());
            sink.event("server_start", e -> e.addProperty("version", FabricLoader.getInstance().getModContainer(MOD)
                    .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?")));
        } catch (RuntimeException | LinkageError ex) {
            RaidLog.warn("Raid developer stats could not be opened; continuing without them: {}", ex.toString());
            sink = StatsSink.inert(MOD);
        }
    }

    public static void close() {
        StatsSink current = sink;
        sink = StatsSink.inert(MOD);
        server = null;
        try {
            current.event("server_stop", e -> {});
            current.close();
        } catch (RuntimeException ex) {
            RaidLog.warn("Closing raid developer stats failed: {}", ex.toString());
        }
    }

    private interface Body {
        void run();
    }

    private static void guard(String what, Body body) {
        if (!sink.enabled()) return;
        try {
            body.run();
        } catch (RuntimeException ex) {
            RaidLog.warn("Raid stat {} skipped: {}", what, ex.toString());
        }
    }

    private static String name(UUID id) {
        MinecraftServer s = server;
        if (s == null || id == null) return "";
        return RaidStats.names(s).apply(id);
    }

    static String tier(RaidRarityTier tier) {
        return tier == null ? "unknown" : tier.name().toLowerCase(Locale.ROOT);
    }

    private static String id(ResourceLocation id) {
        return id == null ? "unknown" : id.toString();
    }

    private static JsonArray uuids(Collection<UUID> ids) {
        JsonArray out = new JsonArray();
        ids.forEach(id -> out.add(id.toString()));
        return out;
    }

    // ------------------------------------------------------------------ lobby

    /** A player joined a lobby; {@code opened} when theirs was the join that opened it. */
    public static void lobbyJoined(ServerPlayer player, RaidDefinition definition, UUID lobbyId, boolean opened, int joinedCount) {
        guard("lobby_join", () -> {
            String name = player.getGameProfile().getName();
            sink.tally(player.getUUID(), name, t -> {
                t.add("lobby.joined").add(Stats.key("lobby", "joined_by_tier", tier(definition.rarityTier())));
                if (opened) t.add("lobby.opened");
            });
            sink.event("lobby_join", player.getUUID(), name, e -> {
                e.addProperty("lobby", lobbyId.toString());
                e.addProperty("definition", id(definition.id()));
                e.addProperty("tier", tier(definition.rarityTier()));
                e.addProperty("opened", opened);
                e.addProperty("joined", joinedCount);
            });
        });
    }

    /** A lobby closed: it started a raid, or it was cancelled (and why). {@code waitedSeconds} is open to close. */
    public static void lobbyClosed(RaidDefinition definition, UUID lobbyId, String result, Collection<UUID> optedIn, int eligible, long waitedSeconds) {
        guard("lobby_close", () -> {
            sink.tallyServer(t -> t.add(Stats.key("lobbies", result)));
            if (!"started".equals(result)) for (UUID p : optedIn) sink.tally(p, name(p), t -> t.add(Stats.key("lobby", result)));
            sink.event("lobby_close", e -> {
                e.addProperty("lobby", lobbyId.toString());
                e.addProperty("definition", id(definition.id()));
                e.addProperty("tier", tier(definition.rarityTier()));
                e.addProperty("result", result);
                e.addProperty("optedIn", optedIn.size());
                e.addProperty("eligible", eligible);
                e.addProperty("waitedSeconds", waitedSeconds);
                e.add("players", uuids(optedIn));
            });
        });
    }

    // ------------------------------------------------------------------ raids

    public static void raidStarted(RaidDefinition definition, UUID lobbyId, String bossSpecies, int bossLevel, boolean renowned,
                                   List<ServerPlayer> players) {
        guard("raid_start", () -> {
            String tier = tier(definition.rarityTier());
            for (ServerPlayer p : players) {
                sink.tally(p.getUUID(), p.getGameProfile().getName(), t -> t.add("raids.started").add(Stats.key("raids", "started_by_tier", tier))
                        .add(Stats.key("raids", "started_by_boss", bossSpecies)).last("raids.last_started_at", System.currentTimeMillis())
                        .max("raids.largest_party", players.size()));
            }
            sink.tallyServer(t -> t.add("raids.started").add(Stats.key("raids", "started_by_tier", tier)));
            sink.event("raid_start", e -> {
                e.addProperty("lobby", lobbyId.toString());
                e.addProperty("definition", id(definition.id()));
                e.addProperty("tier", tier);
                e.addProperty("boss", bossSpecies);
                e.addProperty("bossLevel", bossLevel);
                e.addProperty("renowned", renowned);
                JsonArray party = new JsonArray();
                for (ServerPlayer p : players) {
                    JsonObject row = new JsonObject();
                    row.addProperty("player", p.getUUID().toString());
                    row.addProperty("name", p.getGameProfile().getName());
                    party.add(row);
                }
                e.add("players", party);
            });
        });
    }

    /**
     * A raid ended. {@code damage} is each player's {@link com.cobbleraids.reward.ContributionMath Contribution} in hit
     * points; the share of the total is logged with it. {@code mode} is {@code duel} or {@code party}.
     */
    public static void raidEnded(ResourceLocation definitionId, RaidRarityTier tierOf, boolean won, Collection<UUID> players,
                                 Map<UUID, Float> damage, int seconds, boolean renowned, String mode) {
        guard("raid_end", () -> {
            String tier = tier(tierOf);
            String outcome = won ? "won" : "lost";
            double total = damage.values().stream().filter(d -> d != null && d > 0f).mapToDouble(Float::doubleValue).sum();
            for (UUID p : players) {
                long dealt = Math.round(damage.getOrDefault(p, 0f));
                sink.tally(p, name(p), t -> {
                    t.add(Stats.key("raids", outcome)).add(Stats.key("raids", outcome + "_by_tier", tier)).add("raids.combat_seconds", seconds)
                            .add("raids.damage", dealt).max("raids.best_damage", dealt);
                    if (won) t.min("raids.fastest_win_seconds", seconds).add(renowned ? "raids.renowned_won" : "raids.ordinary_won");
                    if (dealt <= 0) t.add("raids.no_damage");
                });
            }
            sink.tallyServer(t -> t.add(Stats.key("raids", outcome)).add(Stats.key("raids", outcome + "_by_tier", tier)).add("raids.combat_seconds", seconds));
            sink.event("raid_end", e -> {
                e.addProperty("definition", id(definitionId));
                e.addProperty("tier", tier);
                e.addProperty("outcome", outcome);
                e.addProperty("mode", mode);
                e.addProperty("seconds", seconds);
                e.addProperty("renowned", renowned);
                JsonArray rows = new JsonArray();
                for (UUID p : players) {
                    float d = damage.getOrDefault(p, 0f);
                    JsonObject row = new JsonObject();
                    row.addProperty("player", p.toString());
                    row.addProperty("name", name(p));
                    row.addProperty("damage", Math.round(d));
                    row.addProperty("share", total <= 0 ? 0 : Math.round(d / total * 1000.0) / 10.0);
                    rows.add(row);
                }
                e.add("players", rows);
            });
        });
    }

    /** A player left a raid before it ended (withdrew, disconnected for good, or fled). */
    public static void left(UUID player, ResourceLocation definitionId, String why) {
        guard("raid_left", () -> {
            String name = name(player);
            sink.tally(player, name, t -> t.add("raids.left_early"));
            sink.event("raid_left", player, name, e -> { e.addProperty("definition", id(definitionId)); e.addProperty("why", why); });
        });
    }

    /** One of a player's duels in a duel raid ended: their copy fell ({@code won}), they were knocked out, or they ran out of time. */
    public static void duelEnded(UUID player, ResourceLocation definitionId, String outcome) {
        guard("duel_end", () -> sink.tally(player, name(player), t -> t.add(Stats.key("duels", outcome)).add("duels.total")));
    }

    // ------------------------------------------------------------------ battles (raid battles only)

    public static void battleTurns(Collection<UUID> players, int turns, boolean won) {
        guard("battle_turns", () -> {
            for (UUID p : players) sink.tally(p, name(p), t -> t.add("battles.turns", turns).add(won ? "battles.won" : "battles.lost").max("battles.longest_turns", turns));
        });
    }

    public static void ownFainted(UUID player, String species) {
        guard("fainted", () -> sink.tally(player, name(player), t -> t.add("battles.own_fainted").add(Stats.key("battles", "fainted_species", species))));
    }

    /** {@code mega}, {@code tera} or {@code zmove}. */
    public static void battleMechanic(UUID player, String mechanic, String species) {
        guard("mechanic", () -> {
            String name = name(player);
            sink.tally(player, name, t -> t.add(Stats.key("battles", mechanic)));
            sink.event("battle_" + mechanic, player, name, e -> e.addProperty("species", species));
        });
    }

    // ------------------------------------------------------------------ rewards

    public static void rewardClaimed(ServerPlayer player, PendingRaidReward pending, String choiceId, RewardGrantResult result) {
        guard("reward", () -> {
            String name = player.getGameProfile().getName();
            String tier = tier(pending.rarityTier());
            List<RaidDefinition.RewardItem> items = new java.util.ArrayList<>();
            items.addAll(result.baseItems());
            items.addAll(result.chanceItemsGranted());
            items.addAll(result.contributionBonusItems());
            sink.tally(player.getUUID(), name, t -> {
                t.add("rewards.claimed").add(Stats.key("rewards", "claimed_by_tier", tier));
                if (choiceId != null) t.add(Stats.key("rewards", "choice", choiceId));
                t.add("rewards.raid_points", result.raidPointsGranted());
                if (result.paidCurrency()) t.add("rewards.currency", result.currencyGranted().min(java.math.BigInteger.valueOf(Long.MAX_VALUE)).longValue());
                t.add("rewards.chance_items", result.chanceItemsGranted().size()).add("rewards.contribution_items", result.contributionBonusItems().size());
                for (RaidDefinition.RewardItem item : items) countItem(t, item);
            });
            sink.event("reward", player.getUUID(), name, e -> {
                e.addProperty("raid", pending.raidId().toString());
                e.addProperty("definition", id(pending.definitionId()));
                e.addProperty("tier", tier);
                if (choiceId != null) e.addProperty("choice", choiceId);
                e.addProperty("contribution", Math.round(pending.contributionPercentage() * 10.0) / 10.0);
                e.addProperty("bonusRolls", pending.contributionBonusRolls());
                e.addProperty("renowned", pending.renowned());
                e.addProperty("raidPoints", result.raidPointsGranted());
                e.addProperty("currency", result.currencyGranted().toString());
                e.add("base", items(result.baseItems()));
                e.add("chance", items(result.chanceItemsGranted()));
                e.add("bonus", items(result.contributionBonusItems()));
            });
        });
    }

    /** Every item by id, and raid keys and key fragments as their own counters, since they are the progression players chase. */
    static void countItem(Tally t, RaidDefinition.RewardItem item) {
        itemStats(item.item(), item.amount()).forEach(t::add);
    }

    /** The counters one granted stack adds: {@code rewards.items.<id>}, plus {@code keys.*} for a raid key or a key fragment. */
    static Map<String, Long> itemStats(ResourceLocation item, int amount) {
        Map<String, Long> out = new java.util.LinkedHashMap<>();
        String path = item.getPath();
        out.put(Stats.key("rewards", "items", item.toString()), (long) amount);
        if (!"cobbleraids".equals(item.getNamespace())) return out;
        if (path.endsWith(FRAGMENT)) {
            out.put("keys.fragments_earned", (long) amount);
            out.put(Stats.key("keys", "fragments_earned", path.substring(0, path.length() - FRAGMENT.length())), (long) amount);
        } else if (path.endsWith(KEY)) {
            out.put("keys.earned", (long) amount);
            out.put(Stats.key("keys", "earned", path.substring(0, path.length() - KEY.length())), (long) amount);
        }
        return out;
    }

    private static final String FRAGMENT = "_raid_key_fragment", KEY = "_raid_key";

    private static JsonArray items(List<RaidDefinition.RewardItem> items) {
        JsonArray out = new JsonArray();
        for (RaidDefinition.RewardItem item : items) out.add(item.item() + "x" + item.amount());
        return out;
    }

    // ------------------------------------------------------------------ Raid Points

    public static void pointsEarned(UUID player, int points) {
        guard("points", () -> sink.tally(player, name(player), t -> t.add("points.earned", points).add("points.awards")));
    }

    // ------------------------------------------------------------------ Raid Shop

    /** Every purchase attempt, bought or refused, with the balance before it. */
    public static void shopPurchase(ServerPlayer player, String entryId, ShopEntry entry, ShopPurchaseResult result, long balanceBefore) {
        guard("shop", () -> {
            String name = player.getGameProfile().getName();
            boolean bought = result.success();
            String outcome = result.name().toLowerCase(Locale.ROOT);
            sink.tally(player.getUUID(), name, t -> {
                if (bought) {
                    t.add("shop.purchases").add(Stats.key("shop", "bought", entryId)).add("shop.points_spent", entry == null ? 0 : entry.cost())
                            .max("shop.biggest_purchase", entry == null ? 0 : entry.cost()).last("shop.last_purchase_at", System.currentTimeMillis());
                    if (entry != null && entry.isPokemon()) t.add("shop.pokemon_bought");
                    if (result == ShopPurchaseResult.BOUGHT_TO_PC) t.add("shop.bought_to_pc");
                } else {
                    t.add("shop.refused").add(Stats.key("shop", "refused", outcome));
                }
            });
            if (bought) sink.tallyServer(t -> t.add("shop.purchases").add("shop.points_spent", entry == null ? 0 : entry.cost()).add(Stats.key("shop", "bought", entryId)));
            sink.event(bought ? "shop_purchase" : "shop_refused", player.getUUID(), name, e -> {
                e.addProperty("entry", entryId);
                e.addProperty("result", outcome);
                e.addProperty("balanceBefore", balanceBefore);
                if (entry != null) {
                    e.addProperty("cost", entry.cost());
                    e.addProperty("kind", entry.isPokemon() ? "pokemon" : "item");
                    if (entry.isPokemon()) e.addProperty("species", entry.pokemon().species());
                    else {
                        e.addProperty("item", entry.item().itemId());
                        e.addProperty("count", entry.item().count());
                    }
                }
            });
        });
    }

    // ------------------------------------------------------------------ Raid Capture Protocol

    public static void captureChoice(UUID player, String species, boolean attempt) {
        guard("capture_choice", () -> sink.tally(player, name(player), t -> t.add(attempt ? "capture.attempts" : "capture.declined")));
    }

    public static void captureResult(UUID player, String species, boolean caught, double chance, double throwScore, boolean shiny, String tierName) {
        guard("capture_result", () -> {
            String name = name(player);
            sink.tally(player, name, t -> {
                t.add(caught ? "capture.caught" : "capture.escaped");
                if (caught && shiny) t.add("capture.shiny");
                if (throwScore >= 0.999) t.add("capture.perfect_throws");
            });
            sink.event("capture", player, name, e -> {
                e.addProperty("species", species);
                e.addProperty("tier", tierName);
                e.addProperty("caught", caught);
                e.addProperty("chance", Math.round(chance * 1000.0) / 10.0);
                e.addProperty("throw", Math.round(throwScore * 100.0) / 100.0);
                e.addProperty("shiny", shiny);
            });
        });
    }

    // ------------------------------------------------------------------ World Boss

    public static void worldBossEnded(String definitionId, boolean defeated, Map<UUID, Float> damage, float totalDamage) {
        guard("world_boss", () -> {
            String outcome = defeated ? "defeated" : "escaped";
            for (Map.Entry<UUID, Float> entry : damage.entrySet()) {
                long dealt = Math.round(entry.getValue() == null ? 0f : entry.getValue());
                sink.tally(entry.getKey(), name(entry.getKey()), t -> t.add("world_boss.fought").add(Stats.key("world_boss", outcome))
                        .add("world_boss.damage", dealt).max("world_boss.best_damage", dealt));
            }
            sink.tallyServer(t -> t.add(Stats.key("world_boss", outcome)));
            sink.event("world_boss_end", e -> {
                e.addProperty("definition", definitionId);
                e.addProperty("outcome", outcome);
                e.addProperty("totalDamage", Math.round(totalDamage));
                JsonObject rows = new JsonObject();
                damage.forEach((p, d) -> rows.addProperty(p.toString(), Math.round(d == null ? 0f : d)));
                e.add("damage", rows);
            });
        });
    }

    public static void worldBossJoined(ServerPlayer player) {
        guard("world_boss_join", () -> sink.tally(player.getUUID(), player.getGameProfile().getName(), t -> t.add("world_boss.joined")));
    }
}
