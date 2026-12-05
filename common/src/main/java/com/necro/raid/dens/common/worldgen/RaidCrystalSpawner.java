package com.necro.raid.dens.common.worldgen;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.blocks.BlockTags;
import com.necro.raid.dens.common.blocks.ModBlocks;
import com.necro.raid.dens.common.blocks.block.RaidCrystalBlock;
import com.necro.raid.dens.common.data.raid.RaidCycleMode;
import com.necro.raid.dens.common.data.raid.RaidTier;
import com.necro.raid.dens.common.data.raid.RaidType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Arrays;
import java.util.function.BiFunction;

public class RaidCrystalSpawner {
    public static boolean spawn(ServerLevelAccessor level, BlockPos origin) {
        return spawn(level, origin, RaidCrystalSpawner::findPosition);
    }

    public static boolean spawnIgnoringSky(ServerLevelAccessor level, BlockPos origin) {
        return spawn(level, origin, RaidCrystalSpawner::findPositionIgnoringSky);
    }

    public static void spawnInChunk(ServerLevelAccessor level, ChunkPos chunkPos) {
        RandomSource random = level.getRandom();

        int x = chunkPos.getMinBlockX() + random.nextInt(16);
        int z = chunkPos.getMinBlockZ() + random.nextInt(16);
        int y = level.dimensionType().hasCeiling()
            ? random.nextIntBetweenInclusive(level.getMinBuildHeight() + 30, level.getMaxBuildHeight() - 30)
            : level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);

        BlockPos origin = new BlockPos(x, y, z);
        if (level.getBiome(origin).is(ModFeatures.RAID_SPAWNABLE)) spawn(level, origin);
        else if (level.getBiome(origin).is(ModFeatures.RAID_SPAWNABLE_IGNORE_SKY)) spawnIgnoringSky(level, origin);
    }

    public static boolean spawn(ServerLevelAccessor level, BlockPos origin, BiFunction<ServerLevelAccessor, BlockPos, BlockPos> positionFinder) {
        if (!CobblemonRaidDens.CONFIG.enable_spawning) return false;
        else if (Arrays.stream(RaidTier.values()).noneMatch(RaidTier::isPresent)) return false;
        else if (Arrays.stream(RaidType.values()).noneMatch(RaidType::isPresent)) return false;
        if (level.isClientSide()) return false;

        String dimension = level.getLevel().dimension().location().toString();
        int chance = CobblemonRaidDens.CONFIG.dimension_spawn_rate.getOrDefault(dimension, 0);
        if (chance < 1 || level.getRandom().nextInt(chance) != 0) return false;

        BlockPos blockPos = positionFinder.apply(level, origin);
        if (blockPos == null) return false;

        BlockState blockState = createBlockState(level);
        return level.setBlock(blockPos, blockState, 2);
    }

    private static BlockState createBlockState(ServerLevelAccessor level) {
        BlockState state = ModBlocks.RAID_CRYSTAL_BLOCK.value().defaultBlockState();
        RaidCycleMode cycleMode = CobblemonRaidDens.CONFIG.cycle_mode;

        // ensure raid tier is random if it can't be cycled.
        if (!cycleMode.canCycleTier()) state = state.setValue(RaidCrystalBlock.RAID_TIER, RaidTier.getWeightedRandom(level.getRandom(), level.getLevel()));
        // ensure raid type is random if it can't be cycled.
        if (!cycleMode.canCycleType()) state = state.setValue(RaidCrystalBlock.RAID_TYPE, RaidType.getRandom(level.getRandom()));

        return state;
    }

    private static BlockPos findPosition(ServerLevelAccessor level, BlockPos origin) {
        if (!level.isEmptyBlock(origin)) return null;
        BlockPos below = origin.below();
        if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) return null;
        return origin;
    }

    private static BlockPos findPositionIgnoringSky(ServerLevelAccessor level, BlockPos origin) {
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos(origin.getX(), origin.getY(), origin.getZ());

        do {
            mutable.move(0, -1, 0);
            if (level.isOutsideBuildHeight(mutable)) return null;
        }
        while (level.isEmptyBlock(mutable) || level.getBlockState(mutable).is(BlockTags.RAID_SPAWNABLE_BLACKLIST));

        mutable.move(0, 1, 0);
        BlockPos target = mutable.immutable();

        if (level.getBlockState(target.below()).is(BlockTags.RAID_SPAWNABLE_BLACKLIST)) return null;

        for (int i = 1; i <= 3; i++) if (!level.isEmptyBlock(target.above(i))) return null;
        return findPosition(level, target);
    }
}
