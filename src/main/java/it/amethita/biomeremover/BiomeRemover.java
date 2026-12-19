package it.amethita.biomeremover;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import it.amethita.biomeremover.network.BiomeTimerPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.biome.Biome;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BiomeRemover implements ModInitializer {
    public static final String MOD_ID = "biome_remover";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static final Random RANDOM = new Random();
    private static final Map<ServerLevel, Set<LevelChunk>> LOADED_CHUNKS = new IdentityHashMap<>();
    private static ResourceKey<Biome> activeBiome;
    private static long nextRunAt;
    private static long lastSyncAt;
    private static long noticeUntil;
    private static long pendingRemovalAt;
    private static String activeBiomeName = "";

    @Override
    public void onInitialize() {
        BiomeRemoverConfig.load();
        PayloadTypeRegistry.clientboundPlay().register(BiomeTimerPayload.TYPE, BiomeTimerPayload.CODEC);

        ServerChunkEvents.CHUNK_LOAD.register((level, chunk, generated) -> {
            LOADED_CHUNKS.computeIfAbsent(level, ignored ->
                Collections.newSetFromMap(new IdentityHashMap<>())
            ).add(chunk);

            // Only newly generated chunks are changed on load. Existing chunks loaded
            // from disk are deliberately left untouched.
            if (generated && activeBiome != null && pendingRemovalAt == 0L) {
                clearBiomeFromChunk(level, chunk, activeBiome);
            }
        });

        ServerChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> {
            Set<LevelChunk> chunks = LOADED_CHUNKS.get(level);
            if (chunks != null) {
                chunks.remove(chunk);
                if (chunks.isEmpty()) {
                    LOADED_CHUNKS.remove(level);
                }
            }
        });

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            nextRunAt = System.currentTimeMillis() + BiomeRemoverConfig.intervalSeconds * 1000L;
            lastSyncAt = 0L;
            noticeUntil = 0L;
            pendingRemovalAt = 0L;
            activeBiomeName = "";
        });

        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            LOADED_CHUNKS.clear();
            activeBiome = null;
            nextRunAt = 0L;
            lastSyncAt = 0L;
            noticeUntil = 0L;
            pendingRemovalAt = 0L;
            activeBiomeName = "";
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            long now = System.currentTimeMillis();
            if (nextRunAt == 0L) {
                nextRunAt = now + BiomeRemoverConfig.intervalSeconds * 1000L;
            }

            // Announce the selected biome five seconds before clearing it.
            if (pendingRemovalAt == 0L && now >= nextRunAt - 5000L) {
                if (announceNextBiome(server)) {
                    pendingRemovalAt = nextRunAt;
                    noticeUntil = pendingRemovalAt;
                    syncAllPlayers(server);
                    lastSyncAt = now;
                } else {
                    nextRunAt = now + BiomeRemoverConfig.intervalSeconds * 1000L;
                }
            }

            if (pendingRemovalAt > 0L && now >= pendingRemovalAt) {
                removeSelectedBiome();
                pendingRemovalAt = 0L;
                noticeUntil = 0L;
                nextRunAt = now + BiomeRemoverConfig.intervalSeconds * 1000L;
                syncAllPlayers(server);
                lastSyncAt = now;
            }

            if (now - lastSyncAt >= 1000L) {
                syncAllPlayers(server);
                lastSyncAt = now;
            }
        });

        LOGGER.info("Biome Remover initialized. Interval: {} seconds.", BiomeRemoverConfig.intervalSeconds);
    }

    private static boolean announceNextBiome(MinecraftServer server) {
        List<ResourceKey<Biome>> biomes = server.registryAccess()
            .lookupOrThrow(Registries.BIOME)
            .listElementIds()
            .toList();

        if (biomes.isEmpty()) {
            LOGGER.warn("No registered biomes were found; skipping this cycle.");
            return false;
        }

        ResourceKey<Biome> chosen = biomes.get(RANDOM.nextInt(biomes.size()));
        if (biomes.size() > 1 && chosen.equals(activeBiome)) {
            chosen = biomes.get((biomes.indexOf(chosen) + 1) % biomes.size());
        }

        activeBiome = chosen;
        activeBiomeName = readableBiomeName(chosen.toString());
        LOGGER.info("Biome selected; removal scheduled in five seconds: {}", chosen);
        return true;
    }

    private static void removeSelectedBiome() {
        if (activeBiome == null) {
            return;
        }

        LOGGER.info("Removing biome: {}", activeBiome);
        // The map contains only chunks currently loaded by the server, in every dimension.
        for (Map.Entry<ServerLevel, Set<LevelChunk>> entry : LOADED_CHUNKS.entrySet()) {
            for (LevelChunk chunk : new ArrayList<>(entry.getValue())) {
                clearBiomeFromChunk(entry.getKey(), chunk, activeBiome);
            }
        }
    }

    private static String readableBiomeName(String rawKey) {
        String value = rawKey;
        int separator = value.lastIndexOf(" / ");
        if (separator >= 0) {
            value = value.substring(separator + 3);
        }
        if (value.endsWith("]")) {
            value = value.substring(0, value.length() - 1);
        }
        int colon = value.indexOf(':');
        if (colon >= 0) {
            String namespace = value.substring(0, colon);
            value = value.substring(colon + 1);
            if (!namespace.equals("minecraft")) {
                value = namespace + " " + value;
            }
        }
        String[] parts = value.replace('_', ' ').split(" ");
        StringBuilder formatted = new StringBuilder();
        for (String part : parts) {
            if (part.isBlank()) continue;
            if (!formatted.isEmpty()) formatted.append(' ');
            formatted.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) formatted.append(part.substring(1));
        }
        return formatted.toString();
    }

    private static void syncAllPlayers(MinecraftServer server) {
        int seconds = nextRunAt <= 0L ? 0 : (int) Math.max(0L, (nextRunAt - System.currentTimeMillis() + 999L) / 1000L);
        int noticeSeconds = (int) Math.max(0L, (noticeUntil - System.currentTimeMillis() + 999L) / 1000L);
        BiomeTimerPayload payload = new BiomeTimerPayload(seconds, activeBiomeName, noticeSeconds);
        for (net.minecraft.server.level.ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (ServerPlayNetworking.canSend(player, BiomeTimerPayload.TYPE)) {
                ServerPlayNetworking.send(player, payload);
            }
        }
    }

    private static void clearBiomeFromChunk(ServerLevel level, LevelChunk chunk, ResourceKey<Biome> target) {
        int minX = chunk.getPos().getMinBlockX();
        int minZ = chunk.getPos().getMinBlockZ();
        int minY = level.getMinY();
        int maxY = level.getMaxY();

        // Avoid scanning chunks whose biome palette does not contain the target.
        Set<Holder<Biome>> palette = new HashSet<>();
        chunk.collectBiomesInPalette(palette);
        if (palette.stream().noneMatch(holder ->
            holder.unwrapKey().filter(target::equals).isPresent()
        )) {
            return;
        }

        // Minecraft stores biome data at 4x4x4-block resolution. Testing once per
        // biome cell avoids repeating the registry lookup for every block.
        for (int y = minY; y <= maxY; y += 4) {
            for (int z = 0; z < 16; z += 4) {
                for (int x = 0; x < 16; x += 4) {
                    BlockPos sample = new BlockPos(minX + x + 2, y + 2, minZ + z + 2);
                    Holder<Biome> biome = level.getBiome(sample);
                    if (biome.unwrapKey().filter(target::equals).isEmpty()) {
                        continue;
                    }

                    for (int dy = 0; dy < 4 && y + dy <= maxY; dy++) {
                        for (int dz = 0; dz < 4; dz++) {
                            for (int dx = 0; dx < 4; dx++) {
                                BlockPos pos = new BlockPos(minX + x + dx, y + dy, minZ + z + dz);
                                BlockState state = chunk.getBlockState(pos);

                                // Preserve the End spike towers' defining blocks.
                                if (level.dimension() == Level.END
                                    && (state.is(Blocks.OBSIDIAN)
                                        || state.is(Blocks.IRON_BARS)
                                        || state.is(Blocks.BEDROCK))) {
                                    continue;
                                }

                                if (!state.isAir()) {
                                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
