package com.necro.raid.dens.neoforge.mixins.den;

import com.necro.raid.dens.common.util.StructureTemplateHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(StructureTemplate.class)
public abstract class StructureTemplateMixin implements StructureTemplateHelper {
    @Shadow
    protected abstract void addEntitiesToWorld(ServerLevelAccessor arg, BlockPos arg2, StructurePlaceSettings placementIn);

    @Override
    public void crd_placeEntities(ServerLevel level, BlockPos offset) {
        StructurePlaceSettings settings = new StructurePlaceSettings();
        settings.setFinalizeEntities(false);
        this.addEntitiesToWorld(level, offset, settings);
    }
}
