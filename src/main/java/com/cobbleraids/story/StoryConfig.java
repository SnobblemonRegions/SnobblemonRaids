package com.cobbleraids.story;

import com.cobbleraids.config.Json;
import com.google.gson.JsonObject;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * {@code config/cobbleraids/story.json}: which private story fights exist, where each stands and how kind it is. Nothing here runs by itself; a
 * fight only happens when {@link PrivateFight#start} is called for a player.
 */
public record StoryConfig(boolean enabled, Map<String, Fight> fights) {

    public static final String FILE_NAME = "story.json";
    public static final String TINY_CRATER = "tiny_crater_cleffa";

    /** Where the opponent stands and which way it looks. */
    public record Place(String dimension, double x, double y, double z, float yaw) {
        public Place {
            Objects.requireNonNull(dimension, "dimension");
            if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z) || !Float.isFinite(yaw))
                throw new IllegalArgumentException("place must be ordinary numbers");
        }
    }

    /**
     * @param definition       the raid definition that gives species, level, moves and health
     * @param place            null: the crater in CobbleTowers' hub, or without one a few blocks in front of the player
     * @param cannotBeLost     damage is kept between tries and the {@code lossesToWin}th loss is a win
     * @param healTeam         heal the player's team when nobody in it can fight
     * @param autoStartSeconds standing close for this long opens the battle without a click; 0 never does
     */
    public record Fight(String definition, Place place, boolean cannotBeLost, int lossesToWin, boolean healTeam, int autoStartSeconds) {
        public Fight {
            Objects.requireNonNull(definition, "definition");
            if (lossesToWin < 1 || lossesToWin > 20) throw new IllegalArgumentException("losses_to_win must be 1..20");
            if (autoStartSeconds < 0 || autoStartSeconds > 600) throw new IllegalArgumentException("auto_start_seconds must be 0..600");
        }

        Fight at(Place where) {
            return new Fight(definition, where, cannotBeLost, lossesToWin, healTeam, autoStartSeconds);
        }
    }

    public StoryConfig {
        fights = Collections.unmodifiableMap(new LinkedHashMap<>(fights));
    }

    public static StoryConfig defaults() {
        return new StoryConfig(true, Map.of(TINY_CRATER, tinyCrater()));
    }

    private static Fight tinyCrater() {
        return new Fight("cobbleraids:" + TINY_CRATER, null, true, 3, true, 10);
    }

    public StoryConfig withPlace(String fightId, Place place) {
        Map<String, Fight> changed = new LinkedHashMap<>(fights);
        changed.computeIfPresent(fightId, (id, fight) -> fight.at(place));
        return new StoryConfig(enabled, changed);
    }

    public static StoryConfig fromJson(JsonObject root) {
        Map<String, Fight> fights = new LinkedHashMap<>();
        // The prologue needs its crater, so a file without it gets it back rather than a season that stops at minute five.
        fights.put(TINY_CRATER, tinyCrater());
        JsonObject listed = Json.object(root, "fights");
        for (String id : listed.keySet()) {
            JsonObject fight = Json.object(listed, id);
            fights.put(id, new Fight(Json.string(fight, "definition", "cobbleraids:" + id), place(fight),
                    Json.bool(fight, "cannot_be_lost", true), Json.integer(fight, "losses_to_win", 3),
                    Json.bool(fight, "heal_team", true), Json.integer(fight, "auto_start_seconds", 10)));
        }
        return new StoryConfig(Json.bool(root, "enabled", true), fights);
    }

    private static Place place(JsonObject fight) {
        if (!fight.has("place") || !fight.get("place").isJsonObject()) return null;
        JsonObject place = fight.getAsJsonObject("place");
        for (String key : new String[] {"x", "y", "z"}) {
            if (!place.has(key)) throw new IllegalArgumentException("place needs " + key);
        }
        return new Place(Json.string(place, "dimension", "minecraft:overworld"), place.get("x").getAsDouble(),
                place.get("y").getAsDouble(), place.get("z").getAsDouble(), (float) Json.decimal(place, "yaw", 0.0));
    }

    public JsonObject toJson() {
        JsonObject root = new JsonObject();
        root.addProperty("enabled", enabled);
        JsonObject listed = new JsonObject();
        fights.forEach((id, fight) -> {
            JsonObject json = new JsonObject();
            json.addProperty("definition", fight.definition());
            if (fight.place() != null) {
                JsonObject place = new JsonObject();
                place.addProperty("dimension", fight.place().dimension());
                place.addProperty("x", fight.place().x());
                place.addProperty("y", fight.place().y());
                place.addProperty("z", fight.place().z());
                place.addProperty("yaw", fight.place().yaw());
                json.add("place", place);
            }
            json.addProperty("cannot_be_lost", fight.cannotBeLost());
            json.addProperty("losses_to_win", fight.lossesToWin());
            json.addProperty("heal_team", fight.healTeam());
            json.addProperty("auto_start_seconds", fight.autoStartSeconds());
            listed.add(id, json);
        });
        root.add("fights", listed);
        return root;
    }
}
