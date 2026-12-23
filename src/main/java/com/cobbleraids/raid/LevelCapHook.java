package com.cobbleraids.raid;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobbleraids.RaidLog;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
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

    private static boolean absent;
    private static Method getCapFor;

    private LevelCapHook() {}

    /** The player's cap now; {@link LevelCapRules#NONE} only when no level cap mod is installed. */
    public static int capFor(ServerPlayer player) {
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
        return LevelCapRules.refusal(party(player), capFor(player));
    }

    /** Whether anybody in the party is healthy and within the cap. */
    public static boolean hasFighter(ServerPlayer player) {
        int cap = capFor(player);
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
