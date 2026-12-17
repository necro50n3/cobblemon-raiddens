package com.necro.raid.dens.common.worldgen;

import com.necro.raid.dens.common.util.DataAttacher;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.BlockStateConfiguration;
import org.jetbrains.annotations.NotNull;

public class RaidDenFeatureIgnoreSky extends Feature<BlockStateConfiguration> {
    public RaidDenFeatureIgnoreSky() {
        super(BlockStateConfiguration.CODEC);
    }

    @Override
    public boolean place(@NotNull FeaturePlaceContext<BlockStateConfiguration> context) {
        boolean success = RaidCrystalSpawner.spawnIgnoringSky(context.level(), context.origin());
        ChunkAccess chunk = context.level().getChunk(context.origin());
        DataAttacher.CHUNK.mark(chunk, Math.max(DataAttacher.CHUNK.get(chunk), 0) + (success ? 1 : 0));
        return success;
    }
}
