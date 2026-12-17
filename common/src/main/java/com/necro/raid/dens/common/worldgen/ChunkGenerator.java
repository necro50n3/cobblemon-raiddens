package com.necro.raid.dens.common.worldgen;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.data.world.ChunkQueue;
import com.necro.raid.dens.common.util.DataAttacher;
import net.minecraft.Util;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;

public class ChunkGenerator {
    private static final long MAX_PROCESSING_TIME = 20_000_000L;
    private static final int UPDATE_TICKS = 20;

    private final ChunkQueue chunksToGenerate;
    private final ResourceKey<Level> level;
    private long tick;
    private int progress;
    private final int total;

    public ChunkGenerator(ServerLevel level, int minX, int minZ, int maxX, int maxZ) {
        this.chunksToGenerate = new ChunkQueue(minX, minZ, maxX, maxZ);
        this.level = level.dimension();
        this.tick = 0;
        this.progress = 0;
        this.total = this.chunksToGenerate.size();
    }

    public ChunkGenerator(ServerLevel level, ChunkQueue queue) {
        this.chunksToGenerate = queue;
        this.level = level.dimension();
        this.tick = 0;
        this.progress = queue.currentIndex();
        this.total = (int) queue.total();
    }

    public void tick(MinecraftServer server) {
        if (this.isFinished()) return;
        ServerLevel level = server.getLevel(this.level);
        if (level == null) return;

        long startTime = Util.getNanos();
        while (!this.isFinished() && Util.getNanos() - startTime < MAX_PROCESSING_TIME) {
            this.progress++;
            ChunkPos pos = this.chunksToGenerate.poll();
            if (pos == null) continue;
            ChunkAccess access = level.getChunk(pos.x, pos.z, ChunkStatus.FULL, true);

            if (!(access instanceof LevelChunk chunk)) continue;
            if (DataAttacher.CHUNK.get(chunk) > 0) continue;

            RaidCrystalSpawner.spawnInChunk(level, pos);
        }

        if (this.isFinished()) {
            CobblemonRaidDens.LOGGER.info("Retrogen Completed: {}/{} Chunks.", this.progress, this.total);
            DataAttacher.LEVEL.mark(level, new ChunkQueue());
            return;
        }

        if (this.tick++ % UPDATE_TICKS == 0) {
            CobblemonRaidDens.LOGGER.info("Retrogen Progress: {}/{} Chunks.", this.progress, this.total);
            DataAttacher.LEVEL.mark(level, this.chunksToGenerate);
        }
    }

    public boolean isFinished() {
        return this.chunksToGenerate.isEmpty();
    }
}
