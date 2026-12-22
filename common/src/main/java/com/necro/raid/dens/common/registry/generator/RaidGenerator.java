package com.necro.raid.dens.common.registry.generator;

import com.cobblemon.mod.common.api.moves.categories.DamageCategories;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.api.pokemon.moves.Learnset;
import com.cobblemon.mod.common.api.pokemon.stats.Stat;
import com.cobblemon.mod.common.api.properties.CustomPokemonProperty;
import com.cobblemon.mod.common.api.properties.CustomPokemonPropertyType;
import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.pokemon.FormData;
import com.cobblemon.mod.common.pokemon.Species;
import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.data.raid.RaidBoss;
import com.necro.raid.dens.common.data.raid.RaidBossAdditions;
import com.necro.raid.dens.common.data.raid.RaidTier;
import com.necro.raid.dens.common.data.raid.RaidType;
import com.necro.raid.dens.common.registry.CustomRaidRegistries;
import net.minecraft.resources.ResourceLocation;

import java.util.*;
import java.util.stream.StreamSupport;

public class RaidGenerator {
    public static final RaidGenerator INSTANCE = new RaidGenerator();

    private final Set<String> registered;
    private final List<RaidBossAdditions> additions;

    public RaidGenerator() {
        this.registered = new HashSet<>();
        this.additions = new ArrayList<>();
    }

    public void add(String id) {
        if (id == null || !CobblemonRaidDens.GENERATOR_CONFIG.enabled) return;
        id = (id.contains(":") ? id.split(":")[1] : id).toLowerCase(Locale.ROOT);
        this.registered.add(id);
    }

    public void add(RaidBossAdditions additions) {
        this.additions.add(additions);
    }

    public int additionsSize() {
        return this.additions.size();
    }

    public void generate() {
        if (!CobblemonRaidDens.GENERATOR_CONFIG.enabled) return;
        GeneratorHelper.init();

        boolean isWhitelistEmpty = GeneratorHelper.WHITELIST.isEmpty();

        int count = 0;
        for (Species species : PokemonSpecies.getImplemented()) {
            String name = species.getResourceIdentifier().getPath();
            String id;
            if (species.getResourceIdentifier().getNamespace().equalsIgnoreCase("cobblemon")) id = name;
            else id = species.getResourceIdentifier().toString();
            ResourceLocation baseId = ResourceLocation.parse(id);

            if (this.addRaidBoss(name, id, baseId, species.getBaseStats(), species.getPrimaryType(), species.getLabels(), species.getMoves(), List.of(), isWhitelistEmpty)) count++;

            for (FormData form : species.getForms()) {
                if (!GeneratorHelper.FORMS.contains(form.getName().toLowerCase(Locale.ROOT))) continue;
                String formName = name + "_" + this.getFormName(form.getName().toLowerCase(Locale.ROOT)).replaceAll("[ -:;']", "_");

                if (this.addRaidBoss(formName, id, baseId, form.getBaseStats(), form.getPrimaryType(), form.getLabels(), form.getMoves(), form.getAspects(), isWhitelistEmpty)) count++;
            }
        }

        this.registered.clear();
        CobblemonRaidDens.LOGGER.info("Generated {} raid bosses", count);
    }

    private String getFormName(String form) {
        return switch (form) {
            case "alola" -> "alolan";
            case "galar" -> "galarian";
            case "hisui" -> "hisuian";
            case "paldea" -> "paldean";
            default -> form;
        };
    }

    private boolean addRaidBoss(String name, String id, ResourceLocation baseId, Map<Stat, Integer> stats, ElementalType primaryType, Set<String> labels, Learnset moves, List<String> aspects, boolean isWhitelistEmpty) {
        if (this.registered.contains(name)) return false;
        else if (isWhitelistEmpty) {
            if (GeneratorHelper.BLACKLIST.contains(name.toLowerCase(Locale.ROOT))) return false;
            else if (GeneratorHelper.LABELS.stream().anyMatch(labels::contains)) return false;
        }
        else if (!GeneratorHelper.WHITELIST.contains(name.toLowerCase(Locale.ROOT))) return false;

        int bst = stats.values().stream().reduce(Integer::sum).orElse(0);

        RaidType type = RaidType.fromType(primaryType);
        RaidTier tier;
        if (labels.contains("legendary") || labels.contains("mythical") || name.contains("_mega") || name.endsWith("_primal") || name.endsWith("_gmax")) tier = RaidTier.TIER_SEVEN;
        else if (labels.contains("ultra_beast") || labels.contains("paradox")) tier = RaidTier.TIER_SIX;
        else if (bst >= CobblemonRaidDens.GENERATOR_CONFIG.tier_five_bst_threshold) tier = RaidTier.TIER_FIVE;
        else if (bst >= CobblemonRaidDens.GENERATOR_CONFIG.tier_four_bst_threshold) tier = RaidTier.TIER_FOUR;
        else if (bst >= CobblemonRaidDens.GENERATOR_CONFIG.tier_three_bst_threshold) tier = RaidTier.TIER_THREE;
        else if (bst >= CobblemonRaidDens.GENERATOR_CONFIG.tier_two_bst_threshold) tier = RaidTier.TIER_TWO;
        else if (bst >= CobblemonRaidDens.GENERATOR_CONFIG.tier_one_bst_threshold) tier = RaidTier.TIER_ONE;
        else return false;

        int level = CobblemonRaidDens.TIER_CONFIG.get(tier).bossLevel();
        int moveCount = (int) moves.getLevelUpMovesUpTo(level).stream()
            .filter(move -> move.getDamageCategory() != DamageCategories.INSTANCE.getSTATUS())
            .count();
        if (moveCount == 0) return false;



        RaidBoss boss = new RaidBoss();
        boss.setReward(PokemonProperties.Companion.parse(id));
        if (boss.getReward().getSpecies() == null) return false;
        boss.getReward().setCustomProperties(this.parseProperties(aspects));
        boss.setType(type);
        boss.setTier(tier);
        boss.setId(ResourceLocation.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, name));
        boss.applyDefaults();
        CustomRaidRegistries.RAID_REGISTRY.addTags(baseId, Set.of(boss.getId()));
        CustomRaidRegistries.RAID_REGISTRY.register(boss);

        CobblemonRaidDens.LOGGER.info("Generated {}", boss.getId());
        return true;
    }

    private List<CustomPokemonProperty> parseProperties(List<String> aspects) {
        List<CustomPokemonProperty> result = new ArrayList<>();
        List<Map.Entry<String, String>> keyPairs = new ArrayList<>();

        for (String aspect : aspects) {
            int index = aspect.indexOf("=");
            String key = index >= 0 ? aspect.substring(0, index).toLowerCase(Locale.ROOT) : aspect.toLowerCase(Locale.ROOT);
            String value = index >= 0 ? aspect.substring(index + "=".length()) : null;
            keyPairs.add(new AbstractMap.SimpleEntry<>(key, value));
        }

        for (CustomPokemonPropertyType<?> property : CustomPokemonProperty.Companion.getProperties()) {
            List<Map.Entry<String, String>> matched = keyPairs.stream()
                .filter(pair -> StreamSupport.stream(property.getKeys().spliterator(), false).anyMatch(pair.getKey()::equals)).toList();

            if (!matched.isEmpty()) {
                for (Map.Entry<String, String> pair : matched) {
                    CustomPokemonProperty parsed = property.fromString(pair.getValue());
                    keyPairs.remove(pair);
                    if (parsed != null) result.add(parsed);
                }
            }
            else if (!property.getNeedsKey()) {
                for (Map.Entry<String, String> pair : keyPairs) {
                    CustomPokemonProperty parsed = property.fromString(pair.getValue());
                    if (parsed == null) continue;
                    result.add(parsed);
                    keyPairs.remove(pair);
                    break;
                }
            }
        }

        return result;
    }

    public void registerRaids() {
        List<ResourceLocation> registry = new ArrayList<>(CustomRaidRegistries.RAID_REGISTRY.getAll());
        this.additions.sort(Comparator.comparingInt(RaidBossAdditions::priority).reversed());
        this.additions.forEach(additions -> {
            if (additions.replace() || additions.forceApply()) additions.apply(CustomRaidRegistries.RAID_REGISTRY.getAll());
            else additions.apply(registry);
        });

        CustomRaidRegistries.RAID_REGISTRY.registerAll();
        CustomRaidRegistries.RAID_REGISTRY.clearReverseLookup();

        this.additions.clear();
    }
}
