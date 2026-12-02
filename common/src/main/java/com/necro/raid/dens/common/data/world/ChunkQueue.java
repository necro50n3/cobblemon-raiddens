package com.necro.raid.dens.common.data.world;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.ChunkPos;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class ChunkQueue extends ArrayDeque<ChunkPos> {
    public ChunkQueue() {
        super();
    }

    public ChunkQueue(Collection<ChunkPos> queue) {
        super(queue);
    }

    public static final Codec<ChunkPos> CHUNK_POS_CODEC = Codec.INT.listOf().xmap(pos -> new ChunkPos(pos.getFirst(), pos.get(1)), chunk -> List.of(chunk.x, chunk.z));
    public static final Codec<ChunkQueue> CODEC = CHUNK_POS_CODEC.listOf().xmap(ChunkQueue::new, ArrayList::new);
    public static final StreamCodec<ByteBuf, ChunkQueue> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);
}
