package com.necro.raid.dens.common.util;

import com.necro.raid.dens.common.components.ModComponents;
import kotlin.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class ScannerUtils {
    private static final int BATCH_SIZE = 64;
    private static final int MAX_CHUNKS = 1089;

    private int index;

    public ScannerUtils() {
        this.index = 0;
    }

    public void scan(ServerLevel level, ItemStack itemStack, int x, int z) {
        if (this.index >= MAX_CHUNKS || itemStack.has(ModComponents.SCANNER_TARGET.value())) return;

        int start = this.index;
        int end = Math.min(start + BATCH_SIZE, MAX_CHUNKS);

        List<CompletableFuture<Optional<CompoundTag>>> reads = new ArrayList<>();
        for (int i = start; i < end; i++) {
            Pair<Integer, Integer> pair = SpiralUtils.spiral(i, x, z);
            ChunkPos chunkPos = new ChunkPos(pair.getFirst(), pair.getSecond());
            reads.add(level.getChunkSource().chunkMap.read(chunkPos));
        }

        this.index = end;

        CompletableFuture.allOf(reads.toArray(CompletableFuture[]::new)).thenRun(() -> {
            BlockPos found = null;

            for (CompletableFuture<Optional<CompoundTag>> read : reads) {
                Optional<CompoundTag> optional = read.join();
                if (optional.isEmpty()) continue;
                CompoundTag tag = optional.get();
                int count = 0;
                if (tag.contains("fabric:attachments") && tag.getCompound("fabric:attachments").contains("cobblemonraiddens:raid_count")) {
                    count = tag.getCompound("fabric:attachments").getInt("cobblemonraiddens:raid_count");
                }
                if (count == 0) continue;

                ListTag blockEntities = tag.getList("block_entities", Tag.TAG_COMPOUND);
                for (int j = 0; j < blockEntities.size(); j++) {
                    CompoundTag blockEntity = blockEntities.getCompound(j);
                    if (!blockEntity.getString("id").equals("cobblemonraiddens:raid_crystal_block_entity")) continue;
                    found = new BlockPos(blockEntity.getInt("x"), blockEntity.getInt("y"), blockEntity.getInt("z"));
                    break;
                }
                if (found != null) break;
            }

            BlockPos result = found;

            level.getServer().execute(() -> {
                if (result != null) itemStack.set(ModComponents.SCANNER_TARGET.value(), result);
                else if (this.index < MAX_CHUNKS) this.scan(level, itemStack, x, z);
            });
        });
    }
}
