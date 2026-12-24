package com.necro.raid.dens.fabric;

import com.mojang.serialization.Codec;
import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.commands.RaidAdminCommands;
import com.necro.raid.dens.common.commands.RaidDenCommands;
import com.necro.raid.dens.common.commands.RaidNPCCommands;
import com.necro.raid.dens.common.commands.RaidSpawnCommands;
import com.necro.raid.dens.common.compat.ModCompat;
import com.necro.raid.dens.common.data.support.NPCUnlockData;
import com.necro.raid.dens.common.data.world.ChunkQueue;
import com.necro.raid.dens.common.dimensions.ModDimensions;
import com.necro.raid.dens.common.network.*;
import com.necro.raid.dens.common.registry.generator.RaidGenerator;
import com.necro.raid.dens.common.util.*;
import com.necro.raid.dens.common.util.DataAttacher;
import com.necro.raid.dens.fabric.advancements.FabricCriteriaTriggers;
import com.necro.raid.dens.fabric.blocks.FabricBlocks;
import com.necro.raid.dens.fabric.components.FabricComponents;
import com.necro.raid.dens.fabric.events.*;
import com.necro.raid.dens.fabric.events.reloader.*;
import com.necro.raid.dens.fabric.items.FabricItems;
import com.necro.raid.dens.fabric.items.FabricPredicates;
import com.necro.raid.dens.fabric.items.RaidDenTab;
import com.necro.raid.dens.fabric.dimensions.FabricDimensions;
import com.necro.raid.dens.fabric.loot.FabricLootConditions;
import com.necro.raid.dens.fabric.loot.FabricLootFunctions;
import com.necro.raid.dens.fabric.network.NetworkMessages;
import com.necro.raid.dens.fabric.sound.FabricSounds;
import com.necro.raid.dens.fabric.statistics.FabricStatistics;
import com.necro.raid.dens.fabric.worldgen.FabricFeatures;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.item.v1.EnchantmentEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.fabric.impl.resource.loader.ResourceManagerHelperImpl;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;

public class CobblemonRaidDensFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        ModCompat.setComparator((actual, compare) -> {
            try { return Version.parse(actual).compareTo(Version.parse(compare)); }
            catch (VersionParsingException e) { throw new RuntimeException(e); }
        });
        for (ModCompat mod : ModCompat.values()) {
            FabricLoader.getInstance().getModContainer(mod.getModid()).ifPresent(modContainer -> {
                mod.setLoaded(true);
                mod.setVersion(modContainer.getMetadata().getVersion().getFriendlyString());
            });
        }

        CobblemonRaidDens.init();

        AttachmentType<Integer> raidCount = AttachmentRegistry.create(ResourceLocation.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "raid_count"), builder -> builder
            .persistent(Codec.INT)
            .syncWith(ByteBufCodecs.fromCodec(Codec.INT), AttachmentSyncPredicate.all())
        );
        DataAttacher.CHUNK = DataAttacher.initialize((chunk, count) -> {
            chunk.setAttached(raidCount, count);
            chunk.setUnsaved(true);
        }, chunk -> chunk.getAttachedOrElse(raidCount, -1));

        AttachmentType<ChunkQueue> levelQueue = AttachmentRegistry.create(ResourceLocation.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "level_queue"), builder -> builder.persistent(ChunkQueue.CODEC));
        DataAttacher.LEVEL = DataAttacher.initialize((level, queue) -> level.setAttached(levelQueue, queue), level -> level.getAttachedOrElse(levelQueue, new ChunkQueue()));

        AttachmentType<NPCUnlockData> npcUnlockData = AttachmentRegistry.create(ResourceLocation.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "npc_unlock_data"), builder -> builder.persistent(NPCUnlockData.CODEC).copyOnDeath());
        DataAttacher.PLAYER = DataAttacher.initialize((player, data) -> player.setAttached(npcUnlockData, data), player -> {
            NPCUnlockData data = player.getAttached(npcUnlockData);
            if (data == null) {
                data = new NPCUnlockData();
                player.setAttached(npcUnlockData, data);
            }
            return data;
        });

        NetworkMessages.registerPayload();
        FabricBlocks.registerBlocks();
        FabricComponents.registerDataComponents();
        FabricItems.registerItems();
        FabricDimensions.registerChunkGenerator();
        FabricPredicates.registerPredicates();
        FabricFeatures.registerFeatures();
        FabricLootConditions.registerLootConditions();
        FabricLootFunctions.registerLootFunctions();
        FabricSounds.registerSounds();
        FabricStatistics.registerStatistics();
        FabricCriteriaTriggers.registerCriteriaTriggers();
        RaidDenTab.registerItemGroups();

        ServerLifecycleEvents.SERVER_STARTING.register(ModEvents::onServerStarting);
        ServerLifecycleEvents.SERVER_STARTED.register(ModEvents::onServerStarted);
        ServerLifecycleEvents.SERVER_STOPPING.register(ModEvents::onServerClose);
        ServerPlayConnectionEvents.JOIN.register(ModEvents::onPlayerJoin);
        ServerPlayConnectionEvents.DISCONNECT.register(ModEvents::onPlayerDisconnect);
        ServerTickEvents.END_SERVER_TICK.register(ModEvents::commonTick);
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register(ModDimensions::onDimensionChange);
        CommandRegistrationCallback.EVENT.register(RaidAdminCommands::register);
        CommandRegistrationCallback.EVENT.register(RaidDenCommands::register);
        CommandRegistrationCallback.EVENT.register(RaidSpawnCommands::register);
        CommandRegistrationCallback.EVENT.register(RaidNPCCommands::register);
        PlayerBlockBreakEvents.BEFORE.register(RaidUtils::canBreak);
        UseBlockCallback.EVENT.register(RaidUtils::canPlace);
        UseItemCallback.EVENT.register(ModEvents::onUseItem);
        EnchantmentEvents.ALLOW_ENCHANTING.register(ModEvents::onEnchanting);
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register(((player, joined) -> RaidDenNetworkMessages.SYNC_REGISTRY.accept(player)));

        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, manager, success) -> {
            if (success) {
                RaidGenerator.INSTANCE.generate();
                RaidGenerator.INSTANCE.registerRaids();
            }
        });

        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new RaidBossReloadListener());
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new RaidBucketReloadListener());
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new RaidDenPoolReloadListener());
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new RaidTemplateReloadListener());
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new RaidTagReloadListener());
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new BossAdditionsReloadListener());
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new StatusEffectsReloadListener());
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new RaidSupportReloadListener());
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new RaidAssisterReloadListener());

        if (ModCompat.CREATE.isLoaded()) this.registerDatapack("raiddenscreatecompat", "Raid Dens Create Compat");
        if (ModCompat.MEKANISM.isLoaded()) this.registerDatapack("raiddensmekanismcompat", "Raid Dens Mekanism Compat");
        if (ModCompat.MEGA_SHOWDOWN.isLoaded()) this.registerDatapack("msdadvancements", "Raid Dens MSD Advancements");
    }

    @SuppressWarnings("all")
    private void registerDatapack(String path, String name) {
        ModContainer mod = FabricLoader.getInstance().getModContainer(CobblemonRaidDens.MOD_ID).orElseThrow();
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, path);
        String subPath = "datapacks/" + path;
        ResourceManagerHelperImpl.registerBuiltinResourcePack(id, subPath, mod, Component.literal(name), ResourcePackActivationType.ALWAYS_ENABLED);
    }
}
