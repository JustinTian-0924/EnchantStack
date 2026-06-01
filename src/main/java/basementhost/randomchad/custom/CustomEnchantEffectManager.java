package basementhost.randomchad.custom;

import basementhost.randomchad.EnchantStackPlugin;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.event.entity.EntityDamageEvent;

import java.io.File;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class CustomEnchantEffectManager {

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

        plugin.getLogger().info("Loaded custom enchant effect config:"
                + " mending=" + mending.enabled()
                + ", sharpness=" + sharpness.enabled()
                + ", bane_of_arthropods=" + baneOfArthropods.enabled()
                + ", smite=" + smite.enabled()
                + ", protection=" + protection.enabled()
                + ", blast_protection=" + blastProtection.enabled()
                + ", fire_protection=" + fireProtection.enabled()
                + ", projectile_protection=" + projectileProtection.enabled()
                + ", feather_falling=" + featherFalling.enabled());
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

        EnumSet<EntityDamageEvent.DamageCause> ignoredCauses = EnumSet.noneOf(EntityDamageEvent.DamageCause.class);
        for (String rawCause : config.getStringList("ignored-damage-causes")) {
            try {
                ignoredCauses.add(EntityDamageEvent.DamageCause.valueOf(rawCause.trim().toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException exception) {
                plugin.getLogger().warning("Invalid damage cause in customenchanteffect/protection.yml: " + rawCause);
            }
        }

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

        EnumSet<EntityDamageEvent.DamageCause> causes = EnumSet.noneOf(EntityDamageEvent.DamageCause.class);
        for (String rawCause : config.getStringList("damage-causes")) {
            try {
                causes.add(EntityDamageEvent.DamageCause.valueOf(rawCause.trim().toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException exception) {
                plugin.getLogger().warning("Invalid damage cause in customenchanteffect/" + file.getName() + ": " + rawCause);
            }
        }
        if (causes.isEmpty()) {
            causes.addAll(defaults.damageCauses());
        }

        return new SpecialProtectionEffect(enabled, defaults.enchantmentKey(), levelWeight, usesSharedProtectionFormula, causes);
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
            EnumSet<EntityDamageEvent.DamageCause> ignoredCauses
    ) {
        public static ProtectionEffect disabled() {
            return new ProtectionEffect(false, 0.04D, 20, 0.80D, 0.95D, true, "level-over-level-plus-constant", 5.0D, EnumSet.noneOf(EntityDamageEvent.DamageCause.class));
        }

        public boolean ignores(EntityDamageEvent.DamageCause cause) {
            return ignoredCauses.contains(cause);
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
            EnumSet<EntityDamageEvent.DamageCause> damageCauses
    ) {
        public static SpecialProtectionEffect disabled(String enchantmentKey) {
            return new SpecialProtectionEffect(false, enchantmentKey, 2.0D, true, EnumSet.noneOf(EntityDamageEvent.DamageCause.class));
        }

        public boolean appliesTo(EntityDamageEvent.DamageCause cause) {
            return enabled && useSharedProtectionFormula && damageCauses.contains(cause);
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
            EnumSet<EntityDamageEvent.DamageCause> damageCauses
    ) {
        private static SpecialProtectionDefaults blast() {
            return new SpecialProtectionDefaults("blast_protection", 2.0D, EnumSet.of(
                    EntityDamageEvent.DamageCause.BLOCK_EXPLOSION,
                    EntityDamageEvent.DamageCause.ENTITY_EXPLOSION
            ));
        }

        private static SpecialProtectionDefaults fire() {
            return new SpecialProtectionDefaults("fire_protection", 2.0D, EnumSet.of(
                    EntityDamageEvent.DamageCause.FIRE,
                    EntityDamageEvent.DamageCause.FIRE_TICK,
                    EntityDamageEvent.DamageCause.LAVA,
                    EntityDamageEvent.DamageCause.HOT_FLOOR
            ));
        }

        private static SpecialProtectionDefaults projectile() {
            return new SpecialProtectionDefaults("projectile_protection", 2.0D, EnumSet.of(
                    EntityDamageEvent.DamageCause.PROJECTILE
            ));
        }

        private static SpecialProtectionDefaults featherFalling() {
            return new SpecialProtectionDefaults("feather_falling", 2.0D, EnumSet.of(
                    EntityDamageEvent.DamageCause.FALL
            ));
        }
    }
}
