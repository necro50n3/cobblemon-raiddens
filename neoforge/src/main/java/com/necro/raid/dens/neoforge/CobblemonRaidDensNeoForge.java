package com.necro.raid.dens.neoforge;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.compat.ModCompat;
import com.necro.raid.dens.neoforge.advancements.NeoForgeCriteriaTriggers;
import com.necro.raid.dens.neoforge.blocks.NeoForgeBlocks;
import com.necro.raid.dens.neoforge.components.NeoForgeComponents;
import com.necro.raid.dens.neoforge.dimensions.NeoForgeDimensions;
import com.necro.raid.dens.neoforge.events.CommandsRegistrationEvent;
import com.necro.raid.dens.neoforge.loot.NeoForgeLootConditions;
import com.necro.raid.dens.neoforge.loot.NeoForgeLootFunctions;
import com.necro.raid.dens.neoforge.items.*;
import com.necro.raid.dens.neoforge.sound.NeoForgeSounds;
import com.necro.raid.dens.neoforge.statistics.NeoForgeStatistics;
import com.necro.raid.dens.neoforge.worldgen.NeoForgeChunkAttachments;
import com.necro.raid.dens.neoforge.worldgen.NeoForgeFeatures;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;

@Mod(CobblemonRaidDens.MOD_ID)
public class CobblemonRaidDensNeoForge {
    @SuppressWarnings("unused")
    public CobblemonRaidDensNeoForge(IEventBus modBus, ModContainer container) {
        ModCompat.setComparator((actual, compare) -> new DefaultArtifactVersion(actual).compareTo(new DefaultArtifactVersion(compare)));
        for (ModCompat mod : ModCompat.values()) {
            ModList.get().getModContainerById(mod.getModid()).ifPresent(modContainer -> {
                mod.setLoaded(true);
                mod.setVersion(modContainer.getModInfo().getVersion().toString());
            });
        }

        CobblemonRaidDens.init();

        NeoForgeBlocks.registerBlocks();
        NeoForgeBlocks.BLOCKS.register(modBus);
        NeoForgeBlocks.BLOCK_ENTITIES.register(modBus);
        NeoForgeComponents.registerDataComponents();
        NeoForgeComponents.DATA_COMPONENT_TYPES.register(modBus);
        NeoForgeItems.registerItems();
        NeoForgeItems.ITEMS.register(modBus);
        NeoForgePredicates.registerPredicates();
        NeoForgePredicates.PREDICATES.register(modBus);
        NeoForgeDimensions.CHUNK_GENERATORS.register(modBus);
        NeoForgeFeatures.registerFeatures();
        NeoForgeFeatures.FEATURES.register(modBus);
        NeoForgeLootConditions.registerLootConditions();
        NeoForgeLootConditions.LOOT_CONDITION_TYPES.register(modBus);
        NeoForgeLootFunctions.registerLootFunctions();
        NeoForgeLootFunctions.LOOT_FUNCTION_TYPES.register(modBus);
        NeoForgeSounds.registerSounds();
        NeoForgeSounds.SOUNDS.register(modBus);
        NeoForgeStatistics.registerStatistics();
        NeoForgeStatistics.CUSTOM_STATS.register(modBus);
        NeoForgeCriteriaTriggers.registerCriteriaTriggers();
        NeoForgeCriteriaTriggers.TRIGGERS.register(modBus);
        RaidDenTab.CREATIVE_TABS.register(modBus);
        NeoForgeChunkAttachments.registerAttachments();
        NeoForgeChunkAttachments.ATTACHMENTS.register(modBus);

        NeoForge.EVENT_BUS.addListener(CommandsRegistrationEvent::registerCommands);
    }
}
