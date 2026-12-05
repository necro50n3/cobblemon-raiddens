package com.necro.raid.dens.neoforge.worldgen;

import com.mojang.serialization.Codec;
import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.data.world.ChunkQueue;
import com.necro.raid.dens.common.worldgen.DataAttacher;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public class NeoForgeChunkAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, CobblemonRaidDens.MOD_ID);

    public static final Supplier<AttachmentType<Integer>> RAID_COUNT = ATTACHMENTS.register("raid_count", () -> AttachmentType.builder(() -> -1).serialize(Codec.INT).sync(ByteBufCodecs.fromCodec(Codec.INT)).build());
    public static final Supplier<AttachmentType<ChunkQueue>> LEVEL_QUEUE = ATTACHMENTS.register("level_queue", () -> AttachmentType.builder(ChunkQueue::new).serialize(ChunkQueue.CODEC).build());

    public static void registerAttachments() {
        DataAttacher.CHUNK = DataAttacher.initialize(
            (chunk, count) -> {
                chunk.setData(RAID_COUNT.get(), count);
                chunk.setUnsaved(true);
            },
            chunk -> {
                Integer count = chunk.getExistingDataOrNull(RAID_COUNT.get());
                return count != null ? count : -1;
            }
        );
        DataAttacher.LEVEL = DataAttacher.initialize(
            (level, queue) -> level.setData(LEVEL_QUEUE.get(), queue),
            level -> {
                ChunkQueue queue = level.getExistingDataOrNull(LEVEL_QUEUE.get());
                return queue != null ? queue : new ChunkQueue();
            }
        );
    }
}
