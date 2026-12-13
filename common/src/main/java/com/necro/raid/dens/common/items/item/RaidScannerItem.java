package com.necro.raid.dens.common.items.item;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.components.ModComponents;
import com.necro.raid.dens.common.events.RaidEvents;
import com.necro.raid.dens.common.events.UseRaidScannerEvent;
import com.necro.raid.dens.common.items.ModItems;
import com.necro.raid.dens.common.util.RaidUtils;
import com.necro.raid.dens.common.util.ScannerUtils;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public class RaidScannerItem extends Item {
    private static final SoundEvent SOUND = SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "item.raid_scanner"));
    private static final int MAX_DAMAGE = 64;

    public RaidScannerItem() {
        super(new Properties().durability(MAX_DAMAGE).stacksTo(1));
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack itemStack = player.getItemInHand(hand);
        if (itemStack.getDamageValue() >= MAX_DAMAGE) return InteractionResultHolder.fail(itemStack);

        if (!level.isClientSide()) {
            if (RaidUtils.isRaidDimension(level)) return InteractionResultHolder.fail(itemStack);
            UseRaidScannerEvent event = new UseRaidScannerEvent((ServerPlayer) player, itemStack, (ServerLevel) level);
            if (!RaidEvents.USE_RAID_SCANNER.postWithResult(event)) return InteractionResultHolder.fail(itemStack);

            if (itemStack.has(ModComponents.SCANNER_TARGET.value())) {
                itemStack.remove(ModComponents.SCANNER_TARGET.value());
                return InteractionResultHolder.sidedSuccess(itemStack, true);
            }

            int x = SectionPos.blockToSectionCoord(player.blockPosition().getX());
            int z = SectionPos.blockToSectionCoord(player.blockPosition().getZ());
            new ScannerUtils().scan((ServerLevel) level, player.blockPosition(), itemStack, x, z);

            if (!player.hasInfiniteMaterials()) itemStack.setDamageValue(itemStack.getDamageValue() + 1);
            player.awardStat(Stats.ITEM_USED.get(this));
            CriteriaTriggers.CONSUME_ITEM.trigger((ServerPlayer) player, itemStack);
            player.getCooldowns().addCooldown(this, 200);

            ((ServerPlayer) player).connection.send(new ClientboundSoundPacket(
                BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SOUND),
                SoundSource.PLAYERS,
                player.getX(),
                player.getEyeY(),
                player.getZ(),
                0.8F,
                0.8F,
                player.getRandom().nextLong()
            ));
        }

        return InteractionResultHolder.sidedSuccess(itemStack, level.isClientSide());
    }

    @Override
    public boolean isEnchantable(@NotNull ItemStack itemStack) {
        return false;
    }

    @SuppressWarnings("unused")
    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        return false;
    }

    @SuppressWarnings("unused")
    public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
        return false;
    }

    @Override
    public boolean isValidRepairItem(@NotNull ItemStack itemStack, @NotNull ItemStack ingredient) {
        return ingredient.is(ModItems.RAIDITE.value());
    }
}
