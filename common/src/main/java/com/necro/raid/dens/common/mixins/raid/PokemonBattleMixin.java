package com.necro.raid.dens.common.mixins.raid;

import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.battles.model.actor.ActorType;
import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.battles.ActiveBattlePokemon;
import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.raids.RaidInstance;
import com.necro.raid.dens.common.raids.RaidSession;
import com.necro.raid.dens.common.raids.scripts.RaidTriggerType;
import com.necro.raid.dens.common.util.IRaidBattle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.stream.StreamSupport;

@Mixin(PokemonBattle.class)
public abstract class PokemonBattleMixin implements IRaidBattle {
    @Shadow(remap = false)
    public abstract int getTurn();

    @Shadow
    public abstract boolean getEnded();

    @Shadow
    public abstract void stop();

    @Shadow
    public abstract Iterable<BattleActor> getActors();

    @Shadow
    public abstract Iterable<ActiveBattlePokemon> getActivePokemon();

    @Shadow
    public abstract boolean getStarted();

    @Shadow
    private int ticks;

    @Unique
    private RaidSession crd_raidSession;

    @Override
    public boolean crd_isRaid() {
        return this.crd_raidSession != null;
    }

    @Override
    public RaidSession crd_getRaidSession() {
        return this.crd_raidSession;
    }

    @Override
    public void crd_setRaidSession(RaidSession raid) {
        this.crd_raidSession = raid;
    }

    @Inject(method = "turn", at = @At("RETURN"), remap = false)
    private void turnInject(int newTurnNumber, CallbackInfo ci) {
        if (!this.crd_isRaid()) return;
        else if (this.crd_raidSession.getActive() == null) return;
        this.crd_raidSession.getActive().runScripts(RaidTriggerType.TURN, (PokemonBattle) (Object) this, () -> newTurnNumber);
    }

    @Inject(method = "checkFlee", at = @At("HEAD"), remap = false, cancellable = true)
    private void checkFleeInject(CallbackInfo ci) {
        if (!this.crd_isRaid()) return;
        RaidSession session = this.crd_getRaidSession();
        RaidInstance raid = session.getActive();
        if (session.isFinished() || raid == null || raid.isFinished()) {
            if (!this.getEnded()) this.stop();
            ci.cancel();
        }
    }

    @Inject(method = "checkForInputDispatch", at = @At("HEAD"), remap = false, cancellable = true)
    private void crd_checkForInputDispatchInject(CallbackInfo ci) {
        if (!CobblemonRaidDens.CONFIG.enable_raid_flare) return;
        if (this.crd_isRaid() && StreamSupport.stream(this.getActivePokemon().spliterator(), false).noneMatch(pokemon -> pokemon.isAlive() && pokemon.getActor().getType() == ActorType.PLAYER)) {
            ci.cancel();
        }
    }

    @Inject(method = "tick", at = @At("RETURN"), remap = false)
    private void tickInject(CallbackInfo ci) {
        if (!CobblemonRaidDens.CONFIG.enable_raid_flare) return;
        if (!this.getStarted() || !this.crd_isRaid() || StreamSupport.stream(this.getActivePokemon().spliterator(), false).anyMatch(pokemon -> pokemon.isAlive() && pokemon.getActor().getType() == ActorType.PLAYER)) return;
        if (this.ticks % 200 == 0) {
            this.getActors().forEach(actor -> {
                if (!actor.getResponses().isEmpty()) actor.writeShowdownResponse();
                actor.getResponses().clear();
                actor.setRequest(null);
            });
        }
    }
}
