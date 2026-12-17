package com.necro.raid.dens.common.data.support;

import com.cobblemon.mod.common.api.npc.NPCClass;
import com.cobblemon.mod.common.api.npc.NPCClasses;
import com.cobblemon.mod.common.util.adapters.IdentifierAdapter;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.SerializedName;
import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.data.raid.RaidTier;
import net.minecraft.resources.ResourceLocation;

import java.util.Arrays;
import java.util.Set;

public class RaidNPC {
    public static final Gson GSON;

    private transient ResourceLocation id;

    private final ResourceLocation npc;
    private final double weight = 20.0;
    @SerializedName("min_tier")
    private final RaidTier minTier = RaidTier.TIER_ONE;
    @SerializedName("max_tier")
    private final RaidTier maxTier = RaidTier.TIER_SEVEN;
    private final boolean locked = false;

    public RaidNPC() {
        this.id = ResourceLocation.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "dummy");
        this.npc = ResourceLocation.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "dummy");
    }

    public void setId(ResourceLocation id) {
        this.id = id;
    }

    public ResourceLocation id() {
        return this.id;
    }

    public NPCClass npc() {
        return NPCClasses.getByIdentifier(this.npc);
    }

    public double weight() {
        return this.weight;
    }

    public boolean isLocked() {
        return this.locked;
    }

    public Set<RaidTier> tiers() {
        return Set.of(Arrays.copyOfRange(RaidTier.values(), this.minTier.ordinal(), this.maxTier.ordinal() + 1));
    }

    static {
        GSON = new GsonBuilder().registerTypeAdapter(ResourceLocation.class, IdentifierAdapter.INSTANCE).create();
    }
}
