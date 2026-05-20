package basementhost.randomchad.config;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.plugin.java.JavaPlugin;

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

        FileConfiguration config = plugin.getConfig();
        Map<NamespacedKey, Integer> maxLevels = loadMaxLevels(config);
        Map<NamespacedKey, Double> enchantmentCostMultipliers = loadEnchantmentCostMultipliers(config);
        Map<NamespacedKey, Double> overVanillaCostMultipliers = loadOverVanillaCostMultipliers(config);

        EnchantStackSettings settings = new EnchantStackSettings(
                config.getBoolean("enabled", true),
                config.getBoolean("allow-unsafe-items", false),
                config.getString("language", "en_us"),

                Math.max(1, config.getInt("cost.maximum-repair-cost", 1_000_000)),
                Math.max(0, config.getInt("cost.base", 1)),
                Math.max(0, config.getInt("cost.per-added-level", 1)),
                Math.max(0, config.getInt("cost.per-applied-enchant", 0)),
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

                config.getBoolean("debug.enabled", false),
                config.getBoolean("debug.log-skipped-enchantments", false),
                config.getBoolean("debug.notify-player", false),

                maxLevels,
                enchantmentCostMultipliers,
                overVanillaCostMultipliers
        );

        plugin.getLogger().info("Loaded " + maxLevels.size() + " enchantment max-level rule(s).");
        plugin.getLogger().info("Loaded " + enchantmentCostMultipliers.size() + " enchantment cost multiplier rule(s).");
        plugin.getLogger().info("Loaded " + overVanillaCostMultipliers.size() + " over-vanilla cost multiplier rule(s).");
        return settings;
    }

    private boolean readDisplayMessageEnabled(FileConfiguration config) {
        if (config.contains("display.message.enabled")) {
            return config.getBoolean("display.message.enabled", true);
        }

        return config.getBoolean("display.actionbar.enabled", true);
    }

    private Map<NamespacedKey, Integer> loadMaxLevels(FileConfiguration config) {
        Map<NamespacedKey, Integer> result = new HashMap<>();

        ConfigurationSection section = config.getConfigurationSection("max-levels");
        if (section == null) {
            plugin.getLogger().warning("No max-levels section found in config.yml.");
            return result;
        }

        for (String rawKey : section.getKeys(false)) {
            NamespacedKey key = parseMinecraftKey(rawKey);
            if (key == null) {
                plugin.getLogger().warning("Invalid enchantment key in max-levels: " + rawKey);
                continue;
            }

            Enchantment enchantment = getEnchantment(key);
            if (enchantment == null) {
                plugin.getLogger().warning("Unknown enchantment in max-levels: " + rawKey);
                continue;
            }

            int maxLevel = section.getInt(rawKey, -1);
            if (maxLevel < 1) {
                plugin.getLogger().warning("Invalid max level for " + rawKey + ": " + maxLevel);
                continue;
            }

            result.put(key, maxLevel);
        }

        return result;
    }

    private Map<NamespacedKey, Double> loadEnchantmentCostMultipliers(FileConfiguration config) {
        return loadMultiplierSection(config, "enchant-cost-multipliers");
    }

    private Map<NamespacedKey, Double> loadOverVanillaCostMultipliers(FileConfiguration config) {
        return loadMultiplierSection(config, "over-vanilla-cost-multipliers");
    }

    private Map<NamespacedKey, Double> loadMultiplierSection(FileConfiguration config, String sectionPath) {
        Map<NamespacedKey, Double> result = new HashMap<>();

        ConfigurationSection section = config.getConfigurationSection(sectionPath);
        if (section == null) {
            return result;
        }

        for (String rawKey : section.getKeys(false)) {
            NamespacedKey key = parseMinecraftKey(rawKey);
            if (key == null) {
                plugin.getLogger().warning("Invalid enchantment key in " + sectionPath + ": " + rawKey);
                continue;
            }

            Enchantment enchantment = getEnchantment(key);
            if (enchantment == null) {
                plugin.getLogger().warning("Unknown enchantment in " + sectionPath + ": " + rawKey);
                continue;
            }

            double multiplier = section.getDouble(rawKey, 1.0D);
            if (Double.isNaN(multiplier) || Double.isInfinite(multiplier) || multiplier < 0.0D) {
                plugin.getLogger().warning("Invalid cost multiplier for " + rawKey + " in " + sectionPath + ": " + multiplier);
                continue;
            }

            result.put(key, multiplier);
        }

        return result;
    }

    private int clamp(int value, int min, int max) {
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

        String normalized = input.trim()
                .toLowerCase(Locale.ROOT)
                .replace(' ', '_');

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
}
