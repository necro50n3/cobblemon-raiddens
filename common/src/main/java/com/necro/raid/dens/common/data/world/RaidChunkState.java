package com.necro.raid.dens.common.data.world;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public enum RaidChunkState {
    WITH_DEN,
    WITHOUT_DEN;

    public static final Codec<RaidChunkState> CODEC = Codec.STRING.xmap(RaidChunkState::valueOf, RaidChunkState::name);
    public static final StreamCodec<ByteBuf, RaidChunkState> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);
}
