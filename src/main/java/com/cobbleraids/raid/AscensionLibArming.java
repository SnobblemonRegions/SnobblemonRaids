package com.cobbleraids.raid;

import com.cobbleraids.RaidLog;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Lets AscensionLib's battle effects act in an ordinary raid: the boss is declared as an enemy of its own encounter and the
 * players' battle is armed for it just before the battle starts.
 *
 * <p>Reached by reflection, for the reason {@code AscensionShopHook} is: the library is optional and must not become a build
 * dependency. The contract is four static methods on {@code com.ascensionlib.AscensionEncounters} taking only {@code java.*}
 * types. Nothing here can stop a raid: a failure is logged and the raid simply fights natively.
 *
 * <p>Only an ordinary raid is handled. A raid another mod owns (CobbleTowers) arms its own battle, with its own encounter, so
 * arming it again here would replace that.
 */
public final class AscensionLibArming {

    private static final String MOD_ID = "ascensionlib";
    private static final String CLASS = "com.ascensionlib.AscensionEncounters";
    /** A raid boss is the library's top enemy tier; its reveal is shared with the whole party. */
    private static final String BOSS_TIER = "boss";

    private static boolean resolved;
    private static Method declare;
    private static Method arm;
    private static Method disarm;
    private static Method end;
    /** Optional: an older library without raid attunement still arms battles. */
    private static Method settleAttunement;
    /** Optional (balance phase 1+): Threat bands and share-based raid pay. */
    private static Method threatEnabled;
    private static Method settleRaid;
    private static Method settleMeteor;
    /** Optional (season 1): the same with each fighter's level cap. */
    private static Method settleMeteorByCap;
    /** Optional: whether the library has a store open for this world; an older one is taken to have. */
    private static Method store;

    private AscensionLibArming() {}

    /** False only while the library is installed and has no store open for this world (not started yet, or it refused the file). */
    public static boolean storeReady() {
        if (!resolve() || store == null) return true;
        try {
            return !(store.invoke(null) instanceof java.util.Optional<?> open) || open.isPresent();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            return true;   // the payout itself will say what is wrong
        }
    }

    /** An ordinary raid is always armed; an owned encounter only when its policy asks. */
    static boolean wanted(RaidSession.Ownership ownership) {
        return ownership == null || ownership.policy().ascensionEffects();
    }

    /** One encounter per boss spawn: the boss Pokemon's UUID is unique and never reused. */
    static String encounterId(UUID bossPokemonId) {
        return "raid:" + bossPokemonId;
    }

    /**
     * Balance phase 3: the Threat band a raid tier fights at (starter II, powerhouse IV, legendary V, mythical VI; the world
     * boss is VII, see {@link #WORLD_BOSS_THREAT}).
     */
    public static int threatFor(com.cobbleraids.config.RaidRarityTier tier) {
        return switch (tier) {
            case STARTER -> 2;
            case POWERHOUSE -> 4;
            case LEGENDARY -> 5;
            case MYTHICAL -> 6;
        };
    }

    public static final int WORLD_BOSS_THREAT = 7;

    /** The Threat of the duel being started now, or 0 for its boss's own; see {@link #withThreat}. */
    private static int pinnedThreat;

    /** Runs {@code start} with the battle it builds declared at {@code threat} instead of its tier's. Server thread only. */
    public static <T> T withThreat(int threat, java.util.function.Supplier<T> start) {
        int before = pinnedThreat;
        pinnedThreat = threat;
        try {
            return start.get();
        } finally {
            pinnedThreat = before;
        }
    }

    static int duelThreat(int ofTier) { return pinnedThreat > 0 ? pinnedThreat : ofTier; }

    /** The enemy tier to declare: {@code threat_N} while the library's Threat system is on, the old {@code boss} otherwise. */
    static String enemyTier(int threat) {
        return threat > 0 && threatOn() ? "threat_" + threat : BOSS_TIER;
    }

    /** Whether the library is new enough to have Threat and has it switched on. */
    public static boolean threatOn() {
        if (!resolve() || threatEnabled == null) return false;
        try {
            return Boolean.TRUE.equals(threatEnabled.invoke(null));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            return false;
        }
    }

    /** Declares the boss and arms the battle for it. Pair with {@link #disarm}. Returns whether the battle is armed. */
    static boolean declareAndArm(Collection<UUID> players, UUID bossPokemonId, String speciesId, int level) {
        return declareAndArm(players, bossPokemonId, speciesId, level, 0);
    }

    /** As above at a Threat band (0: the legacy boss tier). */
    static boolean declareAndArm(Collection<UUID> players, UUID bossPokemonId, String speciesId, int level, int threat) {
        if (!resolve()) return false;
        String encounter = encounterId(bossPokemonId);
        try {
            Object status = declare.invoke(null, encounter, players, 0, enemyTier(threat), true, null, speciesId, level);
            if (!"DECLARED".equals(String.valueOf(status))) return false; // DISABLED (no world) or unknown species: fight natively
            arm.invoke(null, players, encounter);
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            RaidLog.error("Arming the raid battle of " + speciesId + " for ascension effects failed; it fights natively", ex);
            return false;
        }
    }

    static void disarm(Collection<UUID> players) {
        if (!resolve()) return;
        try {
            disarm.invoke(null, players);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            RaidLog.error("Disarming the raid battle for ascension effects failed", ex);
        }
    }

    /**
     * A won ordinary raid: every victor's party earns attunement toward promotion. The library pays no materials for it (Raids keeps
     * its own rewards) and counts it once per raid and Pokemon, so a repeat changes nothing. Players who are offline miss it.
     */
    public static void settleVictory(UUID bossPokemonId, Collection<UUID> victors) {
        if (!resolve() || settleAttunement == null) return;
        try {
            settleAttunement.invoke(null, encounterId(bossPokemonId), "VICTORY", victors);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            RaidLog.error("Awarding raid attunement through AscensionLib failed", ex);
        }
    }

    /**
     * Balance phase 3: a won raid paid by damage share (Apex Shards, attunement and dust from the library's raid bands). Falls back
     * to {@link #settleVictory(UUID, Collection)} when the library has no {@code settleRaid}. {@code damage} is each victor's
     * contribution; it is turned into shares of 1 here.
     */
    public static void settleVictory(String encounterId, String tierId, Map<UUID, ? extends Number> damage, Collection<UUID> victors,
                                     Runnable fallback) {
        if (!resolve()) return;
        if (settleRaid == null) {
            fallback.run();
            return;
        }
        Map<UUID, Double> shares = new java.util.LinkedHashMap<>();
        com.cobbleraids.reward.ContributionMath.percentages(damage, victors).forEach((id, pct) -> shares.put(id, pct / 100.0));
        try {
            settleRaid.invoke(null, encounterId, "VICTORY", tierId, shares);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            RaidLog.error("Paying the raid through AscensionLib failed", ex);
        }
    }

    /**
     * A defeated meteor boss paid through AscensionLib: Star Cores (and now and then Voidglass) by the meteor's size and each fighter's share of the
     * damage. Returns what the library answered per player ({@code GRANTED}, {@code ALREADY_GRANTED}, {@code TOO_SMALL} and so on); empty when the
     * library is not installed or has no {@code settleMeteor}, in which case nothing is paid. Null when the call failed: ask again.
     */
    public static Map<UUID, String> settleMeteor(String encounterId, String size, Map<UUID, ? extends Number> damage) {
        if (!resolve() || settleMeteor == null) return Map.of();
        Map<UUID, Double> shares = new java.util.LinkedHashMap<>();
        com.cobbleraids.reward.ContributionMath.percentages(damage, damage.keySet()).forEach((id, pct) -> shares.put(id, pct / 100.0));
        try {
            @SuppressWarnings("unchecked")
            Map<UUID, String> answer = (Map<UUID, String>) settleMeteor.invoke(null, encounterId, size, shares);
            return answer == null ? Map.of() : answer;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            RaidLog.error("Paying the meteor through AscensionLib failed", ex);
            return null;
        }
    }

    /**
     * As above by the season's rules: {@code caps} is each fighter's level cap at their first join and {@code fought} those who fought for long
     * enough, for the pay of players below {@link com.cobbleraids.worldboss.MeteorFighters#FULL_CAP}. A library without that form pays only the
     * others, by the old one: it would give a low player what is meant for level 100.
     */
    public static Map<UUID, String> settleMeteor(String encounterId, String size, Map<UUID, ? extends Number> damage, Map<UUID, Integer> caps,
                                                 Collection<UUID> fought) {
        if (!resolve()) return Map.of();
        if (settleMeteorByCap == null) {
            Map<UUID, Number> full = new java.util.LinkedHashMap<>();
            damage.forEach((id, amount) -> {
                if (caps.getOrDefault(id, 0) >= com.cobbleraids.worldboss.MeteorFighters.FULL_CAP) full.put(id, amount);
            });
            return full.isEmpty() ? Map.of() : settleMeteor(encounterId, size, full);
        }
        Map<UUID, Double> shares = new java.util.LinkedHashMap<>();
        com.cobbleraids.reward.ContributionMath.percentages(damage, damage.keySet()).forEach((id, pct) -> shares.put(id, pct / 100.0));
        try {
            @SuppressWarnings("unchecked")
            Map<UUID, String> answer = (Map<UUID, String>) settleMeteorByCap.invoke(null, encounterId, size, shares, caps, fought);
            return answer == null ? Map.of() : answer;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            RaidLog.error("Paying the meteor through AscensionLib failed", ex);
            return null;
        }
    }

    /** The ordinary raid's form of the above. */
    public static void settleVictory(UUID bossPokemonId, com.cobbleraids.config.RaidRarityTier tier, Map<UUID, ? extends Number> damage,
                                     Collection<UUID> victors) {
        settleVictory(encounterId(bossPokemonId), tier.serializedName(), damage, victors, () -> settleVictory(bossPokemonId, victors));
    }

    /**
     * Balance phase 3, for duel raids: declares the raid's boss once for every player, keyed by the lobby boss's Pokemon. Each duel
     * then arms its one player with {@link #arm} just before its battle starts. Returns whether the boss was declared.
     */
    public static boolean declare(Collection<UUID> players, UUID bossPokemonId, String speciesId, int level, int threat) {
        if (!resolve()) return false;
        try {
            Object status = declare.invoke(null, encounterId(bossPokemonId), players, 0, enemyTier(threat), true, null, speciesId, level);
            return "DECLARED".equals(String.valueOf(status));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            RaidLog.error("Declaring the duel raid of " + speciesId + " to AscensionLib failed; it fights natively", ex);
            return false;
        }
    }

    /** Arms the next battle of {@code players} for a boss already {@link #declare declared}. Pair with {@link #disarmAll}. */
    public static void arm(Collection<UUID> players, UUID bossPokemonId) {
        if (!resolve()) return;
        try {
            arm.invoke(null, players, encounterId(bossPokemonId));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            RaidLog.error("Arming a duel for ascension effects failed; it fights natively", ex);
        }
    }

    public static void disarmAll(Collection<UUID> players) { disarm(players); }

    public static void endEncounter(UUID bossPokemonId) { end(bossPokemonId); }

    /** The raid is over: the library forgets the boss and every reveal. Safe to repeat. */
    static void end(UUID bossPokemonId) {
        if (!resolve()) return;
        try {
            end.invoke(null, encounterId(bossPokemonId));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            RaidLog.error("Ending the raid's ascension encounter failed", ex);
        }
    }

    private static boolean resolve() {
        if (!resolved) {
            resolved = true;
            if (!FabricLoader.getInstance().isModLoaded(MOD_ID)) return false;
            try {
                Class<?> encounters = Class.forName(CLASS);
                declare = encounters.getMethod("declareEnemy", String.class, Collection.class, int.class, String.class,
                        boolean.class, String.class, String.class, int.class);
                arm = encounters.getMethod("armBattle", Collection.class, String.class);
                disarm = encounters.getMethod("disarmBattle", Collection.class);
                end = encounters.getMethod("end", String.class);
                try {
                    settleAttunement = Class.forName("com.ascensionlib.AscensionRewards")
                            .getMethod("settleRaidAttunement", String.class, String.class, Collection.class);
                } catch (ReflectiveOperationException ignored) {
                    settleAttunement = null;
                }
                try {
                    threatEnabled = encounters.getMethod("threatEnabled");
                    settleRaid = Class.forName("com.ascensionlib.AscensionRewards")
                            .getMethod("settleRaid", String.class, String.class, String.class, Map.class);
                } catch (ReflectiveOperationException ignored) {
                    threatEnabled = null;
                    settleRaid = null;
                }
                try {
                    settleMeteor = Class.forName("com.ascensionlib.AscensionRewards")
                            .getMethod("settleMeteor", String.class, String.class, Map.class);
                } catch (ReflectiveOperationException ignored) {
                    settleMeteor = null;   // an older library: meteors still pay the raid reward, just no cores
                }
                try {
                    settleMeteorByCap = Class.forName("com.ascensionlib.AscensionRewards")
                            .getMethod("settleMeteor", String.class, String.class, Map.class, Map.class, Collection.class);
                } catch (ReflectiveOperationException ignored) {
                    settleMeteorByCap = null;
                }
                try {
                    store = Class.forName("com.ascensionlib.AscensionApi").getMethod("store");
                } catch (ReflectiveOperationException ignored) {
                    store = null;
                }
            } catch (ReflectiveOperationException | LinkageError ex) {
                declare = null;
                arm = null;
                disarm = null;
                end = null;
                RaidLog.error("AscensionLib is installed but " + CLASS + " does not match what CobbleRaids expects, "
                        + "so raid bosses fight natively", ex);
            }
        }
        return declare != null;
    }
}
