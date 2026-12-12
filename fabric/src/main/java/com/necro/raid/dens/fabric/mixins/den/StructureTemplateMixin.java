package com.necro.raid.dens.fabric.mixins.den;

import com.necro.raid.dens.common.util.StructureTemplateHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(StructureTemplate.class)
public abstract class StructureTemplateMixin implements StructureTemplateHelper {
    @Shadow
    protected abstract void placeEntities(ServerLevelAccessor serverLevelAccessor, BlockPos blockPos, Mirror mirror, Rotation rotation, BlockPos blockPos2, @Nullable BoundingBox boundingBox, boolean bl);

    @Override
    public void crd_placeEntities(ServerLevel level, BlockPos offset) {
        this.placeEntities(level, offset, Mirror.NONE, Rotation.NONE, offset, null, false);
    }
}
