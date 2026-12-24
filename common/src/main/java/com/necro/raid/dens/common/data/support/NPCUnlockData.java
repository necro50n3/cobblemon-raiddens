package com.necro.raid.dens.common.data.support;

import com.mojang.serialization.Codec;
import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;

public class NPCUnlockData extends HashSet<ResourceLocation> {
    public NPCUnlockData() {
        super();
    }

    public NPCUnlockData(Collection<ResourceLocation> npcs) {
        super();
        this.addAll(npcs);
    }

    public boolean isLocked(RaidAssister npc) {
        return npc == null || (npc.isLocked() && !this.contains(npc.id()));
    }

    public static final Codec<NPCUnlockData> CODEC = ResourceLocation.CODEC.listOf().xmap(NPCUnlockData::new, List::copyOf);
}
