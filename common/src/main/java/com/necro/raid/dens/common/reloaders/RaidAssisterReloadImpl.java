package com.necro.raid.dens.common.reloaders;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.compat.ModCompat;
import com.necro.raid.dens.common.data.support.RaidAssister;
import com.necro.raid.dens.common.data.support.RaidNPC;
import com.necro.raid.dens.common.data.support.RaidTrainer;
import com.necro.raid.dens.common.registry.CustomRaidRegistries;
import net.minecraft.resources.ResourceLocation;

public class RaidAssisterReloadImpl extends AbstractReloadImpl {
    public RaidAssisterReloadImpl() {
        super("raid/npc", DataType.JSON);
    }

    @Override
    protected void preLoad() {
        CobblemonRaidDens.LOGGER.info("Registering raid NPCs");
        CustomRaidRegistries.RAID_ASSISTER_REGISTRY.clear();
    }

    @Override
    protected void onLoad(ResourceLocation key, JsonObject object) {
        RaidAssister assister;
        if (ModCompat.RCT_MOD.isLoaded() && object.has("trainer")) assister = RaidAssister.GSON.fromJson(object, RaidTrainer.class);
        else if (object.has("trainer")) {
            this.onError(key, new JsonParseException("Attempted to register RCT Trainer without RCT installed"));
            return;
        }
        else if (object.has("npc")) assister = RaidAssister.GSON.fromJson(object, RaidNPC.class);
        else {
            this.onError(key, new JsonParseException("Missing required key \"trainer\" or \"npc\""));
            return;
        }
        assister.setId(key);
        CustomRaidRegistries.RAID_ASSISTER_REGISTRY.register(key, assister);
    }

    @Override
    protected void onError(ResourceLocation id, Exception e) {
        CobblemonRaidDens.LOGGER.error("Failed to load raid NPC {}", id, e);
    }

    @Override
    protected void postLoad() {
        CobblemonRaidDens.LOGGER.info("Registered {} raid NPCs", CustomRaidRegistries.RAID_ASSISTER_REGISTRY.keySet().size());
    }
}
