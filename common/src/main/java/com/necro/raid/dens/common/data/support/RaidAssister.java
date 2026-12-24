package com.necro.raid.dens.common.data.support;

import com.cobblemon.mod.common.api.battles.model.actor.AIBattleActor;
import com.cobblemon.mod.common.util.adapters.IdentifierAdapter;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.SerializedName;
import com.necro.raid.dens.common.data.raid.RaidTier;
import com.necro.raid.dens.common.raids.RaidInstance;
import kotlin.Pair;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Set;

public abstract class RaidAssister {
    public static final Gson GSON = new GsonBuilder().registerTypeAdapter(ResourceLocation.class, IdentifierAdapter.INSTANCE).create();

    protected transient ResourceLocation id;

    private final double weight = 20.0;
    @SerializedName("min_tier")
    private final RaidTier minTier = RaidTier.TIER_ONE;
    @SerializedName("max_tier")
    private final RaidTier maxTier = RaidTier.TIER_SEVEN;
    private final boolean locked = false;

    public void setId(ResourceLocation id) {
        this.id = id;
    }

    public ResourceLocation id() {
        return this.id;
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

    public abstract Type type();

    public abstract @Nullable Pair<? extends LivingEntity, ? extends AIBattleActor> initialize(Level level, Vec3 spawn, RaidInstance raid, ServerPlayer player);

    public enum Type {
        NPC,
        TRAINER
    }
}
