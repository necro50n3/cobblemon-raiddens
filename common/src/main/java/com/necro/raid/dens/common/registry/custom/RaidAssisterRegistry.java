package com.necro.raid.dens.common.registry.custom;

import com.necro.asymmetric.battles.common.util.DoubleWeightedRandomMap;
import com.necro.raid.dens.common.data.raid.RaidTier;
import com.necro.raid.dens.common.data.support.NPCUnlockData;
import com.necro.raid.dens.common.data.support.RaidAssister;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

public class RaidAssisterRegistry extends FrozenRegistry<ResourceLocation, RaidAssister> {
    public RaidAssisterRegistry() {
        super(null);
    }

    @Override
    public void register(ResourceLocation id, RaidAssister entry) {
        super.register(id, entry);
    }

    public @Nullable RaidAssister getRandom(RaidTier tier, @Nullable NPCUnlockData data, RandomSource random) {
        DoubleWeightedRandomMap<RaidAssister> weightedMap = new DoubleWeightedRandomMap<>();
        for (RaidAssister assister : this.values()) {
            if (data != null && (!assister.tiers().contains(tier) || data.isLocked(assister))) continue;
            weightedMap.add(assister, assister.weight());
        }
        return weightedMap.getRandom(random).orElse(null);
    }
}
