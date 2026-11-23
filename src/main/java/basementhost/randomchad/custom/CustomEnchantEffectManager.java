package basementhost.randomchad.custom;

import basementhost.randomchad.EnchantStackPlugin;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.EntityType;
import org.bukkit.event.entity.EntityDamageEvent;

import java.io.File;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class CustomEnchantEffectManager {

    private static final String HOT_FLOOR_CONFIG_NAME = "HOT_FLOOR";

    private final EnchantStackPlugin plugin;
    private final File folder;

    private MendingEffect mending = MendingEffect.disabled();
    private DamageBonusEffect sharpness = DamageBonusEffect.disabledSharpness();
    private DamageBonusEffect baneOfArthropods = DamageBonusEffect.disabledTargeted();
    private DamageBonusEffect smite = DamageBonusEffect.disabledTargeted();
    private ProtectionEffect protection = ProtectionEffect.disabled();
    private SpecialProtectionEffect blastProtection = SpecialProtectionEffect.disabled("blast_protection");
    private SpecialProtectionEffect fireProtection = SpecialProtectionEffect.disabled("fire_protection");
    private SpecialProtectionEffect projectileProtection = SpecialProtectionEffect.disabled("projectile_protection");
    private SpecialProtectionEffect featherFalling = SpecialProtectionEffect.disabled("feather_falling");
    private PowerEffect power = PowerEffect.disabled();
    private UnbreakingEffect unbreaking = UnbreakingEffect.disabled();
    private ThornsEffect thorns = ThornsEffect.disabled();

    public CustomEnchantEffectManager(EnchantStackPlugin plugin) {
        this.plugin = plugin;
        this.folder = new File(plugin.getDataFolder(), "customenchanteffect");
    }

    public void saveBundledDefaults() {
        saveResourceIfMissing("customenchanteffect/mending.yml");
        saveResourceIfMissing("customenchanteffect/sharpness.yml");
        saveResourceIfMissing("customenchanteffect/bane_of_arthropods.yml");
        saveResourceIfMissing("customenchanteffect/smite.yml");
        saveResourceIfMissing("customenchanteffect/protection.yml");
        saveResourceIfMissing("customenchanteffect/blast_protection.yml");
        saveResourceIfMissing("customenchanteffect/fire_protection.yml");
        saveResourceIfMissing("customenchanteffect/projectile_protection.yml");
        saveResourceIfMissing("customenchanteffect/feather_falling.yml");
        saveResourceIfMissing("customenchanteffect/power.yml");
        saveResourceIfMissing("customenchanteffect/unbreaking.yml");
        saveResourceIfMissing("customenchanteffect/thorns.yml");
    }

    public void reload() {
        this.mending = loadMending(new File(folder, "mending.yml"));
        this.sharpness = loadDamageBonus(new File(folder, "sharpness.yml"), DamageBonusDefaults.sharpness());
        this.baneOfArthropods = loadDamageBonus(new File(folder, "bane_of_arthropods.yml"), DamageBonusDefaults.baneOfArthropods());
        this.smite = loadDamageBonus(new File(folder, "smite.yml"), DamageBonusDefaults.smite());
        this.protection = loadProtection(new File(folder, "protection.yml"));
        this.blastProtection = loadSpecialProtection(new File(folder, "blast_protection.yml"), SpecialProtectionDefaults.blast());
        this.fireProtection = loadSpecialProtection(new File(folder, "fire_protection.yml"), SpecialProtectionDefaults.fire());
        this.projectileProtection = loadSpecialProtection(new File(folder, "projectile_protection.yml"), SpecialProtectionDefaults.projectile());
        this.featherFalling = loadSpecialProtection(new File(folder, "feather_falling.yml"), SpecialProtectionDefaults.featherFalling());
        this.power = loadPower(new File(folder, "power.yml"));
        this.unbreaking = loadUnbreaking(new File(folder, "unbreaking.yml"));
        this.thorns = loadThorns(new File(folder, "thorns.yml"));

        plugin.getLogger().info("Loaded custom enchant effect config:"
                + " mending=" + mending.enabled()
                + ", sharpness=" + sharpness.enabled()
                + ", bane_of_arthropods=" + baneOfArthropods.enabled()
                + ", smite=" + smite.enabled()
                + ", protection=" + protection.enabled()
                + ", blast_protection=" + blastProtection.enabled()
                + ", fire_protection=" + fireProtection.enabled()
                + ", projectile_protection=" + projectileProtection.enabled()
                + ", feather_falling=" + featherFalling.enabled()
                + ", power=" + power.enabled()
                + ", unbreaking=" + unbreaking.enabled()
                + ", thorns=" + thorns.enabled());
    }

    public MendingEffect mending() {
        return mending;
    }

    public DamageBonusEffect sharpness() {
        return sharpness;
    }

    public DamageBonusEffect baneOfArthropods() {
        return baneOfArthropods;
    }

    public DamageBonusEffect smite() {
        return smite;
    }

    public ProtectionEffect protection() {
        return protection;
    }

    public SpecialProtectionEffect blastProtection() {
        return blastProtection;
    }

    public SpecialProtectionEffect fireProtection() {
        return fireProtection;
    }

    public SpecialProtectionEffect projectileProtection() {
        return projectileProtection;
    }

    public SpecialProtectionEffect featherFalling() {
        return featherFalling;
    }

    public PowerEffect power() {
        return power;
    }

    public UnbreakingEffect unbreaking() {
        return unbreaking;
    }

    public ThornsEffect thorns() {
        return thorns;
    }

    private void saveResourceIfMissing(String resourcePath) {
        File target = new File(plugin.getDataFolder(), resourcePath);
        if (!target.exists()) {
            plugin.saveResource(resourcePath, false);
        }
    }

    private MendingEffect loadMending(File file) {
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);
        boolean enabled = config.getBoolean("enabled", false);

        Map<Integer, Double> requiredExperienceByLevel = new HashMap<>();
        ConfigurationSection levels = config.getConfigurationSection("levels");
        if (levels != null) {
            for (String rawLevel : levels.getKeys(false)) {
                int level;
                try {
                    level = Integer.parseInt(rawLevel);
                } catch (NumberFormatException ignored) {
                    plugin.getLogger().warning("Invalid mending level in customenchanteffect/mending.yml: " + rawLevel);
                    continue;
                }

                if (level < 1) {
                    continue;
                }

                double required = readFractionOrDouble(levels, rawLevel, 1.0D);
                if (required > 0.0D && !Double.isNaN(required) && !Double.isInfinite(required)) {
                    requiredExperienceByLevel.put(level, required);
                }
            }
        }

        double fallbackNumerator = Math.max(0.0D, config.getDouble("fallback-formula.numerator", 5.0D));
        double fallbackOffset = config.getDouble("fallback-formula.level-offset", 0.0D);
        double minRequired = Math.max(0.0001D, config.getDouble("minimum-required-experience", 0.0001D));
        boolean cancelVanillaMending = config.getBoolean("cancel-vanilla-mending", true);
        boolean storePartialProgress = config.getBoolean("store-partial-progress", true);
        String targetSelection = normalizeMode(config.getString("target-selection", "most-damaged-first"));

        return new MendingEffect(
                enabled,
                requiredExperienceByLevel,
                fallbackNumerator,
                fallbackOffset,
                minRequired,
                cancelVanillaMending,
                storePartialProgress,
                targetSelection
        );
    }

    private DamageBonusEffect loadDamageBonus(File file, DamageBonusDefaults defaults) {
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);
        boolean enabled = config.getBoolean("enabled", false);

        ConfigurationSection formula = config.getConfigurationSection("formula");
        String mode = formula == null ? defaults.mode() : formula.getString("mode", defaults.mode());
        double baseDamage = formula == null ? defaults.baseDamage() : formula.getDouble("base-damage", defaults.baseDamage());
        double damagePerLevelAfterFirst = formula == null ? defaults.damagePerLevelAfterFirst() : formula.getDouble("damage-per-level-after-first", defaults.damagePerLevelAfterFirst());
        double damagePerLevel = formula == null ? defaults.damagePerLevel() : formula.getDouble("damage-per-level", defaults.damagePerLevel());
        boolean subtractVanilla = config.getBoolean("subtract-vanilla-bonus", true);

        ConfigurationSection vanillaFormula = config.getConfigurationSection("vanilla-formula");
        String vanillaMode = vanillaFormula == null ? defaults.vanillaMode() : vanillaFormula.getString("mode", defaults.vanillaMode());
        double vanillaBaseDamage = vanillaFormula == null ? defaults.vanillaBaseDamage() : vanillaFormula.getDouble("base-damage", defaults.vanillaBaseDamage());
        double vanillaDamagePerLevelAfterFirst = vanillaFormula == null ? defaults.vanillaDamagePerLevelAfterFirst() : vanillaFormula.getDouble("damage-per-level-after-first", defaults.vanillaDamagePerLevelAfterFirst());
        double vanillaDamagePerLevel = vanillaFormula == null ? defaults.vanillaDamagePerLevel() : vanillaFormula.getDouble("damage-per-level", defaults.vanillaDamagePerLevel());

        Map<Integer, Double> perLevel = new HashMap<>();
        ConfigurationSection perLevelSection = config.getConfigurationSection("per-level-damage");
        if (perLevelSection != null) {
            for (String rawLevel : perLevelSection.getKeys(false)) {
                int level;
                try {
                    level = Integer.parseInt(rawLevel);
                } catch (NumberFormatException ignored) {
                    plugin.getLogger().warning("Invalid damage enchant level in " + file.getName() + ": " + rawLevel);
                    continue;
                }

                if (level >= 1) {
                    perLevel.put(level, perLevelSection.getDouble(rawLevel, 0.0D));
                }
            }
        }

        EnumSet<EntityType> targets = EnumSet.noneOf(EntityType.class);
        for (String rawType : config.getStringList("target-entity-types")) {
            try {
                targets.add(EntityType.valueOf(rawType.trim().toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException exception) {
                plugin.getLogger().warning("Invalid target entity type in customenchanteffect/" + file.getName() + ": " + rawType);
            }
        }
        if (targets.isEmpty()) {
            targets.addAll(defaults.targetEntityTypes());
        }

        return new DamageBonusEffect(
                enabled,
                normalizeMode(mode),
                baseDamage,
                damagePerLevelAfterFirst,
                damagePerLevel,
                subtractVanilla,
                perLevel,
                normalizeMode(vanillaMode),
                vanillaBaseDamage,
                vanillaDamagePerLevelAfterFirst,
                vanillaDamagePerLevel,
                defaults.requiresTarget(),
                targets
        );
    }

    private ProtectionEffect loadProtection(File file) {
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);
        boolean enabled = config.getBoolean("enabled", false);
        double percentPerLevel = clamp01(config.getDouble("percent-per-level", 0.04D));
        int vanillaCapLevels = Math.max(1, config.getInt("vanilla-cap-levels", 20));
        double vanillaCapPercent = clamp01(config.getDouble("vanilla-cap-percent", 0.80D));
        double maxPercent = clamp01(config.getDouble("max-percent", 0.95D));

        boolean beyondEnabled = config.getBoolean("beyond-cap.enabled", true);
        String beyondMode = normalizeMode(config.getString("beyond-cap.mode", "level-over-level-plus-constant"));
        double denominatorExtra = Math.max(0.0001D, config.getDouble("beyond-cap.denominator-extra", 5.0D));

        Set<String> ignoredCauses = loadDamageCauseNames(file, config.getStringList("ignored-damage-causes"));

        return new ProtectionEffect(
                enabled,
                percentPerLevel,
                vanillaCapLevels,
                vanillaCapPercent,
                maxPercent,
                beyondEnabled,
                beyondMode,
                denominatorExtra,
                ignoredCauses
        );
    }

    private SpecialProtectionEffect loadSpecialProtection(File file, SpecialProtectionDefaults defaults) {
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);
        boolean enabled = config.getBoolean("enabled", false);
        double levelWeight = Math.max(0.0D, config.getDouble("level-weight", defaults.levelWeight()));
        boolean usesSharedProtectionFormula = config.getBoolean("use-shared-protection-formula", true);

        Set<String> causes = loadDamageCauseNames(file, config.getStringList("damage-causes"));
        if (causes.isEmpty()) {
            causes = defaults.damageCauses();
        }

        return new SpecialProtectionEffect(enabled, defaults.enchantmentKey(), levelWeight, usesSharedProtectionFormula, causes);
    }

    private Set<String> loadDamageCauseNames(File file, List<String> rawCauses) {
        Set<String> causes = new HashSet<>();
        for (String rawCause : rawCauses) {
            String name = rawCause.trim().toUpperCase(Locale.ROOT);
            // Keep accepting HOT_FLOOR even if Paper removes the old DamageCause constant.
            if (HOT_FLOOR_CONFIG_NAME.equals(name)) {
                causes.add(name);
                continue;
            }

            try {
                causes.add(EntityDamageEvent.DamageCause.valueOf(name).name());
            } catch (IllegalArgumentException exception) {
                plugin.getLogger().warning("Invalid damage cause in customenchanteffect/" + file.getName() + ": " + rawCause);
            }
        }
        return Set.copyOf(causes);
    }

    private static boolean matchesDamageCause(Set<String> causes, EntityDamageEvent event) {
        // Paper reports magma block damage as CONTACT since 26.2. The specific damage type
        // distinguishes it from other contact damage such as a cactus.
        return causes.contains(event.getCause().name())
                || (causes.contains(HOT_FLOOR_CONFIG_NAME)
                        && DamageType.HOT_FLOOR.equals(event.getDamageSource().getDamageType()));
    }


    private PowerEffect loadPower(File file) {
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);
        boolean enabled = config.getBoolean("enabled", false);
        boolean subtractVanilla = config.getBoolean("subtract-vanilla-bonus", true);
        boolean roundFinalDamageUpToHalfHeart = config.getBoolean("round-final-damage-up-to-half-heart", false);

        ConfigurationSection formula = config.getConfigurationSection("formula");
        String mode = formula == null ? "percent-level-plus-one" : formula.getString("mode", "percent-level-plus-one");
        double percentPerLevelPlusOne = formula == null ? 0.25D : formula.getDouble("percent-per-level-plus-one", 0.25D);
        double baseMultiplier = formula == null ? 1.0D : formula.getDouble("base-multiplier", 1.0D);
        double multiplierPerLevel = formula == null ? 0.25D : formula.getDouble("multiplier-per-level", 0.25D);
        double flatDamagePerLevel = formula == null ? 0.0D : formula.getDouble("flat-damage-per-level", 0.0D);

        ConfigurationSection vanillaFormula = config.getConfigurationSection("vanilla-formula");
        String vanillaMode = vanillaFormula == null ? "percent-level-plus-one" : vanillaFormula.getString("mode", "percent-level-plus-one");
        double vanillaPercentPerLevelPlusOne = vanillaFormula == null ? 0.25D : vanillaFormula.getDouble("percent-per-level-plus-one", 0.25D);
        double vanillaBaseMultiplier = vanillaFormula == null ? 1.0D : vanillaFormula.getDouble("base-multiplier", 1.0D);
        double vanillaMultiplierPerLevel = vanillaFormula == null ? 0.25D : vanillaFormula.getDouble("multiplier-per-level", 0.25D);
        double vanillaFlatDamagePerLevel = vanillaFormula == null ? 0.0D : vanillaFormula.getDouble("flat-damage-per-level", 0.0D);

        return new PowerEffect(
                enabled,
                subtractVanilla,
                roundFinalDamageUpToHalfHeart,
                normalizeMode(mode),
                percentPerLevelPlusOne,
                baseMultiplier,
                multiplierPerLevel,
                flatDamagePerLevel,
                normalizeMode(vanillaMode),
                vanillaPercentPerLevelPlusOne,
                vanillaBaseMultiplier,
                vanillaMultiplierPerLevel,
                vanillaFlatDamagePerLevel
        );
    }

    private UnbreakingEffect loadUnbreaking(File file) {
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);
        boolean enabled = config.getBoolean("enabled", false);
        boolean adjustVanillaPassedDamageOnly = config.getBoolean("adjust-vanilla-passed-damage-only", true);

        ChanceFormula toolFormula = loadChanceFormula(config.getConfigurationSection("tools.reduce-chance"), ChanceFormula.vanillaTool());
        ChanceFormula armorFormula = loadChanceFormula(config.getConfigurationSection("armor.reduce-chance"), ChanceFormula.vanillaArmor());
        ChanceFormula vanillaToolFormula = loadChanceFormula(config.getConfigurationSection("vanilla.tools.reduce-chance"), ChanceFormula.vanillaTool());
        ChanceFormula vanillaArmorFormula = loadChanceFormula(config.getConfigurationSection("vanilla.armor.reduce-chance"), ChanceFormula.vanillaArmor());

        return new UnbreakingEffect(enabled, adjustVanillaPassedDamageOnly, toolFormula, armorFormula, vanillaToolFormula, vanillaArmorFormula);
    }

    private ChanceFormula loadChanceFormula(ConfigurationSection section, ChanceFormula defaults) {
        if (section == null) {
            return defaults;
        }

        Map<Integer, Double> perLevel = new HashMap<>();
        ConfigurationSection perLevelSection = section.getConfigurationSection("per-level");
        if (perLevelSection != null) {
            for (String rawLevel : perLevelSection.getKeys(false)) {
                try {
                    int level = Integer.parseInt(rawLevel);
                    if (level >= 1) {
                        perLevel.put(level, clamp01(perLevelSection.getDouble(rawLevel, 0.0D)));
                    }
                } catch (NumberFormatException exception) {
                    plugin.getLogger().warning("Invalid Unbreaking per-level key: " + rawLevel);
                }
            }
        }

        return new ChanceFormula(
                normalizeMode(section.getString("mode", defaults.mode())),
                clamp01(section.getDouble("chance", defaults.chance())),
                section.getDouble("base", defaults.base()),
                section.getDouble("extra", defaults.extra()),
                section.getDouble("level-offset", defaults.levelOffset()),
                perLevel
        );
    }

    private ThornsEffect loadThorns(File file) {
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);
        boolean enabled = config.getBoolean("enabled", false);
        boolean suppressVanillaThorns = config.getBoolean("suppress-vanilla-thorns", true);
        boolean affectProjectileShooter = config.getBoolean("affect-projectile-shooter", true);
        boolean knockbackEnabled = config.getBoolean("knockback.enabled", true);
        double knockbackStrength = Math.max(0.0D, config.getDouble("knockback.strength", 0.4D));
        double maxTotalDamage = Math.max(0.0D, config.getDouble("damage.max-total-damage", 4.0D));

        ChanceFormula chanceFormula = loadChanceFormula(config.getConfigurationSection("chance"), new ChanceFormula("per-level", 0.0D, 0.0D, 0.15D, 0.0D, Map.of()));

        ConfigurationSection damage = config.getConfigurationSection("damage");
        String damageMode = damage == null ? "random-range" : normalizeMode(damage.getString("mode", "random-range"));
        double minDamage = damage == null ? 1.0D : Math.max(0.0D, damage.getDouble("min", 1.0D));
        double maxDamage = damage == null ? 4.0D : Math.max(0.0D, damage.getDouble("max", 4.0D));
        double damagePerLevel = damage == null ? 1.0D : Math.max(0.0D, damage.getDouble("damage-per-level", 1.0D));
        double flatDamage = damage == null ? 2.0D : Math.max(0.0D, damage.getDouble("flat", 2.0D));

        return new ThornsEffect(
                enabled,
                suppressVanillaThorns,
                affectProjectileShooter,
                chanceFormula,
                damageMode,
                minDamage,
                maxDamage,
                damagePerLevel,
                flatDamage,
                maxTotalDamage,
                knockbackEnabled,
                knockbackStrength
        );
    }

    private double readFractionOrDouble(ConfigurationSection section, String path, double fallback) {
        String raw = section.getString(path, null);
        if (raw != null && raw.contains("/")) {
            String[] parts = raw.split("/", 2);
            try {
                double numerator = Double.parseDouble(parts[0].trim());
                double denominator = Double.parseDouble(parts[1].trim());
                if (denominator != 0.0D) {
                    return numerator / denominator;
                }
            } catch (NumberFormatException ignored) {
                plugin.getLogger().warning("Invalid fraction value: " + raw);
            }
        }

        return section.getDouble(path, fallback);
    }

    private String normalizeMode(String mode) {
        if (mode == null || mode.isBlank()) {
            return "linear";
        }

        return mode.trim().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    private double clamp01(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return 0.0D;
        }

        return Math.max(0.0D, Math.min(1.0D, value));
    }

    public record MendingEffect(
            boolean enabled,
            Map<Integer, Double> requiredExperienceByLevel,
            double fallbackNumerator,
            double fallbackLevelOffset,
            double minimumRequiredExperience,
            boolean cancelVanillaMending,
            boolean storePartialProgress,
            String targetSelection
    ) {
        public static MendingEffect disabled() {
            return new MendingEffect(false, Map.of(), 5.0D, 0.0D, 0.0001D, true, true, "most-damaged-first");
        }

        public double requiredExperiencePerDurability(int level) {
            int safeLevel = Math.max(1, level);
            Double configured = requiredExperienceByLevel.get(safeLevel);
            if (configured != null && configured > 0.0D) {
                return Math.max(minimumRequiredExperience, configured);
            }

            double denominator = Math.max(0.0001D, safeLevel + fallbackLevelOffset);
            return Math.max(minimumRequiredExperience, fallbackNumerator / denominator);
        }
    }

    public record DamageBonusEffect(
            boolean enabled,
            String mode,
            double baseDamage,
            double damagePerLevelAfterFirst,
            double damagePerLevel,
            boolean subtractVanillaBonus,
            Map<Integer, Double> perLevelDamage,
            String vanillaMode,
            double vanillaBaseDamage,
            double vanillaDamagePerLevelAfterFirst,
            double vanillaDamagePerLevel,
            boolean requiresTarget,
            Set<EntityType> targetEntityTypes
    ) {
        public static DamageBonusEffect disabledSharpness() {
            return new DamageBonusEffect(false, "linear", 1.0D, 0.5D, 0.75D, true, Map.of(), "linear", 1.0D, 0.5D, 0.0D, false, Set.of());
        }

        public static DamageBonusEffect disabledTargeted() {
            return new DamageBonusEffect(false, "per-level", 0.0D, 0.0D, 2.5D, true, Map.of(), "per-level", 0.0D, 0.0D, 2.5D, true, Set.of());
        }

        public boolean appliesTo(EntityType type) {
            return !requiresTarget || targetEntityTypes.contains(type);
        }

        public double customBonus(int level) {
            return calculateBonus(mode, baseDamage, damagePerLevelAfterFirst, damagePerLevel, perLevelDamage, level);
        }

        public double vanillaBonus(int level) {
            return calculateBonus(vanillaMode, vanillaBaseDamage, vanillaDamagePerLevelAfterFirst, vanillaDamagePerLevel, Map.of(), level);
        }

        private double calculateBonus(
                String mode,
                double baseDamage,
                double damagePerLevelAfterFirst,
                double damagePerLevel,
                Map<Integer, Double> perLevelDamage,
                int level
        ) {
            int safeLevel = Math.max(1, level);
            Double configured = perLevelDamage.get(safeLevel);
            if (configured != null) {
                return Math.max(0.0D, configured);
            }

            return switch (mode) {
                case "per-level", "flat-per-level" -> Math.max(0.0D, damagePerLevel * safeLevel);
                case "vanilla", "vanilla-sharpness" -> 0.5D * safeLevel + 0.5D;
                default -> Math.max(0.0D, baseDamage + Math.max(0, safeLevel - 1) * damagePerLevelAfterFirst);
            };
        }
    }

    public record ProtectionEffect(
            boolean enabled,
            double percentPerLevel,
            int vanillaCapLevels,
            double vanillaCapPercent,
            double maxPercent,
            boolean beyondCapEnabled,
            String beyondCapMode,
            double denominatorExtra,
            Set<String> ignoredCauses
    ) {
        public static ProtectionEffect disabled() {
            return new ProtectionEffect(false, 0.04D, 20, 0.80D, 0.95D, true, "level-over-level-plus-constant", 5.0D, Set.of());
        }

        public boolean ignores(EntityDamageEvent event) {
            return matchesDamageCause(ignoredCauses, event);
        }

        public double vanillaReduction(double effectiveProtectionLevel) {
            return Math.max(0.0D, Math.min(0.80D, effectiveProtectionLevel * 0.04D));
        }

        public double customReduction(double effectiveProtectionLevel) {
            double safeLevel = Math.max(0.0D, effectiveProtectionLevel);
            if (safeLevel <= 0.0D) {
                return 0.0D;
            }

            double vanillaStyle = Math.min(vanillaCapPercent, safeLevel * percentPerLevel);
            if (!beyondCapEnabled || safeLevel <= vanillaCapLevels) {
                return Math.min(maxPercent, vanillaStyle);
            }

            double beyond = switch (beyondCapMode) {
                case "level-over-level-plus-constant", "level-fraction-softcap" -> safeLevel / (safeLevel + denominatorExtra);
                default -> vanillaStyle;
            };

            return Math.min(maxPercent, Math.max(vanillaStyle, beyond));
        }
    }

    public record SpecialProtectionEffect(
            boolean enabled,
            String enchantmentKey,
            double levelWeight,
            boolean useSharedProtectionFormula,
            Set<String> damageCauses
    ) {
        public static SpecialProtectionEffect disabled(String enchantmentKey) {
            return new SpecialProtectionEffect(false, enchantmentKey, 2.0D, true, Set.of());
        }

        public boolean appliesTo(EntityDamageEvent event) {
            return enabled && useSharedProtectionFormula && matchesDamageCause(damageCauses, event);
        }
    }



    public record PowerEffect(
            boolean enabled,
            boolean subtractVanillaBonus,
            boolean roundFinalDamageUpToHalfHeart,
            String mode,
            double percentPerLevelPlusOne,
            double baseMultiplier,
            double multiplierPerLevel,
            double flatDamagePerLevel,
            String vanillaMode,
            double vanillaPercentPerLevelPlusOne,
            double vanillaBaseMultiplier,
            double vanillaMultiplierPerLevel,
            double vanillaFlatDamagePerLevel
    ) {
        public static PowerEffect disabled() {
            return new PowerEffect(false, true, false, "percent-level-plus-one", 0.25D, 1.0D, 0.25D, 0.0D, "percent-level-plus-one", 0.25D, 1.0D, 0.25D, 0.0D);
        }

        public double customMultiplier(int level) {
            return multiplier(mode, percentPerLevelPlusOne, baseMultiplier, multiplierPerLevel, level);
        }

        public double vanillaMultiplier(int level) {
            return multiplier(vanillaMode, vanillaPercentPerLevelPlusOne, vanillaBaseMultiplier, vanillaMultiplierPerLevel, level);
        }

        public double customFlatBonus(int level) {
            return flatBonus(mode, flatDamagePerLevel, level);
        }

        public double vanillaFlatBonus(int level) {
            return flatBonus(vanillaMode, vanillaFlatDamagePerLevel, level);
        }

        private double multiplier(String mode, double percentPerLevelPlusOne, double baseMultiplier, double multiplierPerLevel, int level) {
            int safeLevel = Math.max(1, level);
            return switch (mode) {
                case "linear-multiplier" -> Math.max(0.0D, baseMultiplier + multiplierPerLevel * safeLevel);
                case "flat-damage", "flat-per-level" -> 1.0D;
                default -> Math.max(0.0D, 1.0D + percentPerLevelPlusOne * (safeLevel + 1));
            };
        }

        private double flatBonus(String mode, double flatDamagePerLevel, int level) {
            int safeLevel = Math.max(1, level);
            return switch (mode) {
                case "flat-damage", "flat-per-level" -> Math.max(0.0D, flatDamagePerLevel * safeLevel);
                default -> 0.0D;
            };
        }
    }

    public record ChanceFormula(
            String mode,
            double chance,
            double base,
            double extra,
            double levelOffset,
            Map<Integer, Double> perLevel
    ) {
        public static ChanceFormula vanillaTool() {
            return new ChanceFormula("reciprocal", 0.0D, 0.0D, 1.0D, 1.0D, Map.of());
        }

        public static ChanceFormula vanillaArmor() {
            return new ChanceFormula("base-plus-extra-over-level", 0.0D, 0.60D, 0.40D, 1.0D, Map.of());
        }

        public double chance(int level) {
            int safeLevel = Math.max(1, level);
            Double configured = perLevel.get(safeLevel);
            if (configured != null) {
                return Math.max(0.0D, Math.min(1.0D, configured));
            }

            double denominator = Math.max(0.0001D, safeLevel + levelOffset);
            double value = switch (mode) {
                case "fixed" -> chance;
                case "per-level" -> extra * safeLevel + base;
                case "base-plus-extra-over-level" -> base + extra / denominator;
                default -> extra / denominator + base;
            };

            return Math.max(0.0D, Math.min(1.0D, value));
        }
    }

    public record UnbreakingEffect(
            boolean enabled,
            boolean adjustVanillaPassedDamageOnly,
            ChanceFormula toolReduceChance,
            ChanceFormula armorReduceChance,
            ChanceFormula vanillaToolReduceChance,
            ChanceFormula vanillaArmorReduceChance
    ) {
        public static UnbreakingEffect disabled() {
            return new UnbreakingEffect(false, true, ChanceFormula.vanillaTool(), ChanceFormula.vanillaArmor(), ChanceFormula.vanillaTool(), ChanceFormula.vanillaArmor());
        }

        public double customReduceChance(int level, boolean armor) {
            return armor ? armorReduceChance.chance(level) : toolReduceChance.chance(level);
        }

        public double vanillaReduceChance(int level, boolean armor) {
            return armor ? vanillaArmorReduceChance.chance(level) : vanillaToolReduceChance.chance(level);
        }
    }

    public record ThornsEffect(
            boolean enabled,
            boolean suppressVanillaThorns,
            boolean affectProjectileShooter,
            ChanceFormula chanceFormula,
            String damageMode,
            double minDamage,
            double maxDamage,
            double damagePerLevel,
            double flatDamage,
            double maxTotalDamage,
            boolean knockbackEnabled,
            double knockbackStrength
    ) {
        public static ThornsEffect disabled() {
            return new ThornsEffect(false, true, true, new ChanceFormula("per-level", 0.0D, 0.0D, 0.15D, 0.0D, Map.of()), "random-range", 1.0D, 4.0D, 1.0D, 2.0D, 4.0D, true, 0.4D);
        }

        public double procChance(int level) {
            return chanceFormula.chance(level);
        }

        public double damage(int level, java.util.random.RandomGenerator random) {
            int safeLevel = Math.max(1, level);
            double value = switch (damageMode) {
                case "per-level" -> damagePerLevel * safeLevel;
                case "flat" -> flatDamage;
                default -> {
                    double min = Math.min(minDamage, maxDamage);
                    double max = Math.max(minDamage, maxDamage);
                    yield min + random.nextDouble() * Math.max(0.0D, max - min);
                }
            };
            return Math.max(0.0D, value);
        }
    }

    private record DamageBonusDefaults(
            String mode,
            double baseDamage,
            double damagePerLevelAfterFirst,
            double damagePerLevel,
            String vanillaMode,
            double vanillaBaseDamage,
            double vanillaDamagePerLevelAfterFirst,
            double vanillaDamagePerLevel,
            boolean requiresTarget,
            Set<EntityType> targetEntityTypes
    ) {
        private static DamageBonusDefaults sharpness() {
            return new DamageBonusDefaults("linear", 2.0D, 1.0D, 0.75D, "vanilla-sharpness", 1.0D, 0.5D, 0.0D, false, Set.of());
        }

        private static DamageBonusDefaults baneOfArthropods() {
            return new DamageBonusDefaults("per-level", 0.0D, 0.0D, 2.5D, "per-level", 0.0D, 0.0D, 2.5D, true, Set.of(
                    EntityType.SPIDER,
                    EntityType.CAVE_SPIDER,
                    EntityType.BEE,
                    EntityType.SILVERFISH,
                    EntityType.ENDERMITE
            ));
        }

        private static DamageBonusDefaults smite() {
            return new DamageBonusDefaults("per-level", 0.0D, 0.0D, 2.5D, "per-level", 0.0D, 0.0D, 2.5D, true, Set.of(
                    EntityType.ZOMBIE,
                    EntityType.ZOMBIE_VILLAGER,
                    EntityType.HUSK,
                    EntityType.DROWNED,
                    EntityType.SKELETON,
                    EntityType.STRAY,
                    EntityType.WITHER_SKELETON,
                    EntityType.SKELETON_HORSE,
                    EntityType.ZOMBIE_HORSE,
                    EntityType.ZOMBIFIED_PIGLIN,
                    EntityType.ZOGLIN,
                    EntityType.PHANTOM,
                    EntityType.WITHER
            ));
        }
    }

    private record SpecialProtectionDefaults(
            String enchantmentKey,
            double levelWeight,
            Set<String> damageCauses
    ) {
        private static SpecialProtectionDefaults blast() {
            return new SpecialProtectionDefaults("blast_protection", 2.0D, Set.of(
                    EntityDamageEvent.DamageCause.BLOCK_EXPLOSION.name(),
                    EntityDamageEvent.DamageCause.ENTITY_EXPLOSION.name()
            ));
        }

        private static SpecialProtectionDefaults fire() {
            return new SpecialProtectionDefaults("fire_protection", 2.0D, Set.of(
                    EntityDamageEvent.DamageCause.FIRE.name(),
                    EntityDamageEvent.DamageCause.FIRE_TICK.name(),
                    EntityDamageEvent.DamageCause.LAVA.name(),
                    HOT_FLOOR_CONFIG_NAME
            ));
        }

        private static SpecialProtectionDefaults projectile() {
            return new SpecialProtectionDefaults("projectile_protection", 2.0D, Set.of(
                    EntityDamageEvent.DamageCause.PROJECTILE.name()
            ));
        }

        private static SpecialProtectionDefaults featherFalling() {
            return new SpecialProtectionDefaults("feather_falling", 2.0D, Set.of(
                    EntityDamageEvent.DamageCause.FALL.name()
            ));
        }
    }
}
