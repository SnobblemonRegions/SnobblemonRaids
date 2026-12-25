package com.cobbleraids.story;

import com.cobbleraids.RaidLog;
import com.cobbleraids.raid.PartnerMethod;
import java.lang.reflect.Method;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Where CobbleTowers built the tiny crater in the hub, for a fight whose place nobody has set, and where Tamsin stands. Reached by reflection: that mod is optional, and
 * an older one has no such place. A place in story.json always comes first.
 */
final class HubPlace {
    private static final String CLASS = "com.cobbletowers.season.SeasonHub";
    private static boolean resolved;
    private static Method place;
    private static Method world;

    private HubPlace() {}

    static StoryConfig.Place crater() { return at("crater"); }

    /** Tamsin is drawn for the players and is no entity of the server, so nobody finds her by looking for one. Null without her. */
    static StoryConfig.Place tamsin() { return at("tamsin"); }

    private static StoryConfig.Place at(String id) {
        if (!resolve()) return null;
        try {
            double[] at = (double[]) place.invoke(null, id);
            String dimension = (String) world.invoke(null);
            return at == null || at.length < 3 || dimension == null ? null : new StoryConfig.Place(dimension, at[0], at[1], at[2], 0f);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            place = null;   // once is enough
            RaidLog.warn("A place in the hub could not be read from CobbleTowers, set the crater's with /cobbleraids story place: {}", ex.toString());
            return null;
        }
    }

    private static boolean resolve() {
        if (!resolved) {
            resolved = true;
            if (FabricLoader.getInstance().isModLoaded("cobbletowers")) {
                world = PartnerMethod.find("CobbleTowers", CLASS, "placeWorld");
                place = world == null ? null : PartnerMethod.find("CobbleTowers", CLASS, "place", String.class);
            }
        }
        return place != null;
    }
}
