package com.necro.raid.dens.common.mixins.structure;

import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ThreadedLevelLightEngine.class)
public interface ThreadedLevelLightEngineAccessor {
    @Invoker("updateChunkStatus")
    void updateRaidDenChunkStatus(ChunkPos chunkPos);
}
