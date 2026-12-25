package com.cobbleraids.finale;

import com.cobbleraids.RaidLog;
import com.cobbleraids.raid.PartnerMethod;
import java.lang.reflect.Method;
import net.minecraft.server.level.ServerPlayer;

/** Who stands in the hub, as CobbleTowers knows it. Reached by reflection: without that mod nobody does, and there are no finale fights. */
final class FinaleHub {
    private static boolean looked;
    private static Method inHub;

    private FinaleHub() {}

    static boolean contains(ServerPlayer player) {
        if (!looked) {
            looked = true;
            inHub = PartnerMethod.find("CobbleTowers", "com.cobbletowers.season.SeasonHub", "inHub", ServerPlayer.class);
        }
        if (inHub == null) return false;
        try {
            return Boolean.TRUE.equals(inHub.invoke(null, player));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            inHub = null;
            RaidLog.error("CobbleTowers could not say who is in the hub; the finale fights stay closed until a restart", ex);
            return false;
        }
    }
}
