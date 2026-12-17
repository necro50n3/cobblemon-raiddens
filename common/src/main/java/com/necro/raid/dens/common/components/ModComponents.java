package com.necro.raid.dens.common.components;

import com.necro.raid.dens.common.data.raid.RaidTier;
import com.necro.raid.dens.common.data.raid.RaidType;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.resources.ResourceLocation;

public class ModComponents {
    public static Holder<DataComponentType<RaidTier>> TIER_COMPONENT;
    public static Holder<DataComponentType<String>> FEATURE_COMPONENT;
    public static Holder<DataComponentType<RaidType>> TYPE_COMPONENT;
    public static Holder<DataComponentType<ResourceLocation>> BOSS_COMPONENT;
    public static Holder<DataComponentType<Boolean>> BONUS_LOOT_COMPONENT;
    public static Holder<DataComponentType<Boolean>> ADVENTURE_COMPONENT;

    public static Holder<DataComponentType<Boolean>> RAID_DEN_KEY;
    public static Holder<DataComponentType<Boolean>> REMOTE_KEY;
    public static Holder<DataComponentType<String>> UNIQUE_KEY;

    public static Holder<DataComponentType<Integer>> RAID_ENERGY;
    public static Holder<DataComponentType<Float>> CATCH_BOOST;

    public static Holder<DataComponentType<RaidTier>> MIN_TIER;
    public static Holder<DataComponentType<RaidTier>> MAX_TIER;

    public static Holder<DataComponentType<GlobalPos>> SCANNER_TARGET;
    public static Holder<DataComponentType<ResourceLocation>> FLARE_SUPPORT;
}
