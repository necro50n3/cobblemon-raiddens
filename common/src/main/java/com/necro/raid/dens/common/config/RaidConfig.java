package com.necro.raid.dens.common.config;

import com.necro.raid.dens.common.data.dimension.RaidAllocation;
import com.necro.raid.dens.common.data.raid.RaidCycleMode;
import com.necro.raid.dens.common.data.raid.RaidTimerMode;
import com.necro.raid.dens.common.data.world.PreviewObscurer;
import me.shedaniel.autoconfig.annotation.Config;
import me.shedaniel.autoconfig.ConfigData;
import me.shedaniel.cloth.clothconfig.shadowed.blue.endless.jankson.Comment;

import java.util.HashMap;
import java.util.Map;

@Config(name="cobblemonraiddens/common")
public class RaidConfig implements ConfigData {
    @Comment("Enable natural spawning of raid dens. Default: true")
    public boolean enable_spawning = true;
    @Comment("Weighted probability of each raid tier from Tier 1 to Tier 7 per dimension. Leave empty to use overworld/default. Default: {\"minecraft:overworld\": [9.0, 15.0, 25.0, 25.0, 20.0, 5.0, 1.0]}")
    public Map<String, double[]> dimension_tier_weights = new HashMap<>(Map.of(
        "minecraft:overworld", new double[]{9.0, 15.0, 25.0, 25.0, 20.0, 5.0, 1.0}
    ));
    @Comment("The chance of a raid den spawning per dimension as 1 in X. Leave empty to use overworld/default. Default: {\"minecraft:overworld\": 256}")
    public Map<String, Integer> dimension_spawn_rate = new HashMap<>(Map.of(
        "minecraft:overworld", 256
    ));
    @Comment("The timer system raid dens use for resets (Options: GAME_TIME, SYSTEM_TIME, GLOBAL_GAME_TIME, GLOBAL_SYSTEM_TIME). Default: GAME_TIME")
    public RaidTimerMode reset_mode = RaidTimerMode.GAME_TIME;
    @Comment("How long in seconds until raid dens reset (Set to -1 for no resets). Default: 7200")
    public int reset_time = 7200;
    @Comment("Whether the raid boss and raid tier changes between resets (Options: NONE, LOCK_BOTH, LOCK_TIER, LOCK_TYPE, BUCKET, ALL). Default: ALL")
    public RaidCycleMode cycle_mode = RaidCycleMode.ALL;
    @Comment("Whether failed raids count towards the max clears. Default: false")
    public boolean max_clears_include_fails = false;
    @Comment("Whether players can retry failed raids")
    public boolean retry_failed_raids = true;
    @Comment("Whether the reward Pokemon attributes (IVs/Shiny/etc.) are synced between all players or rolled individually. Default: true")
    public boolean sync_rewards = true;
    @Comment("Whether raid crystals can be broken. Default: true")
    public boolean can_break = true;
    @Comment("The reward distribution algorithm (Options: random, damage, survivor). Default: random")
    public String reward_distribution = "random";
    @Comment("The maximum number of players in a raid before shared supporting moves are disabled. Default: 4")
    public int max_players_for_support = 4;
    @Comment("The amount of raid energy required to convert a raid shard. Default: 100")
    public int required_energy = 100;
    @Comment("How many raids can occur simultaneously. Determines raid coordinate allocation. Default: 10000")
    public int raid_cap = 10000;
    @Comment("How raid coordinate allocation is determined (Options: SPIRAL, RANDOM). Default: SPIRAL")
    public RaidAllocation raid_allocation = RaidAllocation.SPIRAL;
    @Comment("Whether IVs from raids affect the Pokemon's natural IVs or hyper trained IVs. Default: true")
    public boolean use_natural_ivs = true;
    @Comment(
        """
        Whether players are invulnerable to damage in the raid dimension.
        WARNING: Player deaths in the raid dimension is not directly supported. Disable at your own risk.
        """
    )
    public boolean player_invulnerability = true;
    @Comment("How many times a Wishing Piece can be used on a Raid Crystal before next reset (Set to -1 for no limit). Default: 1")
    public int wish_uses = 1;
    @Comment("Whether the Jade/WTHIT preview for Raid Crystals should obscure the Pokemon icon and name (Options: ALWAYS, UNREGISTERED, NEVER). Default: NEVER")
    public PreviewObscurer obscure = PreviewObscurer.NEVER;
    @Comment("Whether Raid Flare's functionality is enabled. May cause incompatibility issues with some mods when used. Default: true")
    public boolean enable_raid_flare = true;
    @Comment("The chunk radius that a raid scanner searches for raid crystals, i.e. 1 chunk = 16 blocks. Default: 50")
    public int scanner_radius = 50;
}
