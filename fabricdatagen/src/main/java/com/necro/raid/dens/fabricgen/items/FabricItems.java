package com.necro.raid.dens.fabricgen.items;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.items.ModItems;
import com.necro.raid.dens.common.items.item.*;
import com.necro.raid.dens.common.showdown.bagitems.CheerBagItem;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

public class FabricItems {
    public static void registerItems() {
        ModItems.RAID_POUCH = registerItem("raid_pouch", new RaidPouchItem());
        ModItems.ATTACK_CHEER = registerItem("cheer_attack", new CheerItem(CheerBagItem.CheerType.ATTACK));
        ModItems.DEFENSE_CHEER = registerItem("cheer_defense", new CheerItem(CheerBagItem.CheerType.DEFENSE));
        ModItems.HEAL_CHEER = registerItem("cheer_heal", new CheerItem(CheerBagItem.CheerType.HEAL));
        ModItems.RAID_SHARD = registerItem("raid_shard", new RaidShardItem());
        ModItems.CATCHING_CHARM = registerItem("catching_charm", new CatchingCharmItem());
        ModItems.RAIDITE = registerItem("raidite", new Item(new Item.Properties()));
        ModItems.WISHING_PIECE = registerItem("wishing_piece", new WishingPieceItem());
        ModItems.RAID_FLARE = registerItem("raid_flare", new RaidFlareItem());
        ModItems.RAID_SCANNER = registerItem("raid_scanner", new RaidScannerItem());
    }

    private static Holder<Item> registerItem(String name, Item item) {
        return Registry.registerForHolder(
            BuiltInRegistries.ITEM,
            ResourceLocation.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, name),
            item
        );
    }
}
