package it.amethita.biomeremover;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;

public final class BiomeRemoverConfig {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("biome-remover.properties");

    public static int intervalSeconds = 120;

    private BiomeRemoverConfig() {
    }

    public static void load() {
        if (!Files.exists(FILE)) {
            save();
            return;
        }

        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(FILE)) {
            properties.load(input);
            intervalSeconds = clamp(parseInt(properties.getProperty("intervalSeconds"), 120));
        } catch (IOException exception) {
            BiomeRemover.LOGGER.error("Could not read Biome Remover config; using defaults.", exception);
            intervalSeconds = 120;
        }
    }

    public static void setIntervalSeconds(int seconds) {
        intervalSeconds = clamp(seconds);
        save();
    }

    public static void save() {
        Properties properties = new Properties();
        properties.setProperty("intervalSeconds", Integer.toString(intervalSeconds));
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream output = Files.newOutputStream(FILE)) {
                properties.store(output, "Biome Remover settings");
            }
        } catch (IOException exception) {
            BiomeRemover.LOGGER.error("Could not save Biome Remover config.", exception);
        }
    }

    private static int parseInt(String value, int fallback) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private static int clamp(int value) {
        return Math.max(30, Math.min(3600, value));
    }
}
