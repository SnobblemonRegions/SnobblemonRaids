package com.cobbleraids.finale;

import com.cobbleraids.RaidLog;
import com.cobbleraids.raid.PartnerMethod;
import java.lang.reflect.Method;
import java.util.Optional;
import java.util.UUID;

/**
 * Who is in a tower run, as CobbleTowers knows it. A run counts the health its team comes with, and may have lent the team, so the finale neither
 * heals nor fields it. Reached by reflection: without that mod nobody is in one.
 */
final class FinaleTower {
    private static final String RUNS = "com.cobbletowers.runtime.TowerRuns";
    private static boolean looked;
    private static boolean failed;
    private static Method forPlayer;

    private FinaleTower() {}

    static boolean climbing(UUID player) {
        if (!looked) {
            looked = true;
            forPlayer = PartnerMethod.find("CobbleTowers", RUNS, "forPlayer", UUID.class);
        }
        if (forPlayer == null) return false;
        try {
            return running(forPlayer.invoke(null, player));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            if (!failed) RaidLog.error("CobbleTowers could not say who is in a tower; nobody counts as climbing while it cannot. Not logged again", ex);
            failed = true;
            return false;
        }
    }

    /** What {@code TowerRuns.forPlayer} answers: the player's run, which stays known for a while after its end. */
    static boolean running(Object answer) throws ReflectiveOperationException {
        if (!(answer instanceof Optional<?> run) || run.isEmpty()) return false;
        return !Boolean.TRUE.equals(run.get().getClass().getMethod("isRetired").invoke(run.get()));
    }
}
