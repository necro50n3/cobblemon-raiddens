package com.necro.raid.dens.common.reloaders;

import com.google.gson.JsonObject;
import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.data.support.RaidNPC;
import com.necro.raid.dens.common.registry.CustomRaidRegistries;
import net.minecraft.resources.ResourceLocation;

public class RaidNPCReloadImpl extends AbstractReloadImpl {
    public RaidNPCReloadImpl() {
        super("raid/npc", DataType.JSON);
    }

    @Override
    protected void preLoad() {
        CobblemonRaidDens.LOGGER.info("Registering raid NPCs");
        CustomRaidRegistries.RAID_NPC_REGISTRY.clear();
    }

    @Override
    protected void onLoad(ResourceLocation key, JsonObject object) {
        CobblemonRaidDens.LOGGER.info("Loading raid NPC {}", key);
        RaidNPC npc = RaidNPC.GSON.fromJson(object, RaidNPC.class);
        npc.setId(key);
        CustomRaidRegistries.RAID_NPC_REGISTRY.register(key, npc);
    }

    @Override
    protected void onError(ResourceLocation id, Exception e) {
        CobblemonRaidDens.LOGGER.error("Failed to load raid NPC {}", id, e);
    }

    @Override
    protected void postLoad() {
        CobblemonRaidDens.LOGGER.info("Registered {} raid NPCs", CustomRaidRegistries.RAID_NPC_REGISTRY.keySet().size());
    }
}
