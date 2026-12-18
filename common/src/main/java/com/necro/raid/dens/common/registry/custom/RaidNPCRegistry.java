package com.necro.raid.dens.common.registry.custom;

import com.necro.asymmetric.battles.common.util.DoubleWeightedRandomMap;
import com.necro.raid.dens.common.data.raid.RaidTier;
import com.necro.raid.dens.common.data.support.NPCUnlockData;
import com.necro.raid.dens.common.data.support.RaidNPC;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

public class RaidNPCRegistry extends FrozenRegistry<ResourceLocation, RaidNPC> {
    public RaidNPCRegistry() {
        super(null);
    }

    @Override
    public void register(ResourceLocation id, RaidNPC entry) {
        super.register(id, entry);
    }

    public @Nullable RaidNPC getRandom(RaidTier tier, @Nullable NPCUnlockData data, RandomSource random) {
        DoubleWeightedRandomMap<RaidNPC> weightedMap = new DoubleWeightedRandomMap<>();
        for (RaidNPC npc : this.values()) {
            if (data != null && (!npc.tiers().contains(tier) || data.isLocked(npc))) continue;
            weightedMap.add(npc, npc.weight());
        }
        return weightedMap.getRandom(random).orElse(null);
    }
}
