package com.necro.raid.dens.fabric;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.CobblemonRaidDensClient;
import com.necro.raid.dens.common.blocks.ModBlocks;
import com.necro.raid.dens.common.client.ClientHud;
import com.necro.raid.dens.common.client.block.RaidCrystalBeamRenderer;
import com.necro.raid.dens.common.client.block.RaidCrystalRenderer;
import com.necro.raid.dens.common.client.block.RaidHomeRenderer;
import com.necro.raid.dens.common.client.config.RaidConfigSync;
import com.necro.raid.dens.common.client.tooltip.ProgressTooltip;
import com.necro.raid.dens.common.client.tooltip.ProgressTooltipData;
import com.necro.raid.dens.common.components.ModComponents;
import com.necro.raid.dens.common.items.ModItems;
import com.necro.raid.dens.fabric.client.FabricHud;
import com.necro.raid.dens.fabric.client.keybind.FabricKeybinds;
import com.necro.raid.dens.fabric.events.ModEvents;
import com.necro.raid.dens.fabric.network.NetworkMessages;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.TooltipComponentCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public class CobblemonRaidDensFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        CobblemonRaidDensClient.init();
        NetworkMessages.registerS2CPayload();

        ClientHud.init();
        FabricKeybinds.registerKeybinds();

        BlockEntityRenderers.register(ModBlocks.RAID_CRYSTAL_BLOCK_ENTITY.value(), RaidCrystalRenderer::new);
        BlockEntityRenderers.register(ModBlocks.RAID_HOME_BLOCK_ENTITY.value(), RaidHomeRenderer::new);

        ClientTickEvents.END_CLIENT_TICK.register(ModEvents::clientTick);
        HudRenderCallback.EVENT.register(new FabricHud());
        TooltipComponentCallback.EVENT.register(component -> component instanceof ProgressTooltipData(double progress, double total) ? new ProgressTooltip(progress, total) : null);
        WorldRenderEvents.LAST.register(context -> RaidCrystalBeamRenderer.tick(context.matrixStack(), (MultiBufferSource.BufferSource) context.consumers()));

        ItemProperties.register(
            ModItems.RAID_SHARD.value(),
            ResourceLocation.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "raid_energy"),
            ((itemStack, level, entity, seed) -> {
                float energy = itemStack.getOrDefault(ModComponents.RAID_ENERGY.value(), 0);
                return energy / ((float) RaidConfigSync.required_energy);
            })
        );

        ItemProperties.register(
            ModItems.RAID_SCANNER.value(),
            ResourceLocation.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "facing_crystal"),
            ((itemStack, level, entity, seed) -> {
                GlobalPos globalPos = itemStack.get(ModComponents.SCANNER_TARGET.value());
                if (globalPos == null || entity == null || level == null) return 0F;
                else if (!level.dimension().equals(globalPos.dimension())) return 0.25F;
                Vec3 target = globalPos.pos().getBottomCenter().subtract(entity.position()).multiply(1, 0, 1).normalize();
                Vec3 facing = entity.getLookAngle().multiply(1, 0, 1).normalize();
                double dot = facing.dot(target);

                if (dot >= Math.cos(Math.toRadians(15))) return 0.75F;
                if (dot >= 0.0) return 0.5F;
                return 0.25F;
            })
        );
    }
}
