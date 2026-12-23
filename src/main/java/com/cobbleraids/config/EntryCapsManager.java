package com.cobbleraids.config;

import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** Loads {@code config/cobbleraids/entry_caps.json}, keeping the last good copy (the defaults at first) if a load fails. */
public final class EntryCapsManager {
    private static final Path PATH = FabricLoader.getInstance().getConfigDir()
            .resolve("cobbleraids").resolve(EntryCaps.FILE_NAME);

    private static volatile EntryCaps current = EntryCaps.defaults();

    private EntryCapsManager() {}

    public static EntryCaps get() { return current; }

    public static synchronized void load() {
        current = JsonFileStore.load(PATH, "entry caps", EntryCaps::defaults, EntryCaps::fromJson, EntryCaps::toJson);
    }
}
