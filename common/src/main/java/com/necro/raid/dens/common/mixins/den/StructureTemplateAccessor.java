package com.necro.raid.dens.common.mixins.den;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;
import java.util.Optional;

@Mixin(StructureTemplate.class)
public interface StructureTemplateAccessor {
    @Accessor("entityInfoList")
    List<StructureTemplate.StructureEntityInfo> crd_getEntityInfoList();

    @Invoker("createEntityIgnoreException")
    static Optional<Entity> crd_createEntityIgnoreException(ServerLevelAccessor level, CompoundTag tag) {
        throw new AssertionError();
    }
}
