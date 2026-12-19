package it.amethita.biomeremover;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BiomeRemover implements ModInitializer {
    public static final String MOD_ID = "biome_remover";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Biome Remover loaded. Biome-removal functionality is not implemented yet.");
    }
}
