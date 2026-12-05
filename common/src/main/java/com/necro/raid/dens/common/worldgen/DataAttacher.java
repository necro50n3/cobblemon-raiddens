package com.necro.raid.dens.common.worldgen;

import com.necro.raid.dens.common.data.world.ChunkQueue;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;

import java.util.function.BiConsumer;
import java.util.function.Function;

public class DataAttacher<T, V> {
    public static DataAttacher<ChunkAccess, Integer> CHUNK;
    public static DataAttacher<Level, ChunkQueue> LEVEL;

    private final BiConsumer<T, V> attacher;
    private final Function<T, V> getter;

    private DataAttacher(BiConsumer<T, V> attacher, Function<T, V> getter) {
        this.attacher = attacher;
        this.getter = getter;
    }

    public static <T, V> DataAttacher<T, V> initialize(BiConsumer<T, V> attacher, Function<T, V> getter) {
        return new DataAttacher<>(attacher, getter);
    }

    public void mark(T holder, V state) {
        attacher.accept(holder, state);
    }

    public V get(T holder) {
        return getter.apply(holder);
    }
}
