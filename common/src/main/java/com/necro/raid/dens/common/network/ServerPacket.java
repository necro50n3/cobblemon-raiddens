package com.necro.raid.dens.common.network;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public interface ServerPacket extends CustomPacketPayload {
    void handle(ServerPlayer player);
}
