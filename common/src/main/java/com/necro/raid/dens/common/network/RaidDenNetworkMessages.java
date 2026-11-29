package com.necro.raid.dens.common.network;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.necro.raid.dens.common.data.raid.RaidBoss;
import com.necro.raid.dens.common.network.packets.*;
import com.necro.raid.dens.common.registry.CustomRaidRegistries;
import com.necro.raid.dens.common.showdown.bagitems.CheerBagItem;
import com.necro.raid.dens.common.util.QuadConsumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.apache.logging.log4j.util.TriConsumer;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public class RaidDenNetworkMessages {
    public static Consumer<CustomPacketPayload> SEND_TO_SERVER;
    public static BiConsumer<MinecraftServer, CustomPacketPayload> SEND_TO_ALL;
    public static BiConsumer<ServerPlayer, CustomPacketPayload> SEND_TO_PLAYER;

    public static final Set<PacketRegistration<? extends ClientPacket>> S2C_PACKETS = Set.of(
        new PacketRegistration<>(RaidBossSyncSinglePacket.PACKET_TYPE, RaidBossSyncSinglePacket.CODEC),
        new PacketRegistration<>(RaidBossSyncRemovePacket.PACKET_TYPE, RaidBossSyncRemovePacket.CODEC),
        new PacketRegistration<>(RaidBossSyncPacket.PACKET_TYPE, RaidBossSyncPacket.CODEC),
        new PacketRegistration<>(ConfigSyncPacket.PACKET_TYPE, ConfigSyncPacket.CODEC),
        new PacketRegistration<>(JoinRaidPacket.PACKET_TYPE, JoinRaidPacket.CODEC),
        new PacketRegistration<>(RequestPacket.PACKET_TYPE, RequestPacket.CODEC),
        new PacketRegistration<>(RewardPacket.PACKET_TYPE, RewardPacket.CODEC),
        new PacketRegistration<>(RaidAspectPacket.PACKET_TYPE, RaidAspectPacket.CODEC),
        new PacketRegistration<>(RaidLogPacket.PACKET_TYPE, RaidLogPacket.CODEC),
        new PacketRegistration<>(RaidHealthBarPacket.PACKET_TYPE, RaidHealthBarPacket.CODEC),
        new PacketRegistration<>(RaidHealthUpdatePacket.PACKET_TYPE, RaidHealthUpdatePacket.CODEC),
        new PacketRegistration<>(ChooseRaidBossPacket.PACKET_TYPE, ChooseRaidBossPacket.CODEC),
        new PacketRegistration<>(RemoveBossSelectorPacket.PACKET_TYPE, RemoveBossSelectorPacket.CODEC)
    );
    public static final Set<PacketRegistration<? extends ServerPacket>> C2S_PACKETS = Set.of(
        new PacketRegistration<>(RaidChallengePacket.PACKET_TYPE, RaidChallengePacket.CODEC),
        new PacketRegistration<>(LeaveRaidPacket.PACKET_TYPE, LeaveRaidPacket.CODEC),
        new PacketRegistration<>(RequestResponsePacket.PACKET_TYPE, RequestResponsePacket.CODEC),
        new PacketRegistration<>(RewardResponsePacket.PACKET_TYPE, RewardResponsePacket.CODEC),
        new PacketRegistration<>(UseCheerPacket.PACKET_TYPE, UseCheerPacket.CODEC),
        new PacketRegistration<>(ChooseRaidBossResponsePacket.PACKET_TYPE, ChooseRaidBossResponsePacket.CODEC)
    );

    // S2C Packets
    public static final BiConsumer<MinecraftServer, RaidBoss> SYNC_BOSS = (server, boss) ->
        SEND_TO_ALL.accept(server, new RaidBossSyncSinglePacket(boss));
    public static final BiConsumer<MinecraftServer, ResourceLocation> REMOVE_SYNCED_BOSS = (server, boss) ->
        SEND_TO_ALL.accept(server, new RaidBossSyncRemovePacket(boss));
    public static final Consumer<ServerPlayer> SYNC_REGISTRY = (player) ->
        SEND_TO_PLAYER.accept(player, new RaidBossSyncPacket(CustomRaidRegistries.RAID_REGISTRY.getCache()));
    public static final Consumer<ServerPlayer> SYNC_CONFIG = (player) ->
        SEND_TO_PLAYER.accept(player, new ConfigSyncPacket());
    public static final BiConsumer<ServerPlayer, Boolean> JOIN_RAID = (player, isJoining) ->
        SEND_TO_PLAYER.accept(player, new JoinRaidPacket(isJoining));
    public static final BiConsumer<ServerPlayer, String> REQUEST_PACKET = (player, name) ->
        SEND_TO_PLAYER.accept(player, new RequestPacket(name));
    public static final TriConsumer<ServerPlayer, Float, String> REWARD_PACKET = (player, catchRate, pokemon) ->
        SEND_TO_PLAYER.accept(player, new RewardPacket(catchRate, pokemon));
    public static final BiConsumer<ServerPlayer, Entity> RAID_ASPECT = (player, entity) ->
        SEND_TO_PLAYER.accept(player, new RaidAspectPacket(entity.getId()));
    public static final TriConsumer<ServerPlayer, String, String> RAID_LOG = (player, pokemon, move) ->
        SEND_TO_PLAYER.accept(player, new RaidLogPacket(pokemon, move));
    public static final TriConsumer<ServerPlayer, List<Integer>, Boolean> RAID_HEALTH_BAR = (player, entityIds, shouldRender) ->
        SEND_TO_PLAYER.accept(player, new RaidHealthBarPacket(entityIds, shouldRender));
    public static final TriConsumer<ServerPlayer, List<Integer>, List<Float>> RAID_HEALTH_UPDATE = (player, entityIds, health) ->
        SEND_TO_PLAYER.accept(player, new RaidHealthUpdatePacket(entityIds, health));
    public static final QuadConsumer<ServerPlayer, UUID, ResourceLocation, ResourceLocation> CHOOSE_RAID_BOSS = (player, raidId, option1, option2) ->
        SEND_TO_PLAYER.accept(player, new ChooseRaidBossPacket(raidId, option1, option2));
    public static final BiConsumer<ServerPlayer, UUID> REMOVE_BOSS_SELECTOR = (player, raidId) ->
        SEND_TO_PLAYER.accept(player, new RemoveBossSelectorPacket(raidId));

    // C2S Packets
    public static final BiConsumer<PokemonEntity, Pokemon> RAID_CHALLENGE = (pokemonEntity, pokemon) -> SEND_TO_SERVER.accept(new RaidChallengePacket(pokemonEntity.getId(), pokemon.getUuid()));
    public static final Runnable LEAVE_RAID = () -> SEND_TO_SERVER.accept(new LeaveRaidPacket());
    public static final BiConsumer<Boolean, String> REQUEST_RESPONSE = (accept, player) -> SEND_TO_SERVER.accept(new RequestResponsePacket(accept, player));
    public static final Consumer<Boolean> REWARD_RESPONSE = (catchPokemon) -> SEND_TO_SERVER.accept(new RewardResponsePacket(catchPokemon));
    public static final Consumer<CheerBagItem.CheerType> USE_CHEER = (cheerType) -> SEND_TO_SERVER.accept(new UseCheerPacket(cheerType));
    public static final BiConsumer<UUID, ResourceLocation> CHOOSE_RAID_BOSS_RESPONSE = (raidId, selectedBoss) -> SEND_TO_SERVER.accept(new ChooseRaidBossResponsePacket(raidId, selectedBoss));

    public record PacketRegistration<T extends CustomPacketPayload>(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {}
}
