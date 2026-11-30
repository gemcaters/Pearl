package net.pearl.elyby;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.neoforged.fml.loading.FMLPaths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;

/**
 * "First to join owns the name."
 *
 * Persists lower-cased player names mapped to their claiming UUIDs.
 * Prevents non-Mojang accounts from claiming the username of existing players or admins.
 */
public final class NamePinStore {

    private static final Logger LOGGER = LoggerFactory.getLogger("Pearl/NamePinStore");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type MAP_TYPE = new TypeToken<TreeMap<String, String>>() {}.getType();

    private static final Map<String, String> PINS = new TreeMap<>();
    private static long loadedModified = Long.MIN_VALUE;
    private static boolean initialised = false;

    private NamePinStore() {
    }

    public static Path getFilePath() {
        return FMLPaths.CONFIGDIR.get().resolve("pearl-name-pins.json");
    }

    /**
     * Attempts to claim a username for a UUID.
     *
     * @param name The player username
     * @param uuid The player UUID
     * @return true if the UUID owns this name or newly claimed it; false if already owned by another UUID
     */
    public static synchronized boolean claim(String name, UUID uuid) {
        refresh();

        String key = name.toLowerCase(Locale.ROOT);
        String id = uuid.toString();
        String owner = PINS.get(key);

        if (owner != null && !owner.equalsIgnoreCase(id)) {
            LOGGER.warn("Login refused for {}: name is pinned to UUID {} (attempted by {})", name, owner, id);
            return false;
        }

        boolean changed = false;
        // If this account was renamed, free up previous names
        changed |= PINS.entrySet().removeIf(e -> e.getValue().equalsIgnoreCase(id) && !e.getKey().equals(key));

        if (owner == null) {
            PINS.put(key, id);
            changed = true;
            LOGGER.info("Pinned name '{}' to UUID {}", name, id);
        }

        if (changed) {
            save();
        }
        return true;
    }

    /**
     * Returns the UUID that owns the given username, if claimed.
     */
    public static synchronized Optional<UUID> getOwner(String name) {
        refresh();
        String id = PINS.get(name.toLowerCase(Locale.ROOT));
        if (id == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(UUID.fromString(id));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /**
     * Unpins a username manually.
     */
    public static synchronized boolean unpin(String name) {
        refresh();
        String removed = PINS.remove(name.toLowerCase(Locale.ROOT));
        if (removed != null) {
            save();
            return true;
        }
        return false;
    }

    private static void refresh() {
        Path path = getFilePath();
        if (!Files.exists(path)) {
            if (!initialised) {
                PINS.clear();
                initialised = true;
                loadedModified = Long.MIN_VALUE;
            }
            return;
        }

        try {
            long mtime = Files.getLastModifiedTime(path).toMillis();
            if (mtime == loadedModified && initialised) {
                return;
            }

            try (var reader = Files.newBufferedReader(path)) {
                Map<String, String> loaded = GSON.fromJson(reader, MAP_TYPE);
                PINS.clear();
                if (loaded != null) {
                    PINS.putAll(loaded);
                }
            }
            loadedModified = mtime;
            initialised = true;
        } catch (Exception e) {
            LOGGER.warn("Failed to read {}: {}", path, e.getMessage());
        }
    }

    private static void save() {
        Path path = getFilePath();
        Path tmp = path.resolveSibling(path.getFileName().toString() + ".tmp");
        try {
            Path parent = path.getParent();
            if (parent != null && !Files.exists(parent)) {
                Files.createDirectories(parent);
            }
            try (var writer = Files.newBufferedWriter(tmp)) {
                GSON.toJson(PINS, MAP_TYPE, writer);
            }
            Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            loadedModified = Files.getLastModifiedTime(path).toMillis();
        } catch (IOException e) {
            LOGGER.error("Failed to save {}: {}", path, e.getMessage());
        }
    }
}
