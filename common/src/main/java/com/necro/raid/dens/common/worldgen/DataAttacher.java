package com.necro.raid.dens.common.worldgen;

import com.necro.raid.dens.common.data.world.RaidChunkState;
import net.minecraft.world.level.chunk.ChunkAccess;

import java.util.function.BiConsumer;
import java.util.function.Function;

public class DataAttacher<T, V> {
    public static DataAttacher<ChunkAccess, RaidChunkState> CHUNK;

    private final BiConsumer<T, V> attacher;
    private final Function<T, V> getter;

    private DataAttacher(BiConsumer<T, V> attacher, Function<T, V> getter) {
        this.attacher = attacher;
        this.getter = getter;
    }

    public static <T, V> DataAttacher<T, V> initialize(BiConsumer<T, V> attacher, Function<T, V> getter) {
        return new DataAttacher<>(attacher, getter);
    }

    public void markGenerated(T holder, V state) {
        attacher.accept(holder, state);
        if (holder instanceof ChunkAccess chunk) chunk.setUnsaved(true);
    }

    public V getGenerated(T holder) {
        return getter.apply(holder);
    }
}
