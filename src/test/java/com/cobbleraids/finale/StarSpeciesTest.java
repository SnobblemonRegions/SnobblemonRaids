package com.cobbleraids.finale;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** A species Cobblemon has no model for shows as a green doll. The finale's first star was one, and nobody saw it before the game did. */
class StarSpeciesTest {

    private static JsonObject read(InputStream in) {
        return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    /** Cobblemon's own entry, from the very version this mod is built against. */
    private static JsonObject species(String name) throws IOException {
        List<String> folders = new java.util.ArrayList<>(List.of("generation7b", "generation8a"));
        for (int generation = 1; generation <= 9; generation++) folders.add("generation" + generation);
        for (String folder : folders) {
            try (InputStream in = StarSpeciesTest.class.getResourceAsStream("/data/cobblemon/species/" + folder + "/" + name + ".json")) {
                if (in != null) return read(in);
            }
        }
        return null;
    }

    private static boolean implemented(String name) throws IOException {
        JsonObject found = species(name);
        assertNotNull(found, name + " is not a species of Cobblemon");
        return found.has("implemented") && found.get("implemented").getAsBoolean();
    }

    @Test
    @DisplayName("every star of the story and the finale has a model")
    void starsHaveModels() throws IOException {
        int checked = 0;
        try (var files = Files.list(Path.of("src/main/resources/data/cobbleraids/raids"))) {
            for (Path file : files.toList()) {
                String name = file.getFileName().toString();
                if (!name.startsWith("star_") && !name.startsWith("tiny_crater_")) continue;
                String species = JsonParser.parseString(Files.readString(file)).getAsJsonObject().get("species").getAsString();
                assertTrue(implemented(species.substring(species.indexOf(':') + 1)), name + ": Cobblemon has no model for " + species);
                checked++;
            }
        }
        assertTrue(checked >= 3, "the finale's star, the Star Lesson and the Tiny Crater, was " + checked);
    }

    @Test
    @DisplayName("the check would have caught the first star, and Minior has the two looks the finale uses")
    void theCheckWorks() throws IOException {
        assertFalse(implemented("jirachi"));
        String minior = species("minior").toString();
        assertTrue(minior.contains("\"meteor-form\"") && minior.contains("\"yellow-core\""));
    }
}
