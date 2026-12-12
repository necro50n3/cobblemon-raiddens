package com.necro.raid.dens.common.items.item;

import com.cobblemon.mod.common.util.MiscUtilsKt;
import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.components.ModComponents;
import com.necro.raid.dens.common.items.ModItems;
import com.necro.raid.dens.common.util.SpiralUtils;
import kotlin.Pair;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public class RaidScannerItem extends Item {
    public RaidScannerItem() {
        super(new Properties().durability(64).stacksTo(1));
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack itemStack = player.getItemInHand(hand);

        if (!level.isClientSide()) {
            /*
             * TODO
             * - Scan chunks in radial pattern for raid count data attachment
             * - Implement direction indicator to chunk
             * - MAYBE: Iterate chunk for exact position of den
             * - Spread scan across multiple ticks
             */

            itemStack.remove(ModComponents.SCANNER_TARGET.value());

            int x = SectionPos.blockToSectionCoord(player.blockPosition().getX());
            int z = SectionPos.blockToSectionCoord(player.blockPosition().getZ());

            for (int i = 0; i < 500; i++) {
                if (itemStack.has(ModComponents.SCANNER_TARGET.value())) break;

                Pair<Integer, Integer> pair = SpiralUtils.spiral(i, x, z);
                ChunkPos chunkPos = new ChunkPos(pair.getFirst(), pair.getSecond());
                ((ServerLevel) level).getChunkSource().chunkMap.read(chunkPos).thenAccept(optional -> {
                    if (itemStack.has(ModComponents.SCANNER_TARGET.value()) || optional.isEmpty()) return;
                    CompoundTag tag = optional.get();
                    int count = 0;
                    if (tag.contains("fabric:attachments") && tag.getCompound("fabric:attachments").contains("cobblemonraiddens:raid_count")) {
                        count = tag.getCompound("fabric:attachments").getInt("cobblemonraiddens:raid_count");
                    }
                    if (count == 0) return;

                    ListTag blockEntities = tag.getList("block_entities", Tag.TAG_COMPOUND);
                    for (int j = 0; j < blockEntities.size(); j++) {
                        CompoundTag blockEntityTag = blockEntities.getCompound(j);
                        if (!blockEntityTag.getString("id").equals("cobblemonraiddens:raid_crystal_block_entity")) continue;
                        BlockPos blockPos = new BlockPos(blockEntityTag.getInt("x"), blockEntityTag.getInt("y"), blockEntityTag.getInt("z"));
                        itemStack.set(ModComponents.SCANNER_TARGET.value(), blockPos);
                        CobblemonRaidDens.LOGGER.info("Found Raid Den at {}", blockPos.toShortString());
                        return;
                    }
                });
            }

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
    public boolean isFoil(ItemStack itemStack) {
        return itemStack.has(ModComponents.SCANNER_TARGET.value());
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
