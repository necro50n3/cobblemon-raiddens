package com.necro.raid.dens.neoforge.network;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.network.ClientPacket;
import com.necro.raid.dens.common.network.RaidDenNetworkMessages;
import com.necro.raid.dens.common.network.ServerPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = CobblemonRaidDens.MOD_ID)
public class NetworkMessages {
    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar payloadRegistrar = event.registrar(CobblemonRaidDens.MOD_ID).versioned("1.0.0").optional();
        RaidDenNetworkMessages.S2C_PACKETS.forEach(packet -> NetworkMessages.registerS2C(payloadRegistrar, packet));
        RaidDenNetworkMessages.C2S_PACKETS.forEach(packet -> NetworkMessages.registerC2S(payloadRegistrar, packet));

        init();
    }

    private static <T extends ClientPacket> void registerS2C(PayloadRegistrar payloadRegistrar, RaidDenNetworkMessages.PacketRegistration<T> packet) {
        payloadRegistrar.playToClient(packet.type(), packet.codec(), NetworkMessages::handle);
    }

    private static <T extends ServerPacket> void registerC2S(PayloadRegistrar payloadRegistrar, RaidDenNetworkMessages.PacketRegistration<T> packet) {
        payloadRegistrar.playToServer(packet.type(), packet.codec(), NetworkMessages::handle);
    }

    private static void init() {
        RaidDenNetworkMessages.SEND_TO_SERVER = NetworkMessages::sendPacketToServer;
        RaidDenNetworkMessages.SEND_TO_ALL = NetworkMessages::sendPacketToAll;
        RaidDenNetworkMessages.SEND_TO_PLAYER = NetworkMessages::sendPacketToPlayer;
    }

    private static void sendPacketToServer(CustomPacketPayload packet) {
        PacketDistributor.sendToServer(packet);
    }

    private static void sendPacketToAll(MinecraftServer server, CustomPacketPayload packet) {
        PacketDistributor.sendToAllPlayers(packet);
    }

    private static void sendPacketToPlayer(ServerPlayer player, CustomPacketPayload packet) {
        PacketDistributor.sendToPlayer(player, packet);
    }

    private static void handle(ClientPacket packet, IPayloadContext context) {
        context.enqueueWork(packet::handle);
    }

    private static void handle(ServerPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> packet.handle((ServerPlayer) context.player()));
    }
}
