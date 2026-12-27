package com.necro.raid.dens.common.network.packets;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.network.ServerPacket;
import com.necro.raid.dens.common.raids.RaidInstance;
import com.necro.raid.dens.common.raids.RaidSession;
import com.necro.raid.dens.common.raids.helpers.RaidHelper;
import com.necro.raid.dens.common.raids.helpers.RaidJoinHelper;
import com.necro.raid.dens.common.util.IRaidTeleporter;
import com.necro.raid.dens.common.util.RaidUtils;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public record LeaveRaidPacket() implements ServerPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "leave_raid");
    public static final Type<LeaveRaidPacket> PACKET_TYPE = new Type<>(ID);
    public static final StreamCodec<FriendlyByteBuf, LeaveRaidPacket> CODEC = StreamCodec.ofMember(LeaveRaidPacket::write, LeaveRaidPacket::read);

    public void write(FriendlyByteBuf buf) {}

    public static LeaveRaidPacket read(FriendlyByteBuf buf) {
        return new LeaveRaidPacket();
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return PACKET_TYPE;
    }

    @Override
    public void handle(ServerPlayer player) {
        UUID uuid = RaidJoinHelper.isParticipating(player, false) ? RaidJoinHelper.getParticipant(player).raid() : null;
        RaidSession raid = uuid != null ? RaidHelper.ACTIVE_RAIDS.get(uuid) : null;
        RaidInstance instance = raid != null ? raid.getActive() : null;
        if (instance != null && raid.isLastNode() && instance.getBossEntity().isDeadOrDying() && !instance.getBossEntity().isRemoved()) return;

        ServerLevel level = player.serverLevel();
        if (RaidUtils.isRaidDimension(level)) ((IRaidTeleporter) player).crd_returnHome();
    }
}
