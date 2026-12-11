package com.necro.raid.dens.common.items.item;

import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.npc.NPCClasses;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.battles.BattleSide;
import com.cobblemon.mod.common.battles.BattleType;
import com.cobblemon.mod.common.battles.actor.PokemonBattleActor;
import com.cobblemon.mod.common.entity.npc.NPCBattleActor;
import com.cobblemon.mod.common.entity.npc.NPCEntity;
import com.necro.asymmetric.battles.common.api.AsymmetricAPI;
import com.necro.asymmetric.battles.common.api.AsymmetricBattleFormats;
import com.necro.asymmetric.battles.common.api.BattleParticipant;
import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.data.raid.RaidBattleFormat;
import com.necro.raid.dens.common.raids.RaidInstance;
import com.necro.raid.dens.common.raids.RaidSession;
import com.necro.raid.dens.common.util.ComponentUtils;
import com.necro.raid.dens.common.util.IRaidBattle;
import kotlin.Unit;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class RaidFlareItem extends Item {
    public RaidFlareItem() {
        super(new Properties());
    }

    // TODO: Add translatable messages
    @Override
    public @NotNull InteractionResult useOn(@NotNull UseOnContext context) {
        if (context.getPlayer() == null) return InteractionResult.FAIL;
        else if (!CobblemonRaidDens.CONFIG.enable_raid_flare) {
            context.getPlayer().displayClientMessage(ComponentUtils.getErrorMessage(Component.translatable("message.cobblemonraiddens.raid_flare.not_enabled", this.getDefaultInstance().getDisplayName())), true);
            return InteractionResult.FAIL;
        }
        else if (!context.getLevel().getBlockState(context.getClickedPos().above()).is(Blocks.AIR) || !context.getLevel().getBlockState(context.getClickedPos().above(2)).is(Blocks.AIR)) {
            context.getPlayer().displayClientMessage(ComponentUtils.getErrorMessage("message.cobblemonraiddens.raid_flare.no_space"), true);
            return InteractionResult.FAIL;
        }

        ItemStack itemStack = context.getItemInHand();

        if (!context.getLevel().isClientSide()) {
            PokemonBattle battle = BattleRegistry.getBattleByParticipatingPlayer((ServerPlayer) context.getPlayer());
            if (battle == null || !((IRaidBattle) battle).crd_isRaid()) {
                context.getPlayer().displayClientMessage(ComponentUtils.getErrorMessage(Component.translatable("message.cobblemonraiddens.raid_flare.cannot", itemStack.getDisplayName())), true);
                return InteractionResult.FAIL;
            }
            RaidSession raid = ((IRaidBattle) battle).crd_getRaidSession();
            if (raid.getPlayerCount() >= raid.boss().getMaxPlayers()) {
                context.getPlayer().displayClientMessage(ComponentUtils.getErrorMessage("message.cobblemonraiddens.raid_flare.max_players"), true);
                return InteractionResult.FAIL;
            }
            RaidInstance active = raid.getActive();
            if (active == null) {
                context.getPlayer().displayClientMessage(ComponentUtils.getErrorMessage(Component.translatable("message.cobblemonraiddens.raid_flare.cannot", itemStack.getDisplayName())), true);
                return InteractionResult.FAIL;
            }

            /*
             * TODO
             * - Write data pack registry for NPC teams
             * - Implement cancellable event
             */



            NPCEntity npcEntity = new NPCEntity(context.getLevel());
            npcEntity.setNpc(NPCClasses.random());
            npcEntity.moveTo(context.getClickLocation());
            npcEntity.setNoAi(true);
            context.getLevel().addFreshEntity(npcEntity);
            ServerPlayer player = (ServerPlayer) context.getPlayer();
            BattleParticipant<NPCBattleActor> actor = BattleParticipant.npc(npcEntity, List.of(player));

            if (raid.boss().getBattleFormat() != RaidBattleFormat.RAID) {
                npcBattle(actor.toActor(), BattleParticipant.wild(active.getBossEntity()).toActor(), raid);
            }
            else {
                AsymmetricAPI.setRaidBattleActor(actor.toActor(), battle);
                raid.addNPC(npcEntity, battle);
            }

            itemStack.consume(1, context.getPlayer());
            context.getPlayer().awardStat(Stats.ITEM_USED.get(this));
            CriteriaTriggers.CONSUME_ITEM.trigger((ServerPlayer) context.getPlayer(), itemStack);
        }

        return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
    }

    private static void npcBattle(NPCBattleActor actor, PokemonBattleActor pokemon, RaidSession raid) {
        BattleType type = raid.boss().getBattleFormat().format().getBattleType();
        BattleSide side1 = type == AsymmetricBattleFormats.RAID
            ? new BattleSide(actor, BattleParticipant.dummy().toActor(), BattleParticipant.dummy().toActor(), BattleParticipant.dummy().toActor())
            : new BattleSide(actor, BattleParticipant.dummy().toActor());
        BattleSide side2 = type == AsymmetricBattleFormats.RAID
            ? new BattleSide(pokemon, BattleParticipant.dummy().toActor(), BattleParticipant.dummy().toActor(), BattleParticipant.dummy().toActor())
            : new BattleSide(pokemon, BattleParticipant.dummy().toActor());
        BattleRegistry.startBattle(raid.boss().getBattleFormat().format(), side1, side2, true)
            .ifSuccessful(battle -> {
                raid.addNPC(actor.getNpc(), battle);
                actor.setMustChoose(true);
                pokemon.setMustChoose(true);
                return Unit.INSTANCE;
            });
    }
}
