package com.necro.raid.dens.common.data.world;

import com.mojang.serialization.Codec;
import net.minecraft.world.level.ChunkPos;

import java.util.ArrayDeque;
import java.util.List;

public class ChunkQueue extends ArrayDeque<ChunkPos> {
    private final int minX;
    private final int minZ;
    private final int maxX;
    private final int maxZ;

    private int currentIndex;

    public ChunkQueue() {
        this(0, 0, 0, 0);
    }

    public ChunkQueue(int minX, int minZ, int maxX, int maxZ) {
        this(minX, minZ, maxX, maxZ, 0);
    }

    private ChunkQueue(int minX, int minZ, int maxX, int maxZ, int currentIndex) {
        this.minX = Math.min(minX, maxX);
        this.minZ = Math.min(minZ, maxZ);
        this.maxX = Math.max(minX, maxX);
        this.maxZ = Math.max(minZ, maxZ);

        if (currentIndex < 0 || currentIndex > this.total()) throw new IllegalArgumentException("Invalid chunk queue index: " + currentIndex);
        this.currentIndex = currentIndex;
        this.rebuild();
    }

    public int currentIndex() {
        return this.currentIndex;
    }

    public long total() {
        return ((long) this.maxX - this.minX + 1) * ((long) this.maxZ - this.minZ + 1);
    }

    private void rebuild() {
        if (this.minX == 0 && this.minZ == 0 && this.maxX == 0 && this.maxZ == 0) return;
        int width = this.maxX - this.minX + 1;
        int total = width * (this.maxZ - this.minZ + 1);

        for (int i = this.currentIndex; i < total; i++) {
            int x = this.minX + (i % width);
            int z = this.minZ + (i / width);
            super.add(new ChunkPos(x, z));
        }
    }

    @Override
    public ChunkPos poll() {
        ChunkPos pos = super.poll();
        if (pos != null) this.currentIndex++;
        return pos;
    }

    public static final Codec<ChunkQueue> CODEC = Codec.INT.listOf(5, 5).xmap(
        values -> new ChunkQueue(values.getFirst(), values.get(1), values.get(2), values.get(3), values.get(4)),
        queue -> List.of(queue.minX, queue.minZ, queue.maxX, queue.maxZ, queue.currentIndex)
    );
}
