package com.necro.raid.dens.common.compat.wthit;

import com.cobblemon.mod.common.api.pokedex.PokedexEntryProgress;
import com.cobblemon.mod.common.client.CobblemonClient;
import com.cobblemon.mod.common.item.PokemonItem;
import com.necro.raid.dens.common.blocks.block.RaidCrystalBlock;
import com.necro.raid.dens.common.blocks.entity.RaidCrystalBlockEntity;
import com.necro.raid.dens.common.client.ClientRaidRegistry;
import com.necro.raid.dens.common.client.config.RaidConfigSync;
import com.necro.raid.dens.common.compat.ModCompat;
import com.necro.raid.dens.common.data.raid.RaidBoss;
import com.necro.raid.dens.common.data.raid.RaidFeature;
import com.necro.raid.dens.common.data.raid.RaidTier;
import com.necro.raid.dens.common.data.raid.RaidType;
import mcp.mobius.waila.api.*;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

public class RaidCrystalComponents implements IBlockComponentProvider {
    @Override
    public ITooltipComponent getIcon(IBlockAccessor accessor, IPluginConfig config) {
        BlockEntity blockEntity = accessor.getBlockEntity();
        if (!(blockEntity instanceof RaidCrystalBlockEntity raidCrystal)) return null;
        RaidBoss raidBoss = ClientRaidRegistry.getRaidBoss(raidCrystal.getRaidBossLocation());
        if (raidBoss == null || raidBoss.getDisplaySpecies() == null) return null;

        ItemStack stack = PokemonItem.from(raidBoss.getDisplaySpecies(), raidBoss.getDisplayAspects(), 1, null);
        boolean hasKnowledge = CobblemonClient.INSTANCE.getClientPokedexData().getKnowledgeForSpecies(raidBoss.getDisplaySpecies().getResourceIdentifier()) != PokedexEntryProgress.UNREGISTERED;
        return new PokemonItemStackElement(stack, 1.5F, hasKnowledge);
    }

    private ITooltipComponent getTeraTypeIcon(RaidType type) {
        String string = String.format("mega_showdown:textures/gui/summary/tera_types/%s.png", type.getSerializedName());
        return new TeraTypeComponent(ResourceLocation.parse(string), 32, 32);
    }

    private ITooltipComponent getElementalTypeIcon(RaidType type) {
        String string = "cobblemon:textures/gui/types_small.png";
        return new ElementalTypeComponent(ResourceLocation.parse(string), 324, 18, type);
    }

    @Override
    public void appendHead(ITooltip tooltip, IBlockAccessor accessor, IPluginConfig config) {
        BlockEntity blockEntity = accessor.getBlockEntity();
        if (!(blockEntity instanceof RaidCrystalBlockEntity)) return;
        BlockState blockState = accessor.getBlockState();
        RaidType type = blockState.getValue(RaidCrystalBlock.RAID_TYPE);

        ITooltipLine line = tooltip.getLine(WailaConstants.OBJECT_NAME_TAG);
        if (line == null) return;
        line.with(Component.literal(" "));

        if (type != RaidType.STELLAR){
            line.with(this.getElementalTypeIcon(type));
        }
        else if (ModCompat.MEGA_SHOWDOWN.isLoaded()) {
            line.with(this.getTeraTypeIcon(type));
        }
    }

    @Override
    public void appendBody(ITooltip tooltip, IBlockAccessor accessor, IPluginConfig config) {
        BlockEntity blockEntity = accessor.getBlockEntity();
        if (!(blockEntity instanceof RaidCrystalBlockEntity raidCrystal)) return;
        BlockState blockState = accessor.getBlockState();

        RaidBoss raidBoss = ClientRaidRegistry.getRaidBoss(raidCrystal.getRaidBossLocation());
        if (raidBoss == null || raidBoss.getDisplaySpecies() == null) return;

        RaidTier tier = blockState.getValue(RaidCrystalBlock.RAID_TIER);

        boolean hasKnowledge = CobblemonClient.INSTANCE.getClientPokedexData().getKnowledgeForSpecies(raidBoss.getDisplaySpecies().getResourceIdentifier()) != PokedexEntryProgress.UNREGISTERED;
        boolean shouldObscure = RaidConfigSync.obscure.shouldObscure(hasKnowledge);

        MutableComponent component = shouldObscure ? Component.literal("???") : raidBoss.getDisplaySpecies().getTranslatedName();
        Component feature = Component.translatable(RaidFeature.getTranslatable(raidBoss.getFeature()));
        component.append(" | ").append(feature);
        component.append(" | ").append(tier.getStars());
        tooltip.addLine(component);

        CompoundTag serverData = accessor.getData().raw();
        if (serverData.contains("player_count") || serverData.contains("next_reset")) {
            MutableComponent component1 = Component.empty();
            if (serverData.contains("player_count")) {
                component1.append(Component.translatable("jade.cobblemonraiddens.player_count", serverData.getInt("player_count")));
                if (serverData.contains("next_reset")) component1.append(" | ");
            }
            if (serverData.contains("next_reset")) component1.append(serverData.getString("next_reset"));
            if (!component1.equals(Component.empty())) tooltip.addLine(component1);
        }

        int catches = raidBoss.getMaxCatches();
        float catchRate = raidBoss.getCatchRate();
        if (catches == 0 || catchRate == 0F) tooltip.addLine(new ScalableComponent(Component.translatable("jade.cobblemonraiddens.not_catchable").withStyle(ChatFormatting.ITALIC).withStyle(ChatFormatting.GRAY), 0.5f));
        else {
            MutableComponent component1 = Component.empty();
            List<Component> parts = new ArrayList<>();
            if (catchRate < 1F) parts.add(Component.translatable("jade.cobblemonraiddens.catch_rate", Math.round(catchRate * 100)).withStyle(ChatFormatting.ITALIC).withStyle(ChatFormatting.GRAY));
            if (catches > 0) parts.add(Component.translatable("jade.cobblemonraiddens.max_catches", catches).withStyle(ChatFormatting.ITALIC).withStyle(ChatFormatting.GRAY));
            if (parts.size() == 2) parts.add(1, Component.literal(" | ").withStyle(ChatFormatting.ITALIC).withStyle(ChatFormatting.GRAY));
            if (!parts.isEmpty()) {
                parts.forEach(component1::append);
                tooltip.addLine(new ScalableComponent(component1, 0.5f));
            }
        }
    }
}
