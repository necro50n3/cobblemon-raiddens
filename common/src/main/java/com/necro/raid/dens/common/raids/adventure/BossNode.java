package com.necro.raid.dens.common.raids.adventure;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import com.necro.raid.dens.common.data.dimension.RaidRegion;
import com.necro.raid.dens.common.data.raid.RaidBoss;
import com.necro.raid.dens.common.dimensions.ModDimensions;
import com.necro.raid.dens.common.raids.RaidSession;
import com.necro.raid.dens.common.raids.RaidInstance;
import com.necro.raid.dens.common.raids.helpers.RaidRegionHelper;
import com.necro.raid.dens.common.registry.CustomRaidRegistries;
import com.necro.raid.dens.common.util.ComponentUtils;
import com.necro.raid.dens.common.util.IRaidAccessor;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Type;

public class BossNode implements AdventureNode {
    public static final String ID = "boss";

    private transient @Nullable RaidInstance activeRaid;

    @Override
    public BossNode copy() {
        return new BossNode();
    }

    @Override
    public int delay() {
        return 60;
    }

    @Override
    public boolean isCompleted() {
        return this.activeRaid != null && this.activeRaid.isFinished();
    }

    @Override
    public void run(RaidSession session, MinecraftServer server) {
        session.schedule(() -> this.startRaid(session, server), this.delay(), false);
    }

    private void startRaid(RaidSession session, MinecraftServer server) {
        RaidBoss boss = session.boss();
        Vec3 vec3;
        ServerLevel level;
        RaidRegion region = RaidRegionHelper.getRegion(session.getRaid());
        if (region != null) {
            vec3 = region.getBossPos();
            level = ModDimensions.getRaidDimension(server);
        }
        else {
            vec3 = session.startPos();
            level = session.startDimension();
        }

        PokemonEntity pokemonEntity = boss.getBossEntity(level, session.raidSync());
        double scaleMod = region != null ? CustomRaidRegistries.RAID_DEN_REGISTRY.getScaleModifier(region.structure()) : 1.0;
        pokemonEntity.getPokemon().setScaleModifier((float) (pokemonEntity.getPokemon().getScaleModifier() * scaleMod));
        if (boss.getNoAi() && session.noAI()) pokemonEntity.setNoAi(true);
        pokemonEntity.setInvulnerable(session.isInvulnerable());
        if (session.isPersistent()) pokemonEntity.setPersistenceRequired();
        ((IRaidAccessor) pokemonEntity).crd_setRaidId(session.getRaid());

        this.activeRaid = new RaidInstance(session, pokemonEntity, true, true);
        session.setActiveRaid(this.activeRaid);

        if (this.activeRaid.failedToStart()) {
            session.stopRaid(false);
            return;
        }

        if (region != null) pokemonEntity.moveTo(region.getBossPos(), 0F, 0F);
        else if (vec3 != null) pokemonEntity.moveTo(vec3, 0F, 0F);
        pokemonEntity.getEntityData().set(PokemonEntity.Companion.getSPAWN_DIRECTION(), 0F);
        level.addFreshEntity(pokemonEntity);

        for (ServerPlayer player : session.activePlayers()) {
            this.activeRaid.addPlayer(player);
            player.displayClientMessage(ComponentUtils.getSystemMessage(Component.translatable("message.cobblemonraiddens.raid.raid_start", pokemonEntity.getDisplayName())), true);
        }
    }

    @Override
    public JsonElement serialize(AdventureNode src, Type typeOfSrc, JsonSerializationContext context) {
        JsonObject object = new JsonObject();
        object.addProperty("type", ID);
        return object;
    }
}
