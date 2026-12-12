package com.necro.raid.dens.common.raids.helpers;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.data.dimension.RaidAllocation;
import com.necro.raid.dens.common.data.dimension.RaidRegion;
import com.necro.raid.dens.common.dimensions.ModDimensions;
import com.necro.raid.dens.common.util.SpiralUtils;
import kotlin.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.stream.IntStream;

public class RaidRegionHelper {
    private static final int SPACING = 2000;

    private static final Map<UUID, Integer> INDEX_MAP = new HashMap<>();
    private static final Map<Integer, RaidRegion> REGION_MAP = new HashMap<>();

    public static RaidRegion createRegion(UUID raid, ResourceLocation structure, RandomSource random) {
        int index = CobblemonRaidDens.CONFIG.raid_allocation == RaidAllocation.SPIRAL ? getNextIndex() : getRandomIndex(random);
        if (index == -1) return null;

        RaidRegion region = new RaidRegion(coordFromIndex(index), structure);
        INDEX_MAP.put(raid, index);
        REGION_MAP.put(index, region);
        return region;
    }

    private static int getNextIndex() {
        OptionalInt optionalIndex = IntStream.range(0, CobblemonRaidDens.CONFIG.raid_cap)
            .filter(i -> !REGION_MAP.containsKey(i))
            .findFirst();
        if (optionalIndex.isEmpty()) return -1;
        return optionalIndex.getAsInt();
    }

    private static int getRandomIndex(RandomSource random) {
        int[] indices = IntStream.range(0, CobblemonRaidDens.CONFIG.raid_cap)
            .filter(i -> !REGION_MAP.containsKey(i))
            .toArray();
        if (indices.length == 0) return -1;
        return indices[random.nextInt(Math.min(indices.length, 9))];
    }

    public static RaidRegion getRegion(UUID raid) {
        Integer index = INDEX_MAP.get(raid);
        if (index == null) return null;
        return REGION_MAP.get(index);
    }

    public static void clearRegion(UUID raid, ServerLevel level) {
        Integer index = INDEX_MAP.remove(raid);
        if (index == null) return;
        RaidRegion region = REGION_MAP.remove(index);
        region.cancelPlacement();
        region.clearRegion(level);
    }

    public static void tick(MinecraftServer server) {
        ServerLevel level = ModDimensions.getRaidDimension(server);
        if (level == null) return;
        for (RaidRegion region : new ArrayList<>(REGION_MAP.values())) {
            if (region.isPlacing()) region.tick(level);
        }
    }

    public static void cancelPlacingRegions(MinecraftServer server) {
        ServerLevel level = ModDimensions.getRaidDimension(server);
        if (level == null) return;
        for (RaidRegion region : new ArrayList<>(REGION_MAP.values())) {
            if (region.isPlacing()) {
                region.cancelPlacement();
                region.clearRegion(level);
            }
        }
    }

    private static BlockPos coordFromIndex(int index) {
        if (index == 0) return BlockPos.ZERO;
        Pair<Integer, Integer> pair = SpiralUtils.spiral(index, 0, 0);
        return new BlockPos(pair.getFirst() * SPACING, 0, pair.getSecond() * SPACING);
    }
}
