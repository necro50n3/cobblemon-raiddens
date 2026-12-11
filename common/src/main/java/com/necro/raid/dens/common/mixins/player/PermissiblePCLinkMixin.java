package com.necro.raid.dens.common.mixins.player;

import com.cobblemon.mod.common.api.storage.pc.link.PCLinkManager;
import com.cobblemon.mod.common.api.storage.pc.link.PermissiblePcLink;
import com.necro.raid.dens.common.raids.RaidSession;
import com.necro.raid.dens.common.raids.helpers.RaidHelper;
import com.necro.raid.dens.common.raids.helpers.RaidJoinHelper;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PermissiblePcLink.class)
public class PermissiblePCLinkMixin {
    @Inject(method = "isPermitted", at = @At("HEAD"), remap = false, cancellable = true)
    private void blockDuringRaid(ServerPlayer player, CallbackInfoReturnable<Boolean> cir) {
        RaidJoinHelper.Participant participant = RaidJoinHelper.getParticipant(player);
        if (participant == null) return;
        RaidSession session = RaidHelper.ACTIVE_RAIDS.get(participant.raid());
        if (session != null && !session.canUsePC(player)) {
            PCLinkManager.INSTANCE.removeLink(player.getUUID());
            cir.setReturnValue(false);
        }
    }
}
