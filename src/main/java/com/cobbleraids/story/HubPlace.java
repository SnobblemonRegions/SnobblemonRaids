package com.cobbleraids.story;

import com.cobbleraids.RaidLog;
import java.lang.reflect.Method;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Where CobbleTowers built the tiny crater in the hub, for a fight whose place nobody has set. Reached by reflection: that mod is optional, and
 * an older one has no such place. A place in story.json always comes first.
 */
final class HubPlace {
    private static final String CLASS = "com.cobbletowers.season.SeasonHub";
    private static boolean resolved;
    private static Method place;
    private static Method world;

    private HubPlace() {}

    static StoryConfig.Place crater() {
        if (!resolve()) return null;
        try {
            double[] at = (double[]) place.invoke(null, "crater");
            String dimension = (String) world.invoke(null);
            return at == null || at.length < 3 || dimension == null ? null : new StoryConfig.Place(dimension, at[0], at[1], at[2], 0f);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            place = null;   // once is enough
            RaidLog.warn("The crater's place could not be read from CobbleTowers, set it with /cobbleraids story place: {}", ex.toString());
            return null;
        }
    }

    private static boolean resolve() {
        if (!resolved) {
            resolved = true;
            if (FabricLoader.getInstance().isModLoaded("cobbletowers")) {
                try {
                    Class<?> hub = Class.forName(CLASS);
                    world = hub.getMethod("placeWorld");
                    place = hub.getMethod("place", String.class);
                } catch (ReflectiveOperationException | LinkageError ex) {
                    place = null;
                }
            }
        }
        return place != null;
    }
}
