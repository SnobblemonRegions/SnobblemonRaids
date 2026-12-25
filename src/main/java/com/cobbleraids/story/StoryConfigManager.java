package com.cobbleraids.story;

import com.cobbleraids.config.AtomicFiles;
import com.cobbleraids.config.JsonFileStore;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** Loads {@code config/cobbleraids/story.json}, keeping the last good copy if a reload fails. */
public final class StoryConfigManager {
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("cobbleraids").resolve(StoryConfig.FILE_NAME);

    private static volatile StoryConfig current = StoryConfig.defaults();

    private StoryConfigManager() {}

    public static StoryConfig get() { return current; }

    public static synchronized StoryConfig load() {
        StoryConfig config = JsonFileStore.load(PATH, "story config", StoryConfig::defaults, StoryConfig::fromJson, StoryConfig::toJson);
        current = config;
        return config;
    }

    /** Moves a fight and writes the file. The new place counts from the next start. */
    static synchronized void place(String fightId, StoryConfig.Place place) throws IOException {
        StoryConfig changed = current.withPlace(fightId, place);
        AtomicFiles.writeString(PATH, new GsonBuilder().setPrettyPrinting().create().toJson(changed.toJson()));
        current = changed;
    }
}
