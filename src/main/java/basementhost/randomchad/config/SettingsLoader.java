package basementhost.randomchad.config;

import basementhost.randomchad.model.EnchantmentCostRule;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class SettingsLoader {

    private final JavaPlugin plugin;

    public SettingsLoader(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public EnchantStackSettings load() {
        plugin.reloadConfig();
        ensureBundledEnchantFile();

        FileConfiguration config = plugin.getConfig();
        FileConfiguration enchantConfig = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "enchant.yml"));
        Map<NamespacedKey, EnchantmentCostRule> enchantmentRules = loadEnchantmentRules(enchantConfig);

        EnchantStackSettings settings = new EnchantStackSettings(
                config.getBoolean("enabled", true),
                config.getBoolean("allow-unsafe-items", false),
                config.getString("language", "en_us"),

                Math.max(1, config.getInt("cost.maximum-repair-cost", 1_000_000)),
                Math.max(0, config.getInt("cost.base", 1)),
                config.getBoolean("cost.use-vanilla-cost-when-higher", false),

                Math.max(0, config.getInt("penalty.linear.multiplier", 2)),
                config.getInt("penalty.linear.offset", -1),

                config.getString("experience-payment.mode", "vanilla-levels"),
                config.getBoolean("experience-payment.raw-experience.message.enabled", true),

                config.getBoolean("display.protocol-client-bypass.enabled", true),
                Math.max(1, config.getInt("display.protocol-client-bypass.threshold", 40)),

                config.getBoolean("display.protocol-cost-spoof.enabled", false),
                Math.max(1, config.getInt("display.protocol-cost-spoof.threshold", 40)),
                clamp(config.getInt("display.protocol-cost-spoof.spoofed-repair-cost", 39), 1, 39),

                readDisplayMessageEnabled(config),
                Math.max(1, config.getInt("display.message.threshold", config.getInt("display.actionbar.threshold", 40))),
                config.getString("display.message.mode", "chat"),
                Math.max(0L, config.getLong("display.message.cooldown-millis", 1500L)),

                config.getBoolean("integrations.auraskills.enabled", true),
                config.getBoolean("integrations.auraskills.anvil-discount.enabled", true),
                Math.max(0.0D, config.getDouble("integrations.auraskills.anvil-discount.multiplier", 1.0D)),
                clampDouble(config.getDouble("integrations.auraskills.anvil-discount.max-percent", 90.0D), 0.0D, 100.0D),
                config.getBoolean("integrations.auraskills.anvil-discount.apply-to-level-cost", true),
                config.getBoolean("integrations.auraskills.anvil-discount.apply-to-raw-experience-cost", true),
                config.getString("integrations.auraskills.anvil-discount.rounding", "floor"),
                Math.max(0, config.getInt("integrations.auraskills.anvil-discount.minimum-level-cost", 1)),
                Math.max(0, config.getInt("integrations.auraskills.anvil-discount.minimum-raw-experience-cost", 1)),

                config.getBoolean("debug.enabled", false),
                config.getBoolean("debug.log-skipped-enchantments", false),
                config.getBoolean("debug.notify-player", false),

                enchantmentRules
        );

        plugin.getLogger().info("Loaded " + enchantmentRules.size() + " enchantment rule(s) from enchant.yml.");
        return settings;
    }

    private void ensureBundledEnchantFile() {
        File target = new File(plugin.getDataFolder(), "enchant.yml");
        if (!target.exists()) {
            plugin.saveResource("enchant.yml", false);
        }
    }

    private boolean readDisplayMessageEnabled(FileConfiguration config) {
        if (config.contains("display.message.enabled")) {
            return config.getBoolean("display.message.enabled", true);
        }

        return config.getBoolean("display.actionbar.enabled", true);
    }

    private Map<NamespacedKey, EnchantmentCostRule> loadEnchantmentRules(FileConfiguration enchantConfig) {
        Map<NamespacedKey, EnchantmentCostRule> result = new HashMap<>();

        ConfigurationSection enchantmentsSection = enchantConfig.getConfigurationSection("enchantments");
        if (enchantmentsSection == null) {
            // Also allow users to place enchantment keys at the file root, matching the example format.
            enchantmentsSection = enchantConfig;
        }

        for (String rawKey : enchantmentsSection.getKeys(false)) {
            if (rawKey.equalsIgnoreCase("version") || rawKey.equalsIgnoreCase("notes")) {
                continue;
            }

            ConfigurationSection ruleSection = enchantmentsSection.getConfigurationSection(rawKey);
            if (ruleSection == null) {
                continue;
            }

            NamespacedKey key = parseMinecraftKey(rawKey);
            if (key == null) {
                plugin.getLogger().warning("Invalid enchantment key in enchant.yml: " + rawKey);
                continue;
            }

            Enchantment enchantment = getEnchantment(key);
            if (enchantment == null) {
                plugin.getLogger().warning("Unknown enchantment in enchant.yml: " + rawKey);
                continue;
            }

            Map<Integer, EnchantmentCostRule.LevelCost> levelCosts = new HashMap<>();
            int highestConfiguredLevel = 0;

            for (String childKey : ruleSection.getKeys(false)) {
                int level;
                try {
                    level = Integer.parseInt(childKey);
                } catch (NumberFormatException ignored) {
                    continue;
                }

                if (level < 1) {
                    continue;
                }

                ConfigurationSection levelSection = ruleSection.getConfigurationSection(childKey);
                if (levelSection == null) {
                    plugin.getLogger().warning("Invalid level config for " + rawKey + "." + childKey + " in enchant.yml.");
                    continue;
                }

                int levelCost = Math.max(0, levelSection.getInt("level", 0));
                int experienceCost = Math.max(0, levelSection.getInt("experience", 0));

                levelCosts.put(level, new EnchantmentCostRule.LevelCost(levelCost, experienceCost));
                highestConfiguredLevel = Math.max(highestConfiguredLevel, level);
            }

            if (levelCosts.isEmpty()) {
                plugin.getLogger().warning("No level costs found for " + rawKey + " in enchant.yml.");
                continue;
            }

            int maxLevel = ruleSection.contains("max-level")
                    ? Math.max(1, ruleSection.getInt("max-level", highestConfiguredLevel))
                    : highestConfiguredLevel;

            String use = ruleSection.getString("use", "level");
            if (result.containsKey(key)) {
                plugin.getLogger().warning("Duplicate enchantment rule in enchant.yml for " + key
                        + " while reading section '" + rawKey + "'. The later rule will override the earlier rule.");
            }

            EnchantmentCostRule rule = new EnchantmentCostRule(key, use, maxLevel, levelCosts);
            result.put(key, rule);

            if (plugin.getConfig().getBoolean("debug.enabled", false)) {
                plugin.getLogger().info("[EnchantStack Debug] Loaded enchant rule " + key
                        + " use=" + rule.use()
                        + " max-level=" + rule.maxLevel()
                        + " configured-levels=" + rule.levelCosts().size());
            }
        }

        return result;
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private double clampDouble(double value, double min, double max) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return min;
        }
        return Math.max(min, Math.min(max, value));
    }

    private Enchantment getEnchantment(NamespacedKey key) {
        return RegistryAccess.registryAccess()
                .getRegistry(RegistryKey.ENCHANTMENT)
                .get(key);
    }

    private NamespacedKey parseMinecraftKey(String input) {
        if (input == null) {
            return null;
        }

        String normalized = normalizeEnchantKey(input);

        if (normalized.isBlank()) {
            return null;
        }

        try {
            if (normalized.contains(":")) {
                return NamespacedKey.fromString(normalized);
            }

            return NamespacedKey.minecraft(normalized);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private String normalizeEnchantKey(String input) {
        String normalized = input.trim()
                .toLowerCase(Locale.ROOT)
                .replace(' ', '_')
                .replace('-', '_');

        // User-friendly aliases for names commonly typed differently from Minecraft's keys.
        if (normalized.equals("changeling")) {
            return "channeling";
        }
        if (normalized.equals("curse_of_binding")) {
            return "binding_curse";
        }
        if (normalized.equals("curse_of_vanishing")) {
            return "vanishing_curse";
        }

        return normalized;
    }
}
