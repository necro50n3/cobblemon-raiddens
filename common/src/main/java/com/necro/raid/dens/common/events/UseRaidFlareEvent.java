package com.necro.raid.dens.common.events;

import com.cobblemon.mod.common.api.events.Cancelable;
import com.necro.raid.dens.common.data.support.RaidAssister;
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
    private final RaidAssister assister;

    public UseRaidFlareEvent(ServerPlayer player, ItemStack raidFlare, RaidAssister assister) {
        this.player = player;
        this.raidFlare = raidFlare;
        this.assister = assister;
    }

    public ServerPlayer player() {
        return this.player;
    }

    public ItemStack raidFlare() {
        return this.raidFlare;
    }

    public RaidAssister assister() {
        return this.assister;
    }
}
