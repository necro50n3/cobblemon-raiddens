package com.necro.raid.dens.fabric.network;

import com.necro.raid.dens.common.network.ClientPacket;
import com.necro.raid.dens.common.network.RaidDenNetworkMessages;
import com.necro.raid.dens.common.network.ServerPacket;
import com.necro.raid.dens.common.network.packets.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public class NetworkMessages {
    public static void registerPayload() {
        RaidDenNetworkMessages.S2C_PACKETS.forEach(NetworkMessages::registerS2C);
        RaidDenNetworkMessages.C2S_PACKETS.forEach(NetworkMessages::registerC2S);

        init();
    }

    private static <T extends ClientPacket> void registerS2C(RaidDenNetworkMessages.PacketRegistration<T> packet) {
        PayloadTypeRegistry.playS2C().register(packet.type(), packet.codec());
    }

    private static <T extends ServerPacket> void registerC2S(RaidDenNetworkMessages.PacketRegistration<T> packet) {
        PayloadTypeRegistry.playC2S().register(packet.type(), packet.codec());
        ServerPlayNetworking.registerGlobalReceiver(packet.type(), NetworkMessages::handle);
    }

    public static void registerS2CPayload() {
        RaidDenNetworkMessages.S2C_PACKETS.forEach(NetworkMessages::registerClient);
    }

    private static <T extends ClientPacket> void registerClient(RaidDenNetworkMessages.PacketRegistration<T> packet) {
        ClientPlayNetworking.registerGlobalReceiver(packet.type(), NetworkMessages::handle);
    }

    private static void init() {
        RaidDenNetworkMessages.SEND_TO_SERVER = NetworkMessages::sendPacketToServer;
        RaidDenNetworkMessages.SEND_TO_ALL = NetworkMessages::sendPacketToAll;
        RaidDenNetworkMessages.SEND_TO_PLAYER = NetworkMessages::sendPacketToPlayer;
    }

    private static void sendPacketToServer(CustomPacketPayload packet) {
        ClientPlayNetworking.send(packet);
    }

    private static void sendPacketToAll(MinecraftServer server, CustomPacketPayload packet) {
        server.getPlayerList().getPlayers().forEach(player -> ServerPlayNetworking.send(player, packet));
    }

    private static void sendPacketToPlayer(ServerPlayer player, CustomPacketPayload packet) {
        ServerPlayNetworking.send(player, packet);
    }

    private static void handle(ClientPacket packet, ClientPlayNetworking.Context context) {
        packet.handle();
    }

    private static void handle(ServerPacket packet, ServerPlayNetworking.Context context) {
        context.server().execute(() -> packet.handle(context.player()));
    }
}
