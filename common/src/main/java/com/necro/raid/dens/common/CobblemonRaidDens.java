package com.necro.raid.dens.common;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.battles.model.actor.AIBattleActor;
import com.cobblemon.mod.common.api.battles.model.actor.ActorType;
import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.drops.LootDroppedEvent;
import com.cobblemon.mod.common.api.events.entity.SpawnEvent;
import com.cobblemon.mod.common.api.events.pokemon.PokemonSentEvent;
import com.cobblemon.mod.common.api.events.pokemon.ShinyChanceCalculationEvent;
import com.cobblemon.mod.common.api.pokemon.status.Statuses;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.battles.actor.PlayerBattleActor;
import com.cobblemon.mod.common.entity.npc.NPCBattleActor;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.platform.events.PlatformEvents;
import com.necro.raid.dens.common.advancements.RaidDenCriteriaTriggers;
import com.necro.raid.dens.common.config.*;
import com.necro.raid.dens.common.data.raid.Script;
import com.necro.raid.dens.common.data.support.RaidPartyProvider;
import com.necro.raid.dens.common.events.ModifyShinyRateEvent;
import com.necro.raid.dens.common.events.RaidEvents;
import com.necro.raid.dens.common.network.RaidDenNetworkMessages;
import com.necro.raid.dens.common.data.raid.RaidTier;
import com.necro.raid.dens.common.raids.RaidSession;
import com.necro.raid.dens.common.raids.RaidState;
import com.necro.raid.dens.common.raids.battle.RaidConditions;
import com.necro.raid.dens.common.raids.moves.RaidMoveSelector;
import com.necro.raid.dens.common.raids.status.ShieldStatus;
import com.necro.raid.dens.common.registry.CustomRaidRegistries;
import com.necro.raid.dens.common.raids.scripts.RaidScriptDecoder;
import com.necro.raid.dens.common.showdown.RaidDensShowdownRegistry;
import com.necro.raid.dens.common.statistics.RaidStatistics;
import com.necro.raid.dens.common.util.IRaidAccessor;
import com.necro.raid.dens.common.util.IRaidBattle;
import com.necro.raid.dens.common.util.IShinyRate;
import com.necro.raid.dens.common.util.RaidUtils;
import kotlin.Unit;
import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.serializer.JanksonConfigSerializer;
import me.shedaniel.cloth.clothconfig.shadowed.blue.endless.jankson.Jankson;
import me.shedaniel.cloth.clothconfig.shadowed.blue.endless.jankson.JsonElement;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.StreamSupport;

public class CobblemonRaidDens {
    public static final String MOD_ID = "cobblemonraiddens";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static RaidConfig CONFIG;
    public static BlacklistConfig BLACKLIST_CONFIG;
    public static ConditionsConfig CONDITIONS_CONFIG;
    public static GeneratorConfig GENERATOR_CONFIG;
    public static final Map<RaidTier, TierConfig> TIER_CONFIG = new EnumMap<>(RaidTier.class);

    public static void init() {
        LOGGER.info("Initialising {}", MOD_ID);

        initConfig();
        initUtils();
        initRegistries();
        registerCobblemonEvents();
        RaidEvents.registerEvents();
        RaidDensShowdownRegistry.registerInstructions();
        RaidMoveSelector.init();
    }

    private static void initConfig() {
        AutoConfig.register(RaidConfig.class, JanksonConfigSerializer::new);
        CONFIG = AutoConfig.getConfigHolder(RaidConfig.class).getConfig();
        AutoConfig.register(BlacklistConfig.class, JanksonConfigSerializer::new);
        BLACKLIST_CONFIG = AutoConfig.getConfigHolder(BlacklistConfig.class).getConfig();
        AutoConfig.register(ConditionsConfig.class, JanksonConfigSerializer::new);
        CONDITIONS_CONFIG = AutoConfig.getConfigHolder(ConditionsConfig.class).getConfig();
        AutoConfig.register(GeneratorConfig.class, JanksonConfigSerializer::new);
        GENERATOR_CONFIG = AutoConfig.getConfigHolder(GeneratorConfig.class).getConfig();

        Jankson jankson = Jankson.builder()
            .registerDeserializer(JsonElement.class, Script.class, (script, marshaller) -> Script.deserialize(script))
            .build();

        AutoConfig.register(TierOneConfig.class, (config, cls) -> new JanksonConfigSerializer<>(config, cls, jankson));
        TIER_CONFIG.put(RaidTier.TIER_ONE, AutoConfig.getConfigHolder(TierOneConfig.class).getConfig());
        AutoConfig.register(TierTwoConfig.class, (config, cls) -> new JanksonConfigSerializer<>(config, cls, jankson));
        TIER_CONFIG.put(RaidTier.TIER_TWO, AutoConfig.getConfigHolder(TierTwoConfig.class).getConfig());
        AutoConfig.register(TierThreeConfig.class, (config, cls) -> new JanksonConfigSerializer<>(config, cls, jankson));
        TIER_CONFIG.put(RaidTier.TIER_THREE, AutoConfig.getConfigHolder(TierThreeConfig.class).getConfig());
        AutoConfig.register(TierFourConfig.class, (config, cls) -> new JanksonConfigSerializer<>(config, cls, jankson));
        TIER_CONFIG.put(RaidTier.TIER_FOUR, AutoConfig.getConfigHolder(TierFourConfig.class).getConfig());
        AutoConfig.register(TierFiveConfig.class, (config, cls) -> new JanksonConfigSerializer<>(config, cls, jankson));
        TIER_CONFIG.put(RaidTier.TIER_FIVE, AutoConfig.getConfigHolder(TierFiveConfig.class).getConfig());
        AutoConfig.register(TierSixConfig.class, (config, cls) -> new JanksonConfigSerializer<>(config, cls, jankson));
        TIER_CONFIG.put(RaidTier.TIER_SIX, AutoConfig.getConfigHolder(TierSixConfig.class).getConfig());
        AutoConfig.register(TierSevenConfig.class, (config, cls) -> new JanksonConfigSerializer<>(config, cls, jankson));
        TIER_CONFIG.put(RaidTier.TIER_SEVEN, AutoConfig.getConfigHolder(TierSevenConfig.class).getConfig());
    }

    private static void initUtils() {
        RaidUtils.init();
        RaidStatistics.init();
        RaidDenCriteriaTriggers.init();
        RaidConditions.init();
    }

    private static void initRegistries() {
        RaidScriptDecoder.init();
        CustomRaidRegistries.registerDefaults();
        Statuses.registerStatus(new ShieldStatus());
        RaidPartyProvider.Companion.init();
    }

    private static void registerCobblemonEvents() {
        CobblemonEvents.LOOT_DROPPED.subscribe(Priority.HIGHEST, event -> {
            cancelLootDrops(event);
            return Unit.INSTANCE;
        });
        CobblemonEvents.SHINY_CHANCE_CALCULATION.subscribe(Priority.HIGHEST, event -> {
            setRaidShinyRate(event);
            return Unit.INSTANCE;
        });
        CobblemonEvents.POKEMON_ENTITY_SPAWN.subscribe(Priority.HIGHEST, event -> {
            cancelWildSpawn(event);
            return Unit.INSTANCE;
        });
        CobblemonEvents.POKEMON_SENT_POST.subscribe(Priority.NORMAL, event -> {
            sendHealthBarPacket(event);
            return Unit.INSTANCE;
        });
        CobblemonEvents.BATTLE_ENDED.subscribe(Priority.HIGHEST, event -> {
            raidFailEvent(event.getBattle(), event.getBattle().getFled());
            return Unit.INSTANCE;
        });
        CobblemonEvents.BATTLE_FAINTED.subscribe(Priority.HIGHEST, event -> {
            if (event.getBattle().getEnded() || event.getKilled().getActor().getType() != ActorType.PLAYER) return Unit.INSTANCE;
            else if (StreamSupport.stream(event.getBattle().getActors().spliterator(), false).anyMatch(actor -> actor.getType() == ActorType.PLAYER && actor.getPokemonList().stream().anyMatch(pokemon -> pokemon.getHealth() > 0))) return Unit.INSTANCE;
            event.getBattle().getActors().forEach(actor -> {
                if (actor instanceof AIBattleActor aiActor) aiActor.onChoiceRequested();
            });
            return Unit.INSTANCE;
        });
        PlatformEvents.SERVER_PLAYER_LOGOUT.subscribe(Priority.HIGHEST, event -> {
            PokemonBattle battle = BattleRegistry.getBattleByParticipatingPlayer(event.getPlayer());
            if (battle != null) raidFailEvent(battle, event.getPlayer(), false);
        });
    }

    private static void raidFailEvent(PokemonBattle battle, boolean ignoreLives) {
        try {
            RaidSession session = ((IRaidBattle) battle).crd_getRaidSession();
            if (session == null || session.isFinished() || (session.getActive() != null && session.getActive().isFinished())) return;
            else if (session.getActive() != null && session.getActive().getRaidState() == RaidState.SUCCESS) return;
            if (battle.getWinners().stream().anyMatch(actor -> actor instanceof PlayerBattleActor || actor instanceof NPCBattleActor)) return;
            List<BattleActor> losers = !battle.getLosers().isEmpty()
                ? battle.getLosers()
                : StreamSupport.stream(battle.getActors().spliterator(), false).toList();
            losers.stream()
                .filter(PlayerBattleActor.class::isInstance)
                .map(actor -> ((PlayerBattleActor) actor).getEntity())
                .filter(Objects::nonNull)
                .forEach(player -> session.removePlayer(player, battle, ignoreLives));
            losers.stream()
                .filter(NPCBattleActor.class::isInstance)
                .map(actor -> ((NPCBattleActor) actor).getEntity())
                .filter(Objects::nonNull)
                .forEach(npc -> session.removeNPC(npc, battle, true));
        }
        catch (NullPointerException ignored) {}
    }

    private static void raidFailEvent(PokemonBattle battle, ServerPlayer player, boolean ignoreLives) {
        try {
            RaidSession session = ((IRaidBattle) battle).crd_getRaidSession();
            if (session == null || session.isFinished() || (session.getActive() != null && session.getActive().isFinished())) return;
            else if (session.getActive() != null && session.getActive().getRaidState() == RaidState.SUCCESS) return;
            if (battle.getWinners().stream().anyMatch(actor -> actor instanceof PlayerBattleActor || actor instanceof NPCBattleActor)) return;
            session.removePlayer(player, battle, ignoreLives);
        }
        catch (NullPointerException ignored) {}
    }

    private static void cancelLootDrops(LootDroppedEvent event) {
        if (!(event.getEntity() instanceof PokemonEntity pokemonEntity)) return;
        else if (!((IRaidAccessor) pokemonEntity).crd_isRaidBoss()) return;
        event.cancel();
    }

    private static void setRaidShinyRate(ShinyChanceCalculationEvent event) {
        event.addModificationFunction((chance, player, pokemon) -> {
            Float shinyRate = ((IShinyRate) pokemon).crd_getRaidShinyRate();
            float finalChance = shinyRate == null || shinyRate < 0 ? chance : shinyRate;
            ModifyShinyRateEvent e = new ModifyShinyRateEvent(player, pokemon, finalChance);
            RaidEvents.MODIFY_SHINY_RATE.emit(e);
            return e.shinyRate();
        });
    }

    private static void cancelWildSpawn(SpawnEvent<PokemonEntity> event) {
        if (!RaidUtils.isRaidDimension(event.getSpawnablePosition().getWorld())) return;
        else if (event.getEntity().getOwner() != null) return;
        else if (((IRaidAccessor) event.getEntity()).crd_isRaidBoss()) return;
        event.cancel();
    }

    @SuppressWarnings("ConstantConditions")
    private static void sendHealthBarPacket(PokemonSentEvent.Post event) {
        PokemonEntity pokemonEntity = event.getPokemonEntity();
        if (pokemonEntity == null) return;
        PokemonBattle battle = pokemonEntity.getBattle();
        if (battle == null || !((IRaidBattle) battle).crd_isRaid()) return;
        RaidSession raid = ((IRaidBattle) battle).crd_getRaidSession();
        raid.activePlayers().forEach(player -> RaidDenNetworkMessages.RAID_HEALTH_BAR.accept(player, List.of(pokemonEntity.getId()), true));
    }
}
