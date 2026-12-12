package com.necro.raid.dens.common.util;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

public interface StructureTemplateHelper {
    void crd_placeEntities(ServerLevel level, BlockPos offset);
}
