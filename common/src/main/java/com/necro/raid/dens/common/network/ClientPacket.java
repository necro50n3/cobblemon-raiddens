package com.necro.raid.dens.common.network;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public interface ClientPacket extends CustomPacketPayload {
    void handle();
}
