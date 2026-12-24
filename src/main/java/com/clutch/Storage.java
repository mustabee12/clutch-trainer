package com.clutch;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.fabricmc.loader.api.FabricLoader;

public final class Storage {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static Path config(String name) {
        return FabricLoader.getInstance().getConfigDir().resolve(name);
    }

    public static <T> T load(Path path, Class<T> type, T fallback) {
        if (!Files.exists(path)) return fallback;
        try {
            T value = GSON.fromJson(Files.readString(path), type);
            return value == null ? fallback : value;
        } catch (IOException | RuntimeException e) {
            ClutchTrainerMod.LOG.error("Could not read {}", path, e);
            return fallback;
        }
    }

    public static boolean save(Path path, Object value) {
        try {
            Path temp = path.resolveSibling(path.getFileName() + ".tmp");
            Files.writeString(temp, GSON.toJson(value));
            Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException e) {
            ClutchTrainerMod.LOG.error("Could not save {}", path, e);
            return false;
        }
    }
}
