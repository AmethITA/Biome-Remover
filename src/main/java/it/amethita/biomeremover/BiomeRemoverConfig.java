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
    public static String hudPosition = "TOP_RIGHT";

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
            hudPosition = normalizePosition(properties.getProperty("hudPosition", "TOP_RIGHT"));
        } catch (IOException exception) {
            BiomeRemover.LOGGER.error("Could not read Biome Remover config; using defaults.", exception);
            intervalSeconds = 120;
            hudPosition = "TOP_RIGHT";
        }
    }

    public static void setIntervalSeconds(int seconds) {
        intervalSeconds = clamp(seconds);
        save();
    }

    public static void setHudPosition(String position) {
        hudPosition = normalizePosition(position);
        save();
    }

    public static String nextHudPosition() {
        return switch (hudPosition) {
            case "TOP_RIGHT" -> "TOP_LEFT";
            case "TOP_LEFT" -> "BOTTOM_RIGHT";
            case "BOTTOM_RIGHT" -> "BOTTOM_LEFT";
            default -> "TOP_RIGHT";
        };
    }

    public static String hudPositionLabel() {
        return switch (hudPosition) {
            case "TOP_LEFT" -> "Alto a sinistra";
            case "BOTTOM_RIGHT" -> "Basso a destra";
            case "BOTTOM_LEFT" -> "Basso a sinistra";
            default -> "Alto a destra";
        };
    }

    private static String normalizePosition(String value) {
        return switch (value == null ? "" : value.toUpperCase()) {
            case "TOP_LEFT", "BOTTOM_RIGHT", "BOTTOM_LEFT" -> value.toUpperCase();
            default -> "TOP_RIGHT";
        };
    }

    public static void save() {
        Properties properties = new Properties();
        properties.setProperty("intervalSeconds", Integer.toString(intervalSeconds));
        properties.setProperty("hudPosition", hudPosition);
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
