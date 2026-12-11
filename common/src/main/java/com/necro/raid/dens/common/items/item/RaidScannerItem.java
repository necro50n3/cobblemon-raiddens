package com.necro.raid.dens.common.items.item;

import com.cobblemon.mod.common.util.MiscUtilsKt;
import com.necro.raid.dens.common.items.ModItems;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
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
    public RaidScannerItem() {
        super(new Properties().durability(64).stacksTo(1));
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack itemStack = player.getItemInHand(hand);

        if (level.isClientSide()) {
            /*
             * TODO
             * - Scan chunks in radial pattern for raid count data attachment
             * - Implement direction indicator to chunk
             * - MAYBE: Iterate chunk for exact position of den
             * - Spread scan across multiple ticks
             * - Implement cancellable event
             */
        }
        else {
            itemStack.hurtAndBreak(1, player, MiscUtilsKt.toEquipmentSlot(hand));
            player.awardStat(Stats.ITEM_USED.get(this));
            CriteriaTriggers.CONSUME_ITEM.trigger((ServerPlayer) player, itemStack);
            player.getCooldowns().addCooldown(this, 200);

            ((ServerPlayer) player).connection.send(new ClientboundSoundPacket(
                BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.TNT_PRIMED),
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
