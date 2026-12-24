package com.necro.raid.dens.common.data.support;

import com.cobblemon.mod.common.api.npc.NPCClass;
import com.cobblemon.mod.common.api.npc.NPCClasses;
import com.cobblemon.mod.common.entity.npc.NPCBattleActor;
import com.cobblemon.mod.common.entity.npc.NPCEntity;
import com.cobblemon.mod.common.util.PlayerExtensionsKt;
import com.necro.asymmetric.battles.common.api.BattleParticipant;
import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.raids.RaidInstance;
import kotlin.Pair;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class RaidNPC extends RaidAssister {
    private final ResourceLocation npc;

    private RaidNPC() {
        this.npc = ResourceLocation.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "dummy");
    }

    public @Nullable NPCClass npc() {
        return NPCClasses.getByIdentifier(this.npc);
    }

    @Override
    public @Nullable Pair<NPCEntity, NPCBattleActor> initialize(Level level, Vec3 spawn, RaidInstance raid, ServerPlayer player) {
        NPCClass npc = this.npc();
        if (npc == null || npc.getParty() == null) return null;

        NPCEntity npcEntity = new NPCEntity(level);
        npcEntity.setNpc(npc);
        npcEntity.moveTo(spawn);
        npcEntity.setNoAi(true);
        if (npc.getParty().isStatic()) npcEntity.setParty(npc.getParty().provide(npcEntity, RaidPartyProvider.Companion.calculateLevel(PlayerExtensionsKt.party(player), raid.getBossEntity().getPokemon().getLevel()), List.of(player)));
        NPCBattleActor actor = BattleParticipant.npc(npcEntity, player).toActor();

        return new Pair<>(npcEntity, actor);
    }

    @Override
    public Type type() {
        return Type.NPC;
    }
}
