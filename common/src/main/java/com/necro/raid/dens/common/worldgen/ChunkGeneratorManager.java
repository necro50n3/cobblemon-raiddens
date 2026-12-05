package com.necro.raid.dens.common.worldgen;

import com.cobblemon.mod.common.util.MapExtensionsKt;
import com.necro.raid.dens.common.data.world.ChunkQueue;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import java.util.*;

public class ChunkGeneratorManager {
    private static final Map<ResourceKey<Level>, ChunkGenerator> GENERATORS = new HashMap<>();

    public static boolean register(ServerLevel level, int minX, int minZ, int maxX, int maxZ) {
        if (GENERATORS.containsKey(level.dimension())) return false;

        int minChunkX = SectionPos.blockToSectionCoord(Math.min(minX, maxX));
        int minChunkZ = SectionPos.blockToSectionCoord(Math.min(minZ, maxZ));
        int maxChunkX = SectionPos.blockToSectionCoord(Math.max(minX, maxX));
        int maxChunkZ = SectionPos.blockToSectionCoord(Math.max(minZ, maxZ));

        GENERATORS.put(level.dimension(), new ChunkGenerator(level, minChunkX, minChunkZ, maxChunkX, maxChunkZ));
        return true;
    }

    public static boolean register(ServerLevel level, ChunkQueue queue) {
        if (GENERATORS.containsKey(level.dimension())) return false;
        GENERATORS.put(level.dimension(), new ChunkGenerator(level, queue));
        return true;
    }

    public static void cancel(ServerLevel level) {
        GENERATORS.remove(level.dimension());
    }

    public static void tick(MinecraftServer server) {
        GENERATORS.forEach((key, generator) -> generator.tick(server));
        MapExtensionsKt.removeIf(GENERATORS, entry -> entry.getValue().isFinished());
    }

    public static void clear() {
        GENERATORS.clear();
    }
}
