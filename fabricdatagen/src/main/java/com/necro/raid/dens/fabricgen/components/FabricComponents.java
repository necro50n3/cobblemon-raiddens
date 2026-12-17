package com.necro.raid.dens.fabricgen.components;

import com.mojang.serialization.Codec;
import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.components.ModComponents;
import com.necro.raid.dens.common.data.raid.RaidTier;
import com.necro.raid.dens.common.data.raid.RaidType;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

import java.util.function.UnaryOperator;

public class FabricComponents {
    public static void registerDataComponents() {
        ModComponents.TIER_COMPONENT = Holder.direct(registerComponent("raid_tier", builder -> builder.persistent(RaidTier.codec())));
        ModComponents.FEATURE_COMPONENT = Holder.direct(registerComponent("raid_feature", builder -> builder.persistent(Codec.STRING)));
        ModComponents.TYPE_COMPONENT = Holder.direct(registerComponent("raid_type", builder -> builder.persistent(RaidType.codec())));
        ModComponents.BOSS_COMPONENT = Holder.direct(registerComponent("raid_boss", builder -> builder.persistent(ResourceLocation.CODEC)));
        ModComponents.BONUS_LOOT_COMPONENT = Holder.direct(registerComponent("bonus_loot", builder -> builder.persistent(Codec.BOOL)));
        ModComponents.ADVENTURE_COMPONENT = Holder.direct(registerComponent("is_adventure", builder -> builder.persistent(Codec.BOOL)));

        ModComponents.RAID_DEN_KEY = Holder.direct(registerComponent("raid_den_key", builder -> builder.persistent(Codec.BOOL)));
        ModComponents.REMOTE_KEY = Holder.direct(registerComponent("remote_key", builder -> builder.persistent(Codec.BOOL)));
        ModComponents.UNIQUE_KEY = Holder.direct(registerComponent("unique_key", builder -> builder.persistent(Codec.STRING)));

        ModComponents.RAID_ENERGY = Holder.direct(registerComponent("raid_energy", builder -> builder.persistent(Codec.INT)));
        ModComponents.CATCH_BOOST = Holder.direct(registerComponent("catch_boost", builder -> builder.persistent(Codec.floatRange(0F, Float.POSITIVE_INFINITY))));

        ModComponents.MIN_TIER = Holder.direct(registerComponent("min_tier", builder -> builder.persistent(RaidTier.codec())));
        ModComponents.MAX_TIER = Holder.direct(registerComponent("max_tier", builder -> builder.persistent(RaidTier.codec())));
        ModComponents.SCANNER_TARGET = Holder.direct(registerComponent("scanner_target", builder -> builder.persistent(GlobalPos.CODEC)));
        ModComponents.FLARE_SUPPORT = Holder.direct(registerComponent("flare_support", builder -> builder.persistent(ResourceLocation.CODEC)));
    }

    private static <T> DataComponentType<T> registerComponent(String name, UnaryOperator<DataComponentType.Builder<T>> builderOperator) {
        return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
            ResourceLocation.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, name),
            builderOperator.apply(DataComponentType.builder()).build()
        );
    }
}
