package com.necro.raid.dens.common.items.item;

import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.necro.raid.dens.common.util.IRaidBattle;
import net.minecraft.advancements.CriteriaTriggers;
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
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public class RaidFlareItem extends Item {
    public RaidFlareItem() {
        super(new Properties());
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack itemStack = player.getItemInHand(hand);

        if (!level.isClientSide()) {
            PokemonBattle battle = BattleRegistry.getBattleByParticipatingPlayer((ServerPlayer) player);
            if (battle == null || !((IRaidBattle) battle).crd_isRaid()) return InteractionResultHolder.fail(itemStack);

            /*
             * TODO
             * - Check raid for player slots. Increment slot
             * - Spawn NPC support and start raid battle
             * - Write data pack registry for NPC teams
             * - Implement cancellable event
             */

            itemStack.consume(1, player);
            player.awardStat(Stats.ITEM_USED.get(this));
            CriteriaTriggers.CONSUME_ITEM.trigger((ServerPlayer) player, itemStack);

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
}
