package com.necro.raid.dens.common.worldgen;

import com.necro.raid.dens.common.data.world.ChunkQueue;
import com.necro.raid.dens.common.data.world.RaidChunkState;
import net.minecraft.Util;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;

import java.time.Duration;
import java.util.*;

public class ChunkGenerator {
    private static final long MAX_PROCESSING_TIME = Duration.ofMillis(16).toNanos();

    private final ChunkQueue chunksToGenerate = new ChunkQueue();
    private final ServerLevel level;

    public ChunkGenerator(ServerLevel level) {
        this.level = level;
    }

    public void addChunk(ChunkPos pos) {
        if (!this.chunksToGenerate.contains(pos)) this.chunksToGenerate.add(pos);
    }

    public void tick() {
        long startTime = Util.getNanos();
        while (!this.chunksToGenerate.isEmpty() && Util.getNanos() - startTime < MAX_PROCESSING_TIME) {
            ChunkPos pos = this.chunksToGenerate.poll();
            if (pos == null) continue;
            ChunkAccess access = this.level.getChunk(pos.x, pos.z, ChunkStatus.FULL, true);

            if (!(access instanceof LevelChunk chunk)) continue;
            if (DataAttacher.CHUNK.getGenerated(chunk) != RaidChunkState.WITHOUT_DEN) continue;

            // TODO: Raid Den Generator
            boolean success = true;

            DataAttacher.CHUNK.markGenerated(chunk, success ? RaidChunkState.WITH_DEN : RaidChunkState.WITHOUT_DEN);
        }
    }

    public boolean isFinished() {
        return this.chunksToGenerate.isEmpty();
    }
}
