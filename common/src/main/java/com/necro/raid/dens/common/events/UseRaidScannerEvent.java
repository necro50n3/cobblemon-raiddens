package com.necro.raid.dens.common.events;

import com.cobblemon.mod.common.api.events.Cancelable;
import com.necro.raid.dens.common.items.item.RaidScannerItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * An event that is fired when a player uses a raid scanner.
 * <p>
 * @see RaidScannerItem
 */
public class UseRaidScannerEvent extends Cancelable {
    private final ServerPlayer player;
    private final ItemStack raidScanner;
    private final ServerLevel level;

    public UseRaidScannerEvent(ServerPlayer player, ItemStack raidScanner, ServerLevel level) {
        this.player = player;
        this.raidScanner = raidScanner;
        this.level = level;
    }

    public ServerPlayer player() {
        return this.player;
    }

    public ItemStack raidScanner() {
        return this.raidScanner;
    }

    public ServerLevel level() {
        return this.level;
    }
}
