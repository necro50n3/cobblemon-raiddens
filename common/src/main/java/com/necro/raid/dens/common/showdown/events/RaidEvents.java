package com.necro.raid.dens.common.showdown.events;

import com.cobblemon.mod.common.CobblemonEntities;
import com.cobblemon.mod.common.CobblemonNetwork;
import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.npc.NPCClass;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.entity.npc.NPCBattleActor;
import com.cobblemon.mod.common.entity.npc.NPCEntity;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.net.messages.client.battle.BattleMusicPacket;
import com.necro.asymmetric.battles.common.api.AsymmetricAPI;
import com.necro.asymmetric.battles.common.api.BattleParticipant;
import com.necro.raid.dens.common.data.raid.RaidBattleFormat;
import com.necro.raid.dens.common.data.support.RaidNPC;
import com.necro.raid.dens.common.items.item.RaidFlareItem;
import com.necro.raid.dens.common.raids.RaidInstance;
import com.necro.raid.dens.common.raids.scripts.triggers.RaidTrigger;
import com.necro.raid.dens.common.raids.scripts.triggers.TurnTrigger;
import com.necro.raid.dens.common.registry.CustomRaidRegistries;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class RaidEvents {
    public record AddScriptRaidEvent(RaidTrigger<?> trigger) implements RaidEvent {
        @Override
        public void run(RaidInstance raid, @Nullable ServerPlayer player) {
            if (player != null && trigger instanceof TurnTrigger turnTrigger) {
                PokemonBattle battle = BattleRegistry.getBattleByParticipatingPlayer(player);
                if (battle != null) turnTrigger.setOffset(battle.getTurn());
            }
            raid.addTrigger(this.trigger);
        }
    }

    public record HealRaidEvent(float ratio) implements RaidEvent {
        @Override
        public void run(RaidInstance raid, @Nullable ServerPlayer player) {
            raid.healBoss(this.ratio);
        }
    }

    public record ModifyCatchRateRaidEvent(float mod, String operation) implements RaidEvent {
        @Override
        public void run(RaidInstance raid, @Nullable ServerPlayer player) {
            if (player == null) return;
            if ("add".equals(this.operation)) raid.addCatchRate(player, this.mod);
            else if ("multiply".equals(this.operation)) raid.mulCatchRate(player, this.mod);
        }
    }

    public record ReduceTimerRaidEvent(float ratio) implements RaidEvent {
        @Override
        public void run(RaidInstance raid, @Nullable ServerPlayer player) {
            raid.reduceTimer(this.ratio);
        }
    }

    public record ScaleBossRaidEvent(float scale, float rate) implements RaidEvent {
        private static final List<ScaleData> SCALE_QUEUE = new ArrayList<>();
        @Override
        public void run(RaidInstance raid, @Nullable ServerPlayer player) {
            SCALE_QUEUE.add(new ScaleData(raid.getBossEntity(), this.scale, this.rate));
        }

        public static void tick() {
            SCALE_QUEUE.removeIf(ScaleData::scale);
        }

        private static class ScaleData {
            private final PokemonEntity pokemonEntity;
            private float scale;
            private final float targetScale;
            private final float rate;
            private final int direction;

            private ScaleData(PokemonEntity pokemonEntity, float scale, float rate) {
                this.pokemonEntity = pokemonEntity;
                this.scale = pokemonEntity.getPokemon().getScaleModifier();
                this.targetScale = scale * this.scale;
                this.rate = Math.min(rate, 1F) * (this.targetScale - this.scale);
                this.direction = this.targetScale < this.scale ? -1 : 1;
            }

            private boolean scale() {
                if (this.pokemonEntity == null) return true;
                this.scale += this.rate;
                this.pokemonEntity.getPokemon().setScaleModifier(this.scale);
                return this.isFinished();
            }

            private boolean isFinished() {
                return this.direction == -1 ? this.scale <= this.targetScale : this.scale >= this.targetScale;
            }
        }
    }

    public record TimerRaidEvent(int time) implements RaidEvent {
        @Override
        public void run(RaidInstance raid, @Nullable ServerPlayer player) {
            raid.initTimer(this.time);
        }
    }

    public record ModifyCatchRateAllRaidEvent(float mod, String operation) implements BroadcastingRaidEvent {
        @Override
        public void run(RaidInstance raid, @Nullable ServerPlayer player) {
            if (player == null) return;
            if ("add".equals(this.operation)) raid.addCatchRate(player, this.mod);
            else if ("multiply".equals(this.operation)) raid.mulCatchRate(player, this.mod);
        }
    }

    public record PlaySoundRaidEvent(ResourceLocation sound, boolean isMusic) implements BroadcastingRaidEvent {
        @Override
        public void broadcast(RaidInstance raid, Collection<ServerPlayer> players) {
            if (this.isMusic) CobblemonNetwork.sendPacketToPlayers(players, new BattleMusicPacket(this.sound, 1F, 1F, true));
            else raid.getBossEntity().level().playSound(null, raid.getBossEntity().blockPosition(), SoundEvent.createVariableRangeEvent(this.sound), SoundSource.NEUTRAL);
        }

        @Override
        public void run(RaidInstance raid, @Nullable ServerPlayer player) {}
    }

    public record RunCommandRaidEvent(String target, String command) implements BroadcastingRaidEvent {
        @Override
        public void broadcast(RaidInstance raid, Collection<ServerPlayer> players) {
            if (players.isEmpty()) return;
            MinecraftServer server = ((ServerPlayer) players.toArray()[0]).getServer();
            if (server == null) return;
            if ("player".equalsIgnoreCase(this.target) || "players".equalsIgnoreCase(this.target)) {
                for (ServerPlayer player : players) {
                    this.runCommand(server, raid, this.command.replace("%PLAYER%", player.getName().getString()));
                }
            }
            else this.runCommand(server, raid, this.command);
        }

        @Override
        public void run(RaidInstance raid, @Nullable ServerPlayer player) {}

        private void runCommand(MinecraftServer server, RaidInstance raid, String command) {
            command = command.startsWith("/") ? command.substring(1) : command;
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command
                .replace("%POS%", this.getPos(raid.getBossEntity().blockPosition()))
                .replace("%BOSS%", raid.getBossEntity().getStringUUID())
            );
        }

        private String getPos(BlockPos blockPos) {
            return blockPos.getX() + " " + blockPos.getY() + " " + blockPos.getZ();
        }
    }

    public record SpawnNPCEvent(@Nullable ResourceLocation npc) implements BroadcastingRaidEvent {
        @Override
        public void execute(RaidContext context) {
            if (context.raid().session().boss().getMaxPlayers() > -1 && context.raid().session().getPlayerCount() >= context.raid().session().boss().getMaxPlayers()) return;
            ServerPlayer host = context.player();
            if (host == null) return;
            RaidNPC raidNPC = null;
            if (this.npc != null) raidNPC = CustomRaidRegistries.RAID_NPC_REGISTRY.get(this.npc);
            if (raidNPC == null) raidNPC = CustomRaidRegistries.RAID_NPC_REGISTRY.getRandom(context.raid().session().boss().getTier(), null, host.getRandom());
            if (raidNPC == null) return;
            NPCClass npc = raidNPC.npc();
            if (npc.getParty() == null) return;

            UUID hostUuid = context.raid().session().getHost();
            if (host.getServer() == null || hostUuid == null) return;
            if (host.getUUID() != context.raid().session().getHost()) host = host.getServer().getPlayerList().getPlayer(hostUuid);
            if (host == null) return;

            Vec3 spawn = findSpawnPos(host.serverLevel(), context.raid().getBossEntity().blockPosition().south(8), 4);
            if (spawn == null) return;

            NPCEntity npcEntity = new NPCEntity(host.level());
            npcEntity.setNpc(npc);
            npcEntity.moveTo(spawn);
            npcEntity.setNoAi(true);
            context.raid().session().addNPC(npcEntity);

            host.level().addFreshEntity(npcEntity);
            npcEntity.lookAt(EntityAnchorArgument.Anchor.EYES, context.raid().getBossEntity().getEyePosition());
            ((ServerLevel) host.level()).sendParticles(ParticleTypes.GUST_EMITTER_SMALL, spawn.x, spawn.y + 0.5, spawn.z, 1, 1.0, 0.0, 0.0, 0.0);
            npcEntity.playSound(SoundEvents.WIND_CHARGE_BURST.value());

            NPCBattleActor actor = BattleParticipant.npc(npcEntity, host).toActor();

            if (context.raid().boss().getBattleFormat() != RaidBattleFormat.RAID) {
                RaidFlareItem.npcBattle(actor, BattleParticipant.wild(context.raid().getBossEntity()).toActor(), context.raid().session());
            }
            else {
                PokemonBattle battle = BattleRegistry.getBattleByParticipatingPlayer(host);
                if (battle == null) return;
                AsymmetricAPI.setRaidBattleActor(actor, battle);
                context.raid().session().addNPCBattle(npcEntity, battle);
            }
        }

        public static Vec3 findSpawnPos(ServerLevel level, BlockPos origin, int radius) {
            RandomSource random = level.getRandom();
            int attempts = Math.min(100, (2 * radius + 1) * (2 * radius + 1) * (2 * radius + 1));
            EntityType<?> entityType = CobblemonEntities.NPC;

            for (int i = 0; i < attempts; i++) {
                BlockPos pos = origin.offset(random.nextInt(-radius, radius + 1), random.nextInt(-3, 3), random.nextInt(-radius / 2, radius / 2 + 1));
                BlockPos below = pos.below();
                if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) continue;
                else if (!SpawnPlacements.checkSpawnRules(entityType, level, MobSpawnType.EVENT, pos, random)) continue;
                Vec3 spawnPos = pos.getBottomCenter();
                AABB box = entityType.getDimensions().makeBoundingBox(spawnPos.x, spawnPos.y, spawnPos.z);
                if (!level.noCollision(null, box)) continue;
                return spawnPos;
            }

            return null;
        }

        @Override
        public void run(RaidInstance raid, @Nullable ServerPlayer player) {}
    }
}
