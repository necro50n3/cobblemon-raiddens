package com.necro.raid.dens.common.items.item;

import com.cobblemon.mod.common.CobblemonEntities;
import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.npc.NPCClass;
import com.cobblemon.mod.common.api.scheduling.ServerTaskTracker;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.battles.BattleSide;
import com.cobblemon.mod.common.battles.BattleType;
import com.cobblemon.mod.common.battles.actor.PokemonBattleActor;
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import com.cobblemon.mod.common.entity.npc.NPCBattleActor;
import com.cobblemon.mod.common.entity.npc.NPCEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobblemon.mod.common.util.PlayerExtensionsKt;
import com.necro.asymmetric.battles.common.api.AsymmetricAPI;
import com.necro.asymmetric.battles.common.api.AsymmetricBattleBuilder;
import com.necro.asymmetric.battles.common.api.BattleParticipant;
import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.components.ModComponents;
import com.necro.raid.dens.common.data.raid.RaidBattleFormat;
import com.necro.raid.dens.common.data.support.RaidNPC;
import com.necro.raid.dens.common.events.RaidEvents;
import com.necro.raid.dens.common.events.UseRaidFlareEvent;
import com.necro.raid.dens.common.raids.RaidInstance;
import com.necro.raid.dens.common.raids.RaidSession;
import com.necro.raid.dens.common.registry.CustomRaidRegistries;
import com.necro.raid.dens.common.util.ComponentUtils;
import com.necro.raid.dens.common.util.DataAttacher;
import com.necro.raid.dens.common.util.IRaidBattle;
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
            if (raid.getPlayerCount() >= raid.boss().getMaxPlayers()) {
                context.getPlayer().displayClientMessage(ComponentUtils.getErrorMessage("message.cobblemonraiddens.raid_flare.max_players"), true);
                return InteractionResult.FAIL;
            }
            RaidInstance active = raid.getActive();
            if (active == null) {
                context.getPlayer().displayClientMessage(ComponentUtils.getErrorMessage(Component.translatable("message.cobblemonraiddens.raid_flare.cannot", itemStack.getDisplayName())), true);
                return InteractionResult.FAIL;
            }
            int level = 0;
            for (Pokemon pokemon : PlayerExtensionsKt.party(player)) {
                if (pokemon.getLevel() > level) level = pokemon.getLevel();
            }
            if (level == 0) return InteractionResult.FAIL;
            level = (int) Math.min(level * 0.8, active.getBossEntity().getPokemon().getLevel());

            RaidNPC raidNPC = null;
            if (itemStack.has(ModComponents.FLARE_SUPPORT.value())) raidNPC = CustomRaidRegistries.RAID_NPC_REGISTRY.get(itemStack.get(ModComponents.FLARE_SUPPORT.value()));
            if (raidNPC == null) raidNPC = CustomRaidRegistries.RAID_NPC_REGISTRY.getRandom(raid.boss().getTier(), DataAttacher.PLAYER.get(player), player.getRandom());
            if (raidNPC == null || raidNPC.npc() == null) {
                context.getPlayer().displayClientMessage(ComponentUtils.getErrorMessage(Component.translatable("message.cobblemonraiddens.raid_flare.cannot", itemStack.getDisplayName())), true);
                return InteractionResult.FAIL;
            }
            NPCClass npc = raidNPC.npc();
            if (npc.getParty() == null) return InteractionResult.FAIL;

            UseRaidFlareEvent event = new UseRaidFlareEvent(player, itemStack, npc);
            if (!RaidEvents.USE_RAID_FLARE.postWithResult(event)) {
                context.getPlayer().displayClientMessage(ComponentUtils.getErrorMessage(Component.translatable("message.cobblemonraiddens.raid_flare.cannot", itemStack.getDisplayName())), true);
                return InteractionResult.FAIL;
            }

            NPCEntity npcEntity = new NPCEntity(context.getLevel());
            npcEntity.setNpc(npc);
            npcEntity.moveTo(clickedPos);
            npcEntity.setNoAi(true);
            raid.addNPC(npcEntity);

            NPCBattleActor actor = BattleParticipant.npc(npcEntity, player).toActor();
            for (BattlePokemon pokemon : actor.getPokemonList()) pokemon.getEffectedPokemon().setLevel(level);

            context.getLevel().playSound(null, context.getClickedPos().above(), SoundEvents.TNT_PRIMED, SoundSource.PLAYERS, 0.8F, 0.8F);
            ServerTaskTracker.INSTANCE.lerp(2F, progress -> {
                ((ServerLevel) context.getLevel()).sendParticles(ParticleTypes.LARGE_SMOKE, clickedPos.x, clickedPos.y + 0.1, clickedPos.z, 3, 0.1, 0.1, 0.1, 0.04);

                if (progress == 1F) {
                    context.getLevel().addFreshEntity(npcEntity);

                    npcEntity.lookAt(EntityAnchorArgument.Anchor.EYES, active.getBossEntity().getEyePosition());
                    ((ServerLevel) context.getLevel()).sendParticles(ParticleTypes.GUST_EMITTER_SMALL, clickedPos.x, clickedPos.y + 0.5, clickedPos.z, 1, 1.0, 0.0, 0.0, 0.0);
                    npcEntity.playSound(SoundEvents.WIND_CHARGE_BURST.value());

                    if (raid.boss().getBattleFormat() != RaidBattleFormat.RAID) {
                        npcBattle(actor, BattleParticipant.wild(active.getBossEntity()).toActor(), raid);
                    }
                    else {
                        AsymmetricAPI.setRaidBattleActor(actor, battle);
                        raid.addNPCBattle(npcEntity, battle);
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

    private static void npcBattle(NPCBattleActor actor, PokemonBattleActor pokemon, RaidSession raid) {
        BattleType type = raid.boss().getBattleFormat().format().getBattleType();
        BattleSide side1 = AsymmetricBattleBuilder.createSide(type.getActorsPerSide(), actor);
        BattleSide side2 = AsymmetricBattleBuilder.createSide(type.getActorsPerSide(), pokemon);
        BattleRegistry.startBattle(raid.boss().getBattleFormat().format(), side1, side2, true)
            .ifSuccessful(battle -> {
                raid.addNPCBattle(actor.getNpc(), battle);
                actor.setMustChoose(true);
                pokemon.setMustChoose(true);
                return Unit.INSTANCE;
            })
            .ifErrored(error -> {
                raid.removeNPC(actor.getNpc());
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
