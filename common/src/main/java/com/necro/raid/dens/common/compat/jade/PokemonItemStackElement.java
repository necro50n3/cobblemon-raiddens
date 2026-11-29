package com.necro.raid.dens.common.compat.jade;

import com.mojang.blaze3d.systems.RenderSystem;
import com.necro.raid.dens.common.client.config.RaidConfigSync;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec2;
import org.jetbrains.annotations.Nullable;
import snownee.jade.api.ui.Element;
import snownee.jade.overlay.DisplayHelper;

public class PokemonItemStackElement extends Element {
    private final ItemStack itemStack;
    private final float scale;
    private final boolean hasKnowledge;

    public PokemonItemStackElement(ItemStack itemStack, float scale, boolean hasKnowledge) {
        this.itemStack = itemStack;
        this.scale = scale;
        this.hasKnowledge = hasKnowledge;
    }

    @Override
    public Vec2 getSize() {
        int size = Mth.floor(18.0F * this.scale);
        return new Vec2((float) size, (float) size);
    }

    @Override
    public void render(GuiGraphics guiGraphics, float x, float y, float maxX, float maxY) {
        if (!(DisplayHelper.INSTANCE.opacity() < 0.5F)) {
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(x + 1.0F, y + 1.0F, 0.0F);
            guiGraphics.pose().scale(this.scale, this.scale, this.scale);
            if (this.shouldSilhouette()) RenderSystem.setShaderColor(0.0F, 0.0F, 0.0F, 1.0F);
            guiGraphics.renderFakeItem(this.getItem(), 0, 0);
            if (this.shouldSilhouette()) RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            guiGraphics.pose().popPose();
        }
    }

    private boolean shouldSilhouette() {
        return RaidConfigSync.obscure.shouldObscure(hasKnowledge);
    }

    public @Nullable String getMessage() {
        return this.getItem().isEmpty() ? null : "%s %s".formatted(this.getItem().getCount(), this.getItem().getHoverName().getString());
    }

    public ItemStack getItem() {
        return this.itemStack;
    }
}
