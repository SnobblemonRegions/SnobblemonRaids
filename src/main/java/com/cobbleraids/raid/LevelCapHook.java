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
 * <p>Reached by reflection, as the AscensionLib hooks are: the mod is optional. Without it, or if the call fails, there is no
 * cap and raids are fought as before.
 */
public final class LevelCapHook {

    private static final String CLASS = "com.floye.LevelCapService";

    private static boolean resolved;
    private static Method getCapFor;

    private LevelCapHook() {}

    public static int capFor(ServerPlayer player) {
        if (!resolved) {
            resolved = true;
            try {
                getCapFor = Class.forName(CLASS).getMethod("getCapFor", ServerPlayer.class);
            } catch (ClassNotFoundException absent) {
                getCapFor = null;
            } catch (ReflectiveOperationException | LinkageError ex) {
                RaidLog.error("CobbleLvlCap is installed but its cap cannot be read; raids will not apply it", ex);
            }
        }
        if (getCapFor == null) return LevelCapRules.NONE;
        try {
            return ((Integer) getCapFor.invoke(null, player)).intValue();
        } catch (ReflectiveOperationException | RuntimeException ex) {
            RaidLog.error("Reading the level cap of {} failed; raids will not apply it", player.getGameProfile().getName(), ex);
            getCapFor = null;
            return LevelCapRules.NONE;
        }
    }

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
