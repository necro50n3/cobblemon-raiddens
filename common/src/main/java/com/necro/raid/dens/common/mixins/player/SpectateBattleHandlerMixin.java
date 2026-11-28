package com.necro.raid.dens.common.mixins.player;

import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.net.serverhandling.battle.SpectateBattleHandler;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SpectateBattleHandler.class)
public class SpectateBattleHandlerMixin {
    // isInBattle is forced true for raid participants to lock the PC, so check for a real battle before refusing to spectate.
    @WrapOperation(
        method = "spectateBattle",
        at = @At(
            value = "INVOKE",
            target = "Lcom/cobblemon/mod/common/util/PlayerExtensionsKt;isInBattle(Lnet/minecraft/server/level/ServerPlayer;)Z",
            ordinal = 1
        ),
        remap = false
    )
    private boolean isSpectatorInBattle(ServerPlayer player, Operation<Boolean> original) {
        return BattleRegistry.getBattleByParticipatingPlayer(player) != null;
    }
}
