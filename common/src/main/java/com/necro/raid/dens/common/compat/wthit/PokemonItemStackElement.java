package com.necro.raid.dens.common.compat.wthit;

import com.mojang.blaze3d.systems.RenderSystem;
import com.necro.raid.dens.common.client.config.RaidConfigSync;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

public class PokemonItemStackElement extends ScalableComponent {
    private final boolean hasKnowledge;

    public PokemonItemStackElement(ItemStack stack, float scale, boolean hasKnowledge) {
        super(stack, scale);
        this.hasKnowledge = hasKnowledge;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int x, int y, DeltaTracker delta) {
        if (this.shouldSilhouette()) RenderSystem.setShaderColor(0.0F, 0.0F, 0.0F, 1.0F);
        super.render(guiGraphics, x, y, delta);
        if (this.shouldSilhouette()) RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private boolean shouldSilhouette() {
        return RaidConfigSync.obscure.shouldObscure(hasKnowledge);
    }
}
