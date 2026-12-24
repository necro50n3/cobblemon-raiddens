package com.necro.raid.dens.common.items.item;

import com.cobblemon.mod.common.CobblemonEntities;
import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.battles.model.actor.AIBattleActor;
import com.cobblemon.mod.common.api.battles.model.actor.EntityBackedBattleActor;
import com.cobblemon.mod.common.api.scheduling.ServerTaskTracker;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.battles.BattleSide;
import com.cobblemon.mod.common.battles.BattleType;
import com.cobblemon.mod.common.battles.actor.PokemonBattleActor;
import com.necro.asymmetric.battles.common.api.AsymmetricAPI;
import com.necro.asymmetric.battles.common.api.AsymmetricBattleBuilder;
import com.necro.asymmetric.battles.common.api.BattleParticipant;
import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.components.ModComponents;
import com.necro.raid.dens.common.data.raid.RaidBattleFormat;
import com.necro.raid.dens.common.data.support.RaidAssister;
import com.necro.raid.dens.common.events.RaidEvents;
import com.necro.raid.dens.common.events.UseRaidFlareEvent;
import com.necro.raid.dens.common.raids.RaidInstance;
import com.necro.raid.dens.common.raids.RaidSession;
import com.necro.raid.dens.common.registry.CustomRaidRegistries;
import com.necro.raid.dens.common.util.ComponentUtils;
import com.necro.raid.dens.common.util.DataAttacher;
import com.necro.raid.dens.common.util.IRaidBattle;
import kotlin.Pair;
import kotlin.Unit;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class RaidFlareItem extends Item {
    public RaidFlareItem() {
        super(new Properties());
    }

    @Override
    public @NotNull InteractionResult useOn(@NotNull UseOnContext context) {
        if (context.getPlayer() == null) return InteractionResult.FAIL;
        else if (!CobblemonRaidDens.CONFIG.enable_raid_flare) {
            context.getPlayer().displayClientMessage(ComponentUtils.getErrorMessage(Component.translatable("message.cobblemonraiddens.raid_flare.not_enabled", this.getDefaultInstance().getDisplayName())), true);
            return InteractionResult.FAIL;
        }
        else if (!SpawnPlacements.isSpawnPositionOk(CobblemonEntities.NPC, context.getLevel(), context.getClickedPos())) {
            context.getPlayer().displayClientMessage(ComponentUtils.getErrorMessage("message.cobblemonraiddens.raid_flare.no_space"), true);
            return InteractionResult.FAIL;
        }

        ItemStack itemStack = context.getItemInHand();
        Vec3 clickedPos = context.getClickedPos().getBottomCenter().add(0, 1, 0);

        if (!context.getLevel().isClientSide()) {
            ServerPlayer player = (ServerPlayer) context.getPlayer();
            PokemonBattle battle = BattleRegistry.getBattleByParticipatingPlayer(player);
            if (battle == null || !((IRaidBattle) battle).crd_isRaid()) {
                context.getPlayer().displayClientMessage(ComponentUtils.getErrorMessage(Component.translatable("message.cobblemonraiddens.raid_flare.cannot", itemStack.getDisplayName())), true);
                return InteractionResult.FAIL;
            }
            RaidSession raid = ((IRaidBattle) battle).crd_getRaidSession();
            if (raid.isFull()) {
                context.getPlayer().displayClientMessage(ComponentUtils.getErrorMessage("message.cobblemonraiddens.raid_flare.max_players"), true);
                return InteractionResult.FAIL;
            }
            RaidInstance active = raid.getActive();
            if (active == null) {
                context.getPlayer().displayClientMessage(ComponentUtils.getErrorMessage(Component.translatable("message.cobblemonraiddens.raid_flare.cannot", itemStack.getDisplayName())), true);
                return InteractionResult.FAIL;
            }

            RaidAssister assister = null;
            if (itemStack.has(ModComponents.FLARE_SUPPORT.value())) assister = CustomRaidRegistries.RAID_ASSISTER_REGISTRY.get(itemStack.get(ModComponents.FLARE_SUPPORT.value()));
            if (assister == null) assister = CustomRaidRegistries.RAID_ASSISTER_REGISTRY.getRandom(raid.boss().getTier(), DataAttacher.PLAYER.get(player), player.getRandom());
            if (assister == null) {
                context.getPlayer().displayClientMessage(ComponentUtils.getErrorMessage(Component.translatable("message.cobblemonraiddens.raid_flare.cannot", itemStack.getDisplayName())), true);
                return InteractionResult.FAIL;
            }

            UseRaidFlareEvent event = new UseRaidFlareEvent(player, itemStack, assister);
            if (!RaidEvents.USE_RAID_FLARE.postWithResult(event)) {
                context.getPlayer().displayClientMessage(ComponentUtils.getErrorMessage(Component.translatable("message.cobblemonraiddens.raid_flare.cannot", itemStack.getDisplayName())), true);
                return InteractionResult.FAIL;
            }

            Pair<? extends LivingEntity, ? extends AIBattleActor> pair = assister.initialize(context.getLevel(), clickedPos, active, player);
            if (pair == null) {
                context.getPlayer().displayClientMessage(ComponentUtils.getErrorMessage(Component.translatable("message.cobblemonraiddens.raid_flare.cannot", itemStack.getDisplayName())), true);
                return InteractionResult.FAIL;
            }

            LivingEntity entity = pair.getFirst();
            AIBattleActor actor = pair.getSecond();
            raid.addNPC(entity);

            context.getLevel().playSound(null, context.getClickedPos().above(), SoundEvents.TNT_PRIMED, SoundSource.PLAYERS, 0.8F, 0.8F);
            ServerTaskTracker.INSTANCE.lerp(2F, progress -> {
                ((ServerLevel) context.getLevel()).sendParticles(ParticleTypes.LARGE_SMOKE, clickedPos.x, clickedPos.y + 0.1, clickedPos.z, 3, 0.1, 0.1, 0.1, 0.04);

                if (progress == 1F) {
                    context.getLevel().addFreshEntity(entity);

                    entity.lookAt(EntityAnchorArgument.Anchor.EYES, active.getBossEntity().getEyePosition());
                    ((ServerLevel) context.getLevel()).sendParticles(ParticleTypes.GUST_EMITTER_SMALL, clickedPos.x, clickedPos.y + 0.5, clickedPos.z, 1, 1.0, 0.0, 0.0, 0.0);
                    entity.playSound(SoundEvents.WIND_CHARGE_BURST.value());

                    if (raid.boss().getBattleFormat() != RaidBattleFormat.RAID) {
                        npcBattle(actor, BattleParticipant.wild(active.getBossEntity()).toActor(), raid);
                    }
                    else {
                        AsymmetricAPI.setRaidBattleActor(actor, battle);
                        raid.addNPCBattle(entity, battle);
                    }
                }
                return Unit.INSTANCE;
            });

            itemStack.consume(1, player);
            player.awardStat(Stats.ITEM_USED.get(this));
            CriteriaTriggers.CONSUME_ITEM.trigger(player, itemStack);
        }

        return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
    }

    public static void npcBattle(AIBattleActor actor, PokemonBattleActor pokemon, RaidSession raid) {
        BattleType type = raid.boss().getBattleFormat().format().getBattleType();
        BattleSide side1 = AsymmetricBattleBuilder.createSide(type.getActorsPerSide(), actor);
        BattleSide side2 = AsymmetricBattleBuilder.createSide(type.getActorsPerSide(), pokemon);
        EntityBackedBattleActor<? extends LivingEntity> entityBackedBattleActor = (EntityBackedBattleActor<? extends LivingEntity>) actor;

        BattleRegistry.startBattle(raid.boss().getBattleFormat().format(), side1, side2, true)
            .ifSuccessful(battle -> {
                if (entityBackedBattleActor.getEntity() == null) return Unit.INSTANCE;
                raid.addNPCBattle(entityBackedBattleActor.getEntity(), battle);
                actor.setMustChoose(true);
                pokemon.setMustChoose(true);
                return Unit.INSTANCE;
            })
            .ifErrored(error -> {
                if (entityBackedBattleActor.getEntity() == null) return Unit.INSTANCE;
                raid.removeNPC(entityBackedBattleActor.getEntity());
                return Unit.INSTANCE;
            });
    }

    public boolean isFoil(ItemStack itemStack) {
        return itemStack.has(ModComponents.FLARE_SUPPORT.value());
    }

    @Override
    public void appendHoverText(@NotNull ItemStack itemStack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        ResourceLocation npc = itemStack.get(ModComponents.FLARE_SUPPORT.value());
        if (npc == null) return;
        tooltip.add(Component.translatable(String.format("npc.%s.%s", npc.getNamespace(), npc.getPath())).withStyle(ChatFormatting.GRAY));
    }
}
