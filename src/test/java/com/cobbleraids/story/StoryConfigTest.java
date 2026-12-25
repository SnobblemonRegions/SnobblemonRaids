package com.cobbleraids.story;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StoryConfigTest {

    @Test
    @DisplayName("a file written by this version reads back the same, with and without a place")
    void roundTrip() {
        StoryConfig config = StoryConfig.defaults();
        assertEquals(config, StoryConfig.fromJson(config.toJson()));
        StoryConfig placed = config.withPlace(StoryConfig.TINY_CRATER, new StoryConfig.Place("minecraft:hub", 10.5, 64, -3.5, 90));
        assertEquals(placed, StoryConfig.fromJson(placed.toJson()));
        assertEquals(config, placed.withPlace(StoryConfig.TINY_CRATER, null));
    }

    @Test
    @DisplayName("an empty file still has the tiny crater, and it cannot be lost")
    void emptyFile() {
        StoryConfig.Fight crater = StoryConfig.fromJson(new JsonObject()).fights().get(StoryConfig.TINY_CRATER);
        assertTrue(crater.cannotBeLost());
        assertNull(crater.place());
        assertEquals("cobbleraids:tiny_crater_cleffa", crater.definition());
    }

    @Test
    @DisplayName("a place without a number is refused, not guessed")
    void brokenPlace() {
        JsonObject json = JsonParser.parseString("{\"fights\":{\"tiny_crater_cleffa\":{\"place\":{\"x\":1,\"y\":2}}}}").getAsJsonObject();
        assertThrows(IllegalArgumentException.class, () -> StoryConfig.fromJson(json));
    }

    @Test
    @DisplayName("the crater's definition never spawns in the wild and holds one player")
    void definition() throws IOException {
        try (var in = getClass().getResourceAsStream("/data/cobbleraids/raids/tiny_crater_cleffa.json")) {
            JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            assertFalse(json.getAsJsonObject("spawn").get("enabled").getAsBoolean());
            assertEquals(1, json.getAsJsonObject("recruitment").get("max_players").getAsInt());
            assertEquals("cobblemon:cleffa", json.get("species").getAsString());
            assertEquals(5, json.get("level").getAsInt());
        }
    }

    @Test
    @DisplayName("the Star Lesson carries a whole rule and says it, and its definition never spawns in the wild")
    void starLesson() throws IOException {
        StoryConfig.Fight lesson = StoryConfig.fromJson(StoryConfig.defaults().toJson()).fights().get(StoryConfig.STAR_LESSON);
        assertEquals(java.util.List.of("on_grudge", "set_rain"), lesson.stars());
        assertFalse(lesson.rule().isBlank());
        assertTrue(lesson.cannotBeLost());
        try (var in = getClass().getResourceAsStream("/data/cobbleraids/raids/star_lesson_clefable.json")) {
            JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            assertFalse(json.getAsJsonObject("spawn").get("enabled").getAsBoolean());
            assertEquals("cobblemon:clefable", json.get("species").getAsString());
        }
    }

    @Test
    @DisplayName("the methods other mods find by reflection keep their names and types")
    void contract() throws NoSuchMethodException {
        Class<?> api = PrivateFight.class;
        assertEquals(void.class, api.getMethod("start", ServerPlayer.class, String.class, Consumer.class).getReturnType());
        assertEquals(boolean.class, api.getMethod("available").getReturnType());
        assertEquals(String.class, api.getMethod("state", ServerPlayer.class).getReturnType());
        assertEquals(boolean.class, api.getMethod("stop", ServerPlayer.class).getReturnType());
        assertEquals(void.class, api.getMethod("calm", ServerPlayer.class, boolean.class).getReturnType());
        assertEquals(void.class, api.getMethod("guided", ServerPlayer.class, boolean.class).getReturnType());
        assertEquals(double[].class, api.getMethod("opponent", ServerPlayer.class).getReturnType());
        assertEquals(boolean.class, api.getMethod("starLit", ServerPlayer.class).getReturnType());
        assertEquals(void.class, api.getMethod("dismiss", ServerPlayer.class).getReturnType());
    }
}
