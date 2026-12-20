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

public class FabricComponents {
    public static void registerDataComponents() {
        ModComponents.TIER_COMPONENT = registerComponent("raid_tier", RaidTier.codec());
        ModComponents.FEATURE_COMPONENT = registerComponent("raid_feature", Codec.STRING);
        ModComponents.TYPE_COMPONENT = registerComponent("raid_type", RaidType.codec());
        ModComponents.BOSS_COMPONENT = registerComponent("raid_boss", ResourceLocation.CODEC);
        ModComponents.BONUS_LOOT_COMPONENT = registerComponent("bonus_loot", Codec.BOOL);
        ModComponents.ADVENTURE_COMPONENT = registerComponent("is_adventure", Codec.BOOL);

        ModComponents.RAID_DEN_KEY = registerComponent("raid_den_key", Codec.BOOL);
        ModComponents.REMOTE_KEY = registerComponent("remote_key", Codec.BOOL);
        ModComponents.UNIQUE_KEY = registerComponent("unique_key", Codec.STRING);

        ModComponents.RAID_ENERGY = registerComponent("raid_energy", Codec.INT);
        ModComponents.CATCH_BOOST = registerComponent("catch_boost", Codec.floatRange(0F, Float.POSITIVE_INFINITY));

        ModComponents.MIN_TIER = registerComponent("min_tier", RaidTier.codec());
        ModComponents.MAX_TIER = registerComponent("max_tier", RaidTier.codec());
        ModComponents.SCANNER_TARGET = registerComponent("scanner_target", GlobalPos.CODEC);
        ModComponents.FLARE_SUPPORT = registerComponent("flare_support", ResourceLocation.CODEC);
    }

    @SuppressWarnings("unchecked")
    private static <T> Holder<DataComponentType<T>> registerComponent(String name, Codec<T> codec) {
        return (Holder<DataComponentType<T>>) (Holder<?>)  Registry.registerForHolder(BuiltInRegistries.DATA_COMPONENT_TYPE,
            ResourceLocation.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, name),
            DataComponentType.<T>builder().persistent(codec).build()
        );
    }
}
