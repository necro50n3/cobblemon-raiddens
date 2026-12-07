package com.necro.raid.dens.common.data.raid;

import com.cobblemon.mod.common.CobblemonEntities;
import com.cobblemon.mod.common.CobblemonMovesetBuilders;
import com.cobblemon.mod.common.api.drop.DropTable;
import com.cobblemon.mod.common.api.mark.Mark;
import com.cobblemon.mod.common.api.mark.Marks;
import com.cobblemon.mod.common.api.moves.*;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.api.pokemon.feature.*;
import com.cobblemon.mod.common.api.properties.CustomPokemonProperty;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Gender;
import com.cobblemon.mod.common.pokemon.IVs;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobblemon.mod.common.pokemon.Species;
import com.cobblemon.mod.common.pokemon.abilities.HiddenAbility;
import com.cobblemon.mod.common.util.adapters.IdentifierAdapter;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import com.google.gson.annotations.SerializedName;
import com.google.gson.reflect.TypeToken;
import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.compat.ModCompat;
import com.necro.raid.dens.common.compat.sizevariations.RaidDensSizeVariationsCompat;
import com.necro.raid.dens.common.config.TierConfig;
import com.necro.raid.dens.common.data.adapters.*;
import com.necro.raid.dens.common.raids.adventure.AdventureNode;
import com.necro.raid.dens.common.raids.moves.RaidMovesetBuilder;
import com.necro.raid.dens.common.registry.CustomRaidRegistries;
import com.necro.raid.dens.common.util.*;
import kotlin.Unit;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.nio.charset.StandardCharsets;
import java.util.*;

public class RaidBoss {
    public static final Gson GSON;

    @SerializedName("pokemon")
    private PokemonProperties reward;
    private PokemonProperties boss;
    @SerializedName("raid_tier")
    private RaidTier raidTier;
    @SerializedName("raid_type")
    private RaidType raidType;
    @SerializedName("raid_feature")
    private String raidFeature;
    @SerializedName("loot_table")
    private BossLootTable lootTable;
    private Double weight;
    private List<String> den;
    private UniqueKey key;
    @SerializedName("boss_bar_text")
    private Component bossBarText;
    private Float scale;
    @SerializedName("force_dynamax")
    private Boolean forceDynamax;
    private ResourceLocation music;
    @SerializedName("no_ai")
    private Boolean noAi;
    @SerializedName("adventure")
    private List<AdventureNode> nodes;

    @SerializedName("max_players")
    private Integer maxPlayers;
    @SerializedName("max_clears")
    private Integer maxClears;
    @SerializedName("ha_rate")
    private Double haRate;
    @SerializedName("max_cheers")
    private Integer maxCheers;
    @SerializedName("raid_party_size")
    private Integer raidPartySize;
    @SerializedName("health_multi")
    private Integer healthMulti;
    @SerializedName("multiplayer_health_multi")
    private Float multiplayerHealthMulti;
    @SerializedName("shiny_rate")
    private Float shinyRate;
    private Integer currency;
    @SerializedName("max_catches")
    private Integer maxCatches;
    private Map<String, Script> script;
    @SerializedName("raid_ai")
    private String raidAI;
    private List<String> marks;
    private Integer lives;
    @SerializedName("players_share_lives")
    private Boolean playersShareLives;
    private Integer energy;
    @SerializedName("required_damage")
    private Float requiredDamage;
    @SerializedName("catch_rate")
    private Float catchRate;
    @SerializedName("battle_format")
    private RaidBattleFormat battleFormat;
    @SerializedName("attacks_per_turn")
    private Integer attacksPerTurn;

    private transient PokemonProperties cachedBossProperties;
    private transient List<ResourceLocation> densActual;
    private transient boolean isAdventure;

    private transient ResourceLocation displaySpecies;
    private transient Set<String> displayAspects;

    private transient ResourceLocation id;

    public RaidBoss(PokemonProperties reward,PokemonProperties boss, RaidTier raidTier, RaidType raidType,
                    String raidFeature, BossLootTable lootTable, Double weight, List<String> den, UniqueKey key,
                    Component bossBarText, Float scale, Boolean forceDynamax, ResourceLocation music, Boolean noAi, List<AdventureNode> nodes,
                    Integer maxPlayers, Integer maxClears, Double haRate, Integer maxCheers, Integer raidPartySize, Integer healthMulti,
                    Float multiplayerHealthMulti, Float shinyRate, Integer currency, Integer maxCatches, Map<String, Script> script,
                    String raidAI, List<String> marks, Integer lives, Boolean playersShareLives, Integer energy, Float requiredDamage,
                    Float catchRate, RaidBattleFormat battleFormat, Integer attacksPerTurn) {
        this.reward = reward;
        this.boss = boss;
        this.raidTier = raidTier;
        this.raidType = raidType;
        this.raidFeature = raidFeature;
        this.lootTable = lootTable;
        this.weight = weight;
        this.den = den;
        this.key = key;
        this.bossBarText = bossBarText;
        this.scale = scale;
        this.forceDynamax = forceDynamax;
        this.music = music;
        this.noAi = noAi;
        this.nodes = nodes;

        this.maxPlayers = maxPlayers;
        this.maxClears = maxClears;
        this.haRate = haRate;
        this.maxCheers = maxCheers;
        this.raidPartySize = raidPartySize;
        this.healthMulti = healthMulti;
        this.multiplayerHealthMulti = multiplayerHealthMulti;
        this.shinyRate = shinyRate;
        this.currency = currency;
        this.maxCatches = maxCatches;
        this.script = script;
        this.raidAI = raidAI;
        this.marks = marks;
        this.lives = lives;
        this.playersShareLives = playersShareLives;
        this.energy = energy;
        this.requiredDamage = requiredDamage;
        this.catchRate = catchRate;
        this.battleFormat = battleFormat;
        this.attacksPerTurn = attacksPerTurn;

        this.cachedBossProperties = null;
        this.densActual = new ArrayList<>();
        this.isAdventure = false;
        this.displaySpecies = null;
        this.displayAspects = null;
        this.id = null;
    }

    public RaidBoss() {
        this.reward = null;
        this.boss = null;
        this.raidTier = null;
        this.raidType = null;
        this.raidFeature = null;
        this.lootTable = null;
        this.weight = null;
        this.den = null;
        this.key = null;
        this.bossBarText = null;
        this.scale = null;
        this.forceDynamax = null;
        this.music = null;
        this.noAi = null;
        this.nodes = null;

        this.maxPlayers = null;
        this.maxClears = null;
        this.haRate = null;
        this.maxCheers = null;
        this.raidPartySize = null;
        this.healthMulti = null;
        this.multiplayerHealthMulti = null;
        this.shinyRate = null;
        this.currency = null;
        this.maxCatches = null;
        this.script = null;
        this.raidAI = null;
        this.marks = null;
        this.lives = null;
        this.playersShareLives = null;
        this.energy = null;
        this.requiredDamage = null;
        this.catchRate = null;
        this.battleFormat = null;
        this.attacksPerTurn = null;

        this.cachedBossProperties = null;
        this.densActual = new ArrayList<>();
        this.isAdventure = false;
        this.displaySpecies = null;
        this.displayAspects = null;
        this.id = null;
    }

    public void createDisplayAspects() {
        Pokemon displayPokemon = this.getBossProperties().create();
        displayPokemon.setShiny(this.getShinyRate() == 1.0f);

        this.displaySpecies = displayPokemon.getSpecies().getResourceIdentifier();
        this.displayAspects = displayPokemon.getAspects();
    }

    public void setDisplaySpecies(ResourceLocation species) {
        this.displaySpecies = species;
    }

    public void setDisplayAspects(Set<String> aspects) {
        this.displayAspects = aspects;
    }

    @SuppressWarnings("ConstantConditions")
    public void applyDefaults() {
        if (this.reward == null) throw new JsonSyntaxException("Missing required field: \"pokemon\"");
        if (this.reward.getSpecies() == null || this.reward.getSpecies().isBlank()) throw new JsonSyntaxException("Missing required field: \"pokemon.species\"");
        if (this.raidTier == null) throw new JsonSyntaxException("Missing required field: \"raid_tier\"");
        if (this.raidType == null) throw new JsonSyntaxException("Missing required field: \"raid_type\"");
        if (this.reward.getEvs() != null && this.reward.getEvs().total() > 0) ((IEVExtension) (Object) this.reward.getEvs()).crd_validate();

        TierConfig tierConfig = CobblemonRaidDens.TIER_CONFIG.get(this.raidTier);

        if (this.raidFeature == null) this.raidFeature = "default";
        else this.raidFeature = this.raidFeature.toLowerCase(Locale.ROOT);
        if (this.weight == null) this.weight = 20.0;
        if (this.den == null) this.den = List.of("#cobblemonraiddens:default");
        if (this.key == null) this.key = new UniqueKey();
        if (this.forceDynamax == null) this.forceDynamax = false;
        if (this.music == null) this.music = ResourceLocation.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "battle.raid." + this.raidTier.getSerializedName());
        if (this.noAi == null) this.noAi = true;
        if (this.nodes == null) this.nodes = new ArrayList<>();

        if (this.maxPlayers == null) this.maxPlayers = tierConfig.maxPlayers();
        if (this.maxClears == null) this.maxClears = tierConfig.maxClears();
        if (this.haRate == null) this.haRate = tierConfig.haRate();
        if (this.maxCheers == null) this.maxCheers = tierConfig.maxCheers();
        if (this.raidPartySize == null) this.raidPartySize = tierConfig.raidPartySize();
        if (this.healthMulti == null) this.healthMulti = tierConfig.healthMultiplier();
        if (this.multiplayerHealthMulti == null) this.multiplayerHealthMulti = tierConfig.multiplayerHealthMultiplier();
        if (this.shinyRate == null) this.shinyRate = tierConfig.shinyRate();
        if (this.currency == null) this.currency = tierConfig.currency();
        if (this.maxCatches == null) this.maxCatches = tierConfig.maxCatches();
        if (this.script == null) this.script = tierConfig.defaultScripts();
        if (this.raidAI == null) this.raidAI = tierConfig.raidAI();
        if (this.marks == null) this.marks = new ArrayList<>(List.of(tierConfig.marks()));
        if (this.lives == null) this.lives = tierConfig.lives();
        if (this.playersShareLives == null) this.playersShareLives = tierConfig.playersShareLives();
        if (this.energy == null) this.energy = tierConfig.energy();
        if (this.requiredDamage == null) this.requiredDamage = tierConfig.requiredDamage();
        if (this.catchRate == null) this.catchRate = tierConfig.catchRate();
        if (this.battleFormat == null) this.battleFormat = tierConfig.battleFormat();
        if (this.attacksPerTurn == null) this.attacksPerTurn = tierConfig.attacksPerTurn();

        if (this.boss == null) this.boss = new PokemonProperties();
        this.applyAspects();
    }

    public void applyAspects() {
        Set<String> aspects = new HashSet<>(this.boss.getAspects());
        List<CustomPokemonProperty> customProperties = new ArrayList<>(this.boss.getCustomProperties());
        customProperties.add(new FlagSpeciesFeature("uncatchable", true));
        CustomRaidRegistries.FEATURE_REGISTRY.get(this.raidFeature).applyAspects(aspects, customProperties);

        this.boss.setAspects(aspects);
        this.boss.setCustomProperties(customProperties);
    }

    public PokemonEntity getBossEntity(ServerLevel level, RaidSyncContext raidSync) {
        PokemonProperties properties = this.getBossProperties().copy();
        TierConfig tierConfig = CobblemonRaidDens.TIER_CONFIG.get(this.getTier());
        if (properties.getLevel() == null) properties.setLevel(tierConfig.bossLevel());
        if (properties.getTeraType() == null) properties.setTeraType(this.getType().getSerializedName());
        properties.setMinPerfectIVs(6);

        Pokemon pokemon;
        Set<String> aspects = raidSync == null ? null : raidSync.aspects();
        if (aspects != null) {
            properties.setAspects(aspects);
            pokemon = properties.create();
            pokemon.setShiny(aspects.contains("shiny"));

            if (aspects.contains("male")) pokemon.setGender(Gender.MALE);
            else if (aspects.contains("female")) pokemon.setGender(Gender.FEMALE);

            if (aspects.contains("radiant-radiant")) new StringSpeciesFeature("radiant", "radiant").apply(pokemon);
            else if (aspects.contains("radiant-regular")) new StringSpeciesFeature("radiant", "regular").apply(pokemon);
        }
        else if (CobblemonRaidDens.CONFIG.sync_rewards && properties.getShiny() == null) {
            pokemon = new Pokemon();
            properties.apply(pokemon);
            pokemon.initialize();
            ((IShinyRate) pokemon).crd_setRaidShinyRate(this.getShinyRate());
            properties.roll(pokemon, null);
        }
        else {
            if (properties.getShiny() == null) properties.setShiny(false);
            pokemon = properties.create();
        }
        if (aspects == null && !CobblemonRaidDens.CONFIG.sync_rewards) new StringSpeciesFeature("radiant", "regular").apply(pokemon);

        if (raidSync != null) properties.setMoves(raidSync.moves());

        if (properties.getAbility() == null && level.getRandom().nextDouble() < this.getHaRate()) {
            pokemon.getForm().getAbilities().getMapping().values().forEach(
                abilities -> {
                    List<HiddenAbility> hidden = abilities.stream()
                        .filter(a -> a instanceof HiddenAbility)
                        .map(a -> (HiddenAbility) a)
                        .toList();
                    if (hidden.isEmpty()) return;
                    HiddenAbility chosen = hidden.get(level.getRandom().nextInt(hidden.size()));
                    pokemon.setAbility$common(chosen.getTemplate().create(false, chosen.getPriority()));
                }
            );
        }

        this.setMoveSet(properties, pokemon, true);
        pokemon.getPersistentData().putBoolean("raid", true);
        new StringSpeciesFeature("raid", "boss").apply(pokemon);
        int attacksPerTurn;
        if (this.attacksPerTurn != null && this.attacksPerTurn > 0) attacksPerTurn = this.attacksPerTurn;
        else {
            attacksPerTurn = switch (this.battleFormat) {
                case RaidBattleFormat.DOUBLES -> 2;
                case RaidBattleFormat.TRIPLES -> 3;
                case RaidBattleFormat.QUADRUPLES -> 4;
                case RaidBattleFormat.PENTUPLES -> 5;
                case RaidBattleFormat.SEXTUPLES -> 6;
                default -> 1;
            };
        }
        new IntSpeciesFeature("attacks_per_turn", attacksPerTurn).apply(pokemon);

        PokemonEntity pokemonEntity = new PokemonEntity(level, pokemon, CobblemonEntities.POKEMON);
        pokemonEntity.setDrops(new DropTable());
        pokemonEntity.addTag("alphas.non_wild");

        CustomRaidRegistries.FEATURE_REGISTRY.get(this.raidFeature).applyToBoss(pokemon, pokemonEntity);

        ((IRaidAccessor) pokemonEntity).crd_setRaidBoss(this.id);
        pokemonEntity.getPokemon().setScaleModifier(this.scale == null ? this.calculateScale(pokemonEntity) : this.scale);

        pokemonEntity.refreshDimensions();
        pokemon.onChange(null);

        return pokemonEntity;
    }

    private float calculateScale(PokemonEntity pokemon) {
        float height;
        if (new StringSpeciesFeature("dynamax_form", "gmax").matches(pokemon)) height = pokemon.getExposedSpecies().getHeight();
        else height = pokemon.getExposedSpecies().getForm(pokemon.getAspects()).getHeight();

        EntityDimensions dimension = pokemon.getExposedSpecies().getForm(pokemon.getAspects()).getHitbox();
        float hitbox = Math.max(dimension.height(), dimension.width() / 1.5F);
        float baseScale = pokemon.getExposedSpecies().getForm(pokemon.getAspects()).getBaseScale();

        float scaleFactor;
        if (hitbox == 1F && baseScale == 1F) scaleFactor = height / 10F;
        else scaleFactor = hitbox * baseScale;

        return this.applyScaling(scaleFactor);
    }

    private float applyScaling(float scale) {
        return Mth.clamp(10F / scale, 1.0F, 6.0F);
    }

    public Pokemon getRewardPokemon(ServerPlayer player) {
        PokemonProperties properties = this.reward.copy();
        TierConfig tierConfig = CobblemonRaidDens.TIER_CONFIG.get(this.getTier());
        if (properties.getMinPerfectIVs() == null) properties.setMinPerfectIVs(tierConfig.ivs());
        if (properties.getLevel() == null) properties.setLevel(tierConfig.rewardLevel());
        if (properties.getTeraType() == null) properties.setTeraType(this.getType().getSerializedName());

        Pokemon pokemon = new Pokemon();
        properties.apply(pokemon);
        pokemon.initialize();
        if (!CobblemonRaidDens.CONFIG.sync_rewards) {
            ((IShinyRate) pokemon).crd_setRaidShinyRate(this.shinyRate);
            properties.roll(pokemon, player);

            if (properties.getAbility() == null && player.getRandom().nextDouble() < this.getHaRate()) {
                pokemon.getForm().getAbilities().getMapping().values().forEach(
                    abilities -> {
                        List<HiddenAbility> hidden = abilities.stream()
                            .filter(a -> a instanceof HiddenAbility)
                            .map(a -> (HiddenAbility) a)
                            .toList();
                        if (hidden.isEmpty()) return;
                        HiddenAbility chosen = hidden.get(player.getRandom().nextInt(hidden.size()));
                        pokemon.setAbility$common(chosen.getTemplate().create(false, chosen.getPriority()));
                    }
                );
            }
        }

        this.setMoveSet(properties, pokemon, false);
        for (Mark mark : this.buildMarks()) pokemon.exchangeMark(mark, true);
        new StringSpeciesFeature("raid", "reward").apply(pokemon);

        CustomRaidRegistries.FEATURE_REGISTRY.get(this.raidFeature).applyToReward(properties, pokemon);
        if (ModCompat.SIZE_VARIATIONS.isLoaded()) RaidDensSizeVariationsCompat.setRandomSize(pokemon, player);

        if (!CobblemonRaidDens.CONFIG.use_natural_ivs) {
            IVs ivs = pokemon.getIvs();
            IVs randomIVs = IVs.createRandomIVs(0);
            pokemon.setIvs$common(randomIVs);
            ivs.forEach(entry -> {
                if (entry.getValue() != IVs.MAX_VALUE) return;
                randomIVs.setHyperTrainedIV(entry.getKey(), entry.getValue());
            });
        }

        return pokemon;
    }

    private void setMoveSet(PokemonProperties properties, Pokemon pokemon, boolean isRaidBoss) {
        List<String> tempMoves = properties.getMoves();
        List<MoveTemplate> moves;
        List<List<String>> builder = ((IProperties) properties).crd_getMovesetBuilder();
        MoveSet moveSet = pokemon.getMoveSet();
        if (tempMoves != null) {
            moves = tempMoves.stream().map(Moves::getByName).toList();
        }
        else if (builder != null) {
            moves = RaidMovesetBuilder.fromList(builder).build(pokemon.getForm(), pokemon.getLevel()).getMoveTemplates();
        }
        else {
            String builderId = switch (this.raidTier) {
                case TIER_THREE, TIER_FOUR -> "raid_2";
                case TIER_FIVE, TIER_SIX, TIER_SEVEN -> "raid_3";
                default -> "raid_1";
            };
            MovesetBuilder raidMovesetBuilder = CobblemonMovesetBuilders.INSTANCE.getMovesetBuilders().get(ResourceLocation.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, builderId));
            moves = raidMovesetBuilder.build(pokemon.getForm(), pokemon.getLevel()).getMoveTemplates();
        }

        moveSet.clear();
        moveSet.doWithoutEmitting(() -> {
            for (int i = 0; i < moves.size(); i++) {
                MoveTemplate mt = moves.get(i);
                moveSet.setMove(i, mt.create());
                Move move = moveSet.get(i);
                assert move != null;
                if (isRaidBoss) move.setCurrentPp(99);
                else move.update();
            }
            return Unit.INSTANCE;
        });
        moveSet.update();
    }

    public ResourceLocation getId() {
        return this.id;
    }

    public PokemonProperties getReward() {
        return this.reward;
    }

    public PokemonProperties getBoss() {
        return this.boss;
    }

    public RaidTier getTier() {
        return this.raidTier;
    }

    public RaidType getType() {
        return this.raidType;
    }

    public String getFeature() {
        return this.raidFeature;
    }

    public BossLootTable getLootTable() {
        return this.lootTable;
    }

    public Double getWeight() {
        return this.weight;
    }

    public List<String> getDens() {
        return this.den;
    }

    public UniqueKey getKey() {
        return this.key;
    }

    public Component getBossBarText() {
        return this.bossBarText;
    }

    public Float getScale() {
        return this.scale;
    }

    public Boolean getForceDynamax() {
        return this.forceDynamax;
    }

    public ResourceLocation getMusic() {
        return this.music;
    }

    public Boolean getNoAi() {
        return this.noAi;
    }

    public Integer getMaxPlayers() {
        if (this.getBattleFormat() == RaidBattleFormat.RAID) return Math.min(this.maxPlayers, 4);
        return this.maxPlayers;
    }

    public Integer getMaxClears() {
        return this.maxClears;
    }

    public Double getHaRate() {
        return this.haRate;
    }

    public Integer getMaxCheers() {
        return this.maxCheers;
    }

    public Integer getRaidPartySize() {
        return this.raidPartySize;
    }

    public Integer getHealthMulti() {
        return this.healthMulti;
    }

    public Float getMultiplayerHealthMulti() {
        return this.multiplayerHealthMulti;
    }

    public Float getShinyRate() {
        return this.shinyRate;
    }

    public Integer getCurrency() {
        return this.currency;
    }

    public Integer getMaxCatches() {
        return this.maxCatches;
    }

    public Map<String, Script> getScript() {
        return this.script;
    }

    public String getRaidAI() {
        return this.raidAI;
    }

    public List<AdventureNode> getNodes() {
        return this.nodes;
    }

    public List<AdventureNode> copyNodes() {
        List<AdventureNode> copies = new ArrayList<>();
        this.nodes.forEach(node -> copies.add(node.copy()));
        return copies;
    }

    public List<String> getMarks() {
        return this.marks;
    }

    public List<Mark> buildMarks() {
        return this.marks.stream().map(string -> Marks.getByIdentifier(ResourceLocation.parse(string))).filter(Objects::nonNull).toList();
    }

    public Integer getLives() {
        return this.lives;
    }

    public Boolean getPlayersShareLives() {
        return this.playersShareLives;
    }

    public Integer getEnergy() {
        return this.energy;
    }

    public Float getRequiredDamage() {
        return this.requiredDamage;
    }

    public Float getCatchRate() {
        return this.catchRate;
    }

    public RaidBattleFormat getBattleFormat() {
        return this.battleFormat;
    }
    
    public Integer getAttacksPerTurn() {
        return this.attacksPerTurn;
    }

    public Species getDisplaySpecies() {
        if (this.displaySpecies == null) return null;
        return PokemonSpecies.getByIdentifier(this.displaySpecies);
    }

    public ResourceLocation getDisplaySpeciesIdentifier() {
        return this.displaySpecies;
    }

    public Set<String> getDisplayAspects() {
        return this.displayAspects;
    }

    public PokemonProperties getBossProperties() {
        if (this.cachedBossProperties == null) this.cachedBossProperties = PropertiesAdapter.apply(this.reward, this.boss);
        return this.cachedBossProperties;
    }

    public List<ItemStack> getRandomRewards(ServerLevel level, ItemStack itemStack, Player player, boolean applyBonus) {
        if (this.lootTable == null) return new ArrayList<>();
        return this.lootTable.getRandomRewards(level, itemStack, player, applyBonus);
    }

    public ResourceLocation getRandomDen(RandomSource random) {
        if (this.densActual.isEmpty()) this.resolveDens();

        if (this.densActual.size() == 1) return this.densActual.getFirst();
        else return this.densActual.get(random.nextInt(this.densActual.size()));
    }

    private void resolveDens() {
        List<ResourceLocation> validDens = new ArrayList<>();
        for (String value : this.den) {
            if (value.startsWith("#")) validDens.addAll(CustomRaidRegistries.RAID_DEN_REGISTRY.getStructures(ResourceLocation.parse(value.substring(1))));
            else validDens.add(ResourceLocation.parse(value));
        }
        validDens.removeIf(CustomRaidRegistries.RAID_DEN_REGISTRY::isNotValidStructure);
        if (validDens.isEmpty()) validDens.add(CustomRaidRegistries.RAID_DEN_REGISTRY.defaultKey());
        this.densActual = validDens;
    }

    public void setId(ResourceLocation id) {
        this.id = id;
    }

    public void setReward(PokemonProperties properties) {
        this.reward = properties;
    }

    public void setBoss(PokemonProperties properties) {
        this.boss = properties;
    }

    public void setTier(RaidTier tier) {
        this.raidTier = tier;
    }

    public void setFeature(String feature) {
        this.raidFeature = feature.toLowerCase(Locale.ROOT);
    }

    public void setType(RaidType type) {
        this.raidType = type;
    }

    public void setLootTable(BossLootTable lootTable) {
        this.lootTable = lootTable;
    }

    public void setWeight(Double weight) {
        this.weight = weight;
    }

    public void setDens(List<String> den) {
        this.den = new ArrayList<>(den);
    }

    public void setKey(UniqueKey key) {
        this.key = key;
    }

    public void setBossBarText(Component component) {
        this.bossBarText = component;
    }

    public void setScale(Float scale) {
        this.scale = scale;
    }

    public void setForceDynamax(Boolean forceDynamax) {
        this.forceDynamax = forceDynamax;
    }

    public void setMusic(ResourceLocation music) {
        this.music = music;
    }

    public void setNoAi(Boolean noAi) {
        this.noAi = noAi;
    }

    public void setMaxPlayers(Integer maxPlayers) {
        this.maxPlayers = maxPlayers;
    }

    public void setMaxClears(Integer maxClears) {
        this.maxClears = maxClears;
    }

    public void setHaRate(Double haRate) {
        this.haRate = haRate;
    }

    public void setMaxCheers(Integer maxCheers) {
        this.maxCheers = maxCheers;
    }

    public void setRaidPartySize(Integer raidPartySize) {
        this.raidPartySize = raidPartySize;
    }

    public void setHealthMulti(Integer healthMulti) {
        this.healthMulti = healthMulti;
    }

    public void setMultiplayerHealthMulti(Float multiplayerHealthMulti) {
        this.multiplayerHealthMulti = multiplayerHealthMulti;
    }

    public void setShinyRate(Float shinyRate) {
        this.shinyRate = shinyRate;
    }

    public void setCurrency(Integer currency) {
        this.currency= currency;
    }

    public void setMaxCatches(Integer maxCatches) {
        this.maxCatches = maxCatches;
    }

    public void setScript(Map<String, Script> script) {
        this.script = new HashMap<>(script);
    }

    public void setRaidAI(String raidAI) {
        this.raidAI = raidAI;
    }

    public void setNodes(List<AdventureNode> nodes) {
        this.nodes = new ArrayList<>(nodes);
    }

    public void setMarks(List<String> marks) {
        this.marks = new ArrayList<>(marks);
    }

    public void setLives(Integer lives) {
        this.lives = lives;
    }

    public void setPlayersShareLives(Boolean playersShareLives) {
        this.playersShareLives = playersShareLives;
    }

    public void setEnergy(Integer energy) {
        this.energy = energy;
    }

    public void setRequiredDamage(Float requiredDamage) {
        this.requiredDamage = requiredDamage;
    }

    public void setCatchRate(Float catchRate) {
        this.catchRate = catchRate;
    }

    public void setBattleFormat(RaidBattleFormat battleFormat) {
        this.battleFormat = battleFormat;
    }
    
    public void setAttacksPerTurn(Integer attacksPerTurn) {
        this.attacksPerTurn = attacksPerTurn;
    }

    public void clearCaches() {
        this.cachedBossProperties = null;
        if (this.lootTable != null) this.lootTable.clearCache();
        this.densActual = new ArrayList<>();
        this.displaySpecies = null;
        this.displayAspects = null;
    }

    public boolean isAdventure() {
        return this.isAdventure || !this.nodes.isEmpty();
    }

    public void setIsAdventure(boolean isAdventure) {
        this.isAdventure = isAdventure;
    }

    public RaidBoss copy() {
        PokemonProperties rewardCopy = this.reward.copy();
        rewardCopy.setCustomProperties(new ArrayList<>(this.reward.getCustomProperties()));
        PokemonProperties bossCopy = this.boss.copy();
        bossCopy.setCustomProperties(new ArrayList<>(this.boss.getCustomProperties()));

        return new RaidBoss(
            rewardCopy,
            bossCopy,
            this.raidTier,
            this.raidType,
            this.raidFeature,
            this.lootTable,
            this.weight,
            new ArrayList<>(this.den),
            this.key,
            this.bossBarText,
            this.scale,
            this.forceDynamax,
            this.music,
            this.noAi,
            new ArrayList<>(this.nodes),
            this.maxPlayers,
            this.maxClears,
            this.haRate,
            this.maxCheers,
            this.raidPartySize,
            this.healthMulti,
            this.multiplayerHealthMulti,
            this.shinyRate,
            this.currency,
            this.maxCatches,
            new HashMap<>(this.script),
            this.raidAI,
            new ArrayList<>(this.marks),
            this.lives,
            this.playersShareLives,
            this.energy,
            this.requiredDamage,
            this.catchRate,
            this.battleFormat,
            this.attacksPerTurn
        );
    }

    public byte[] encode() {
        return GSON.toJson(this).getBytes(StandardCharsets.UTF_8);
    }

    public static RaidBoss decode(ResourceLocation id, byte[] bytes) {
        RaidBoss boss = GSON.fromJson(new String(bytes, StandardCharsets.UTF_8), RaidBoss.class);
        boss.setId(id);
        boss.createDisplayAspects();
        return boss;
    }

    static {
        GSON = new GsonBuilder()
            .registerTypeAdapter(PokemonProperties.class, new PropertiesAdapter())
            .registerTypeAdapter(ResourceLocation.class, IdentifierAdapter.INSTANCE)
            .registerTypeAdapter(Mark.class, new MarkAdapter())
            .registerTypeAdapter(Script.class, new ScriptAdapter())
            .registerTypeAdapter(UniqueKey.class, new UniqueKeyAdapter())
            .registerTypeAdapter(BossLootTable.class, new BossLootTableAdapter())
            .registerTypeAdapter(Component.class, new RaidBossTextAdapter())
            .registerTypeAdapter(AdventureNode.class, NodeAdapter.INSTANCE)
            .registerTypeAdapter(new TypeToken<List<AdventureNode>>(){}.getType(), NodeListAdapter.INSTANCE)
            .create();
    }
}
