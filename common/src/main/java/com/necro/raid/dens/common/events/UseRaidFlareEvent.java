package com.necro.raid.dens.common.events;

import com.cobblemon.mod.common.api.events.Cancelable;
import com.cobblemon.mod.common.api.npc.NPCClass;
import com.necro.raid.dens.common.items.item.RaidFlareItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * An event that is fired when a player uses a raid flare in a raid battle.
 * <p>
 * @see RaidFlareItem
 */
public class UseRaidFlareEvent extends Cancelable {
    private final ServerPlayer player;
    private final ItemStack raidFlare;
    private final NPCClass npc;

    public UseRaidFlareEvent(ServerPlayer player, ItemStack raidShard, NPCClass npc) {
        this.player = player;
        this.raidFlare = raidShard;
        this.npc = npc;
    }

    public ServerPlayer player() {
        return this.player;
    }

    public ItemStack raidFlare() {
        return this.raidFlare;
    }

    public NPCClass npc() {
        return this.npc;
    }
}
