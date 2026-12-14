package com.necro.raid.dens.fabric.mixins;

import com.necro.raid.dens.common.items.ModItems;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin extends ItemCombinerMenu {
    @Final
    @Shadow
    private DataSlot cost;

    public AnvilMenuMixin(@Nullable MenuType<?> menuType, int i, Inventory inventory, ContainerLevelAccess containerLevelAccess) {
        super(menuType, i, inventory, containerLevelAccess);
    }

    @Inject(method = "createResult", at = @At("TAIL"))
    private void overrideRepairCost(CallbackInfo ci) {
        ItemStack input = this.getSlot(0).getItem();
        ItemStack ingredient = this.getSlot(1).getItem();
        if (input.is(ModItems.RAID_SCANNER) && ingredient.is(ModItems.RAIDITE)) cost.set(1);
    }
}
