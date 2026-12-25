package com.cobbleraids.raid;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobbleraids.RaidLog;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;

/**
 * Reads a player's level cap from CobbleLvlCap ({@code com.floye.LevelCapService.getCapFor}).
 *
 * <p>Reached by reflection, as the AscensionLib hooks are: the mod is optional, and without it there is no cap. When it is installed and a
 * read fails, that player keeps their last cap or counts as the lowest one ({@link LevelCapMemory}): the check is never switched off.
 */
public final class LevelCapHook {

    private static final String CLASS = "com.floye.LevelCapService";

    private static final LevelCapMemory MEMORY = new LevelCapMemory();

    private static volatile UUID pinned;
    private static volatile int pinnedCap;
    private static boolean absent;
    private static Method getCapFor;

    private LevelCapHook() {}

    /**
     * Runs {@code action} with this player's cap taken as {@code cap}, whatever it is by now: a meteor duel is fought with the cap its player
     * joined with. Server thread only, like the battle start it wraps.
     */
    public static <T> T withCap(ServerPlayer player, int cap, java.util.function.Supplier<T> action) {
        UUID before = pinned;
        int capBefore = pinnedCap;
        pinnedCap = cap;
        pinned = player.getUUID();
        try {
            return action.get();
        } finally {
            pinned = before;
            pinnedCap = capBefore;
        }
    }

    /** The player's cap now; {@link LevelCapRules#NONE} only when no level cap mod is installed. */
    public static int capFor(ServerPlayer player) {
        if (player.getUUID().equals(pinned)) return pinnedCap;
        if (absent) return LevelCapRules.NONE;
        if (getCapFor == null) {
            try {
                Class.forName(CLASS, false, LevelCapHook.class.getClassLoader());
            } catch (ClassNotFoundException notInstalled) {
                absent = true;
                return LevelCapRules.NONE;
            } catch (LinkageError broken) {
                // Installed but broken: read() below fails the same way, and the player counts as the lowest cap.
            }
        }
        return MEMORY.read(player.getUUID(), () -> {
            if (getCapFor == null) getCapFor = Class.forName(CLASS).getMethod("getCapFor", ServerPlayer.class);
            return (Integer) getCapFor.invoke(null, player);
        }, System.currentTimeMillis(), (failure, used) -> RaidLog.error("Reading the level cap of {} failed; {} is used for them until it answers",
                player.getGameProfile().getName(), used, failure));
    }

    public static void onServerStopped() { MEMORY.clear(); }

    /** Why this player cannot enter a raid battle on account of the cap, or null when they can. */
    public static String refusal(ServerPlayer player) {
        return refusal(player, capFor(player));
    }

    public static String refusal(ServerPlayer player, int cap) {
        return LevelCapRules.refusal(party(player), cap);
    }

    /** Whether anybody in the party is healthy and within the cap. */
    public static boolean hasFighter(ServerPlayer player) {
        return hasFighter(player, capFor(player));
    }

    public static boolean hasFighter(ServerPlayer player, int cap) {
        return party(player).stream().anyMatch(member -> LevelCapRules.canFight(member, cap));
    }

    private static List<LevelCapRules.Member> party(ServerPlayer player) {
        List<LevelCapRules.Member> members = new ArrayList<>();
        for (Pokemon pokemon : Cobblemon.INSTANCE.getStorage().getParty(player)) {
            members.add(new LevelCapRules.Member(pokemon.getLevel(), pokemon.isFainted()));
        }
        return members;
    }
}
