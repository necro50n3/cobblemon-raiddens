package com.necro.raid.dens.neoforge.worldgen;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.data.world.RaidChunkState;
import com.necro.raid.dens.common.worldgen.DataAttacher;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public class NeoForgeChunkAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, CobblemonRaidDens.MOD_ID);

    public static final Supplier<AttachmentType<RaidChunkState>> RAID_CHUNK = ATTACHMENTS.register("raid_chunk", () -> AttachmentType.builder(() -> RaidChunkState.NOT_GENERATED).serialize(RaidChunkState.CODEC).build());

    public static void registerAttachments() {
        DataAttacher.CHUNK = DataAttacher.initialize(
            (chunk, state) -> chunk.setData(RAID_CHUNK.get(), state),
            chunk -> {
                RaidChunkState state = chunk.getExistingDataOrNull(RAID_CHUNK.get());
                return state != null ? state : RaidChunkState.NOT_GENERATED;
            }
        );
    }
}
