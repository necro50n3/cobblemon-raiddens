package com.necro.raid.dens.common.data.world;

import com.mojang.serialization.Codec;

public enum RaidChunkState {
    NOT_GENERATED,
    GENERATED_WITH_DEN,
    GENERATED_WITHOUT_DEN;

    public static final Codec<RaidChunkState> CODEC = Codec.STRING.xmap(RaidChunkState::valueOf, RaidChunkState::name);
}
