package com.necro.raid.dens.common.registry.custom;

import com.necro.asymmetric.battles.common.util.DoubleWeightedRandomMap;
import com.necro.raid.dens.common.data.raid.RaidTier;
import com.necro.raid.dens.common.data.support.RaidNPC;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

public class RaidNPCRegistry extends FrozenRegistry<ResourceLocation, RaidNPC> {
    private final Map<RaidTier, DoubleWeightedRandomMap<RaidNPC>> weightedMaps;

    public RaidNPCRegistry() {
        super(null);
        this.weightedMaps = new EnumMap<>(RaidTier.class);
        for (RaidTier tier : RaidTier.values()) this.weightedMaps.put(tier, new DoubleWeightedRandomMap<>());
    }

    @Override
    public void register(ResourceLocation id, RaidNPC entry) {
        super.register(id, entry);
        for (RaidTier tier : entry.tiers()) {
            this.weightedMaps.computeIfAbsent(tier, t -> new DoubleWeightedRandomMap<>()).add(entry, entry.weight());
        }

    }

    public @Nullable RaidNPC getRandom(RaidTier tier, RandomSource random) {
        return this.weightedMaps.computeIfAbsent(tier, t -> new DoubleWeightedRandomMap<>()).getRandom(random).orElse(null);
    }
}
