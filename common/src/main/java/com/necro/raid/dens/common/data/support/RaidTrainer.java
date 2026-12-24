package com.necro.raid.dens.common.data.support;

import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobblemon.mod.common.pokemon.properties.BattleCloneProperty;
import com.cobblemon.mod.common.pokemon.properties.UncatchableProperty;
import com.cobblemon.mod.common.util.PlayerExtensionsKt;
import com.gitlab.srcmc.rctapi.api.RCTApi;
import com.gitlab.srcmc.rctapi.api.battle.BattleManager;
import com.gitlab.srcmc.rctapi.api.trainer.TrainerNPC;
import com.gitlab.srcmc.rctmod.world.entities.TrainerMob;
import com.necro.asymmetric.battles.common.compat.rctapi.RCTBattleParticipant;
import com.necro.raid.dens.common.raids.RaidInstance;
import kotlin.Pair;
import kotlin.Unit;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class RaidTrainer extends RaidAssister {
    private final String trainer;

    private RaidTrainer() {
        this.trainer = "dummy";
    }

    @Override
    public @Nullable Pair<TrainerMob, BattleManager.TrainerEntityBattleActor> initialize(Level level, Vec3 spawn, RaidInstance raid, ServerPlayer player) {
        TrainerMob mob = TrainerMob.getEntityType().create(level);
        if (mob == null) return null;
        mob.setTrainerId(this.trainer);
        mob.moveTo(spawn);
        mob.setNoAi(true);
        mob.setOriginPlayer(player.getUUID());

        TrainerNPC trainer = (TrainerNPC) RCTApi.getInstance("rctmod").getTrainerRegistry().getById(mob.getTrainerId());
        if (trainer == null) return null;

        List<BattlePokemon> party = new ArrayList<>();
        for (Pokemon p : trainer.getTeam()) {
            if (p.isFainted()) continue;
            Pokemon pokemon = p.clone(true, null);
            BattleCloneProperty.INSTANCE.isBattleClone().apply(pokemon);
            UncatchableProperty.INSTANCE.uncatchable().apply(pokemon);
            pokemon.setLevel(RaidPartyProvider.Companion.calculateLevel(PlayerExtensionsKt.party(player), raid.getBossEntity().getPokemon().getLevel()));
            party.add(new BattlePokemon(p, pokemon, entity -> {
                entity.recallWithAnimation();
                return Unit.INSTANCE;
            }));
        }
        Collections.shuffle(party);
        int size = Math.min(trainer.getTeam().length, raid.session().boss().getRaidPartySize());
        party = party.subList(0, size);
        BattleManager.TrainerEntityBattleActor actor = RCTBattleParticipant.trainer(trainer.getName(), trainer.getEntity(), trainer.getEntity().getUUID(), party, trainer.getBag().clone(), trainer.getBattleAI()).toActor();

        return new Pair<>(mob, actor);
    }

    @Override
    public Type type() {
        return Type.TRAINER;
    }
}
