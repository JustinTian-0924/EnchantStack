package basementhost.randomchad.language;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.Locale;
import java.util.Map;

public final class LanguageManager {

    private static final String DEFAULT_LANGUAGE = "en_us";

    private final JavaPlugin plugin;
    private FileConfiguration activeLanguage;
    private FileConfiguration fallbackLanguage;
    private String activeLanguageCode = DEFAULT_LANGUAGE;

    public LanguageManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void saveBundledLanguageFiles() {
        saveIfMissing("lang/en_us.yml");
        saveIfMissing("lang/zh_cn.yml");
    }

    public void reload(String requestedLanguageCode) {
        this.fallbackLanguage = loadLanguageFile(DEFAULT_LANGUAGE);

        String normalized = normalizeLanguageCode(requestedLanguageCode);
        File requestedFile = new File(plugin.getDataFolder(), "lang/" + normalized + ".yml");

        if (!requestedFile.exists()) {
            plugin.getLogger().warning("Language file lang/" + normalized + ".yml does not exist. Falling back to en_us.yml.");
            normalized = DEFAULT_LANGUAGE;
        }

        this.activeLanguage = loadLanguageFile(normalized);
        this.activeLanguageCode = normalized;
        plugin.getLogger().info("Loaded language: " + activeLanguageCode);
    }

    public String activeLanguageCode() {
        return activeLanguageCode;
    }

    public String raw(String path) {
        String value = readString(activeLanguage, path);
        if (value != null) {
            return value;
        }

        value = readString(fallbackLanguage, path);
        if (value != null) {
            return value;
        }

        // Backward compatibility for language files created with unquoted YAML keys:
        // YAML 1.1 treats unquoted yes/no as boolean true/false, so `general.yes`
        // may be loaded internally as `general.true`.
        String yamlBooleanAlias = yamlBooleanAlias(path);
        if (yamlBooleanAlias != null) {
            value = readString(activeLanguage, yamlBooleanAlias);
            if (value != null) {
                return value;
            }

            value = readString(fallbackLanguage, yamlBooleanAlias);
            if (value != null) {
                return value;
            }
        }

        return "&c[EnchantStack] Missing language key: " + path;
    }

    public String format(String path, Map<String, String> placeholders) {
        String message = raw(path);
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            message = message.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        return message;
    }

    public Component component(String path, Map<String, String> placeholders) {
        return LegacyComponentSerializer.legacyAmpersand().deserialize(format(path, placeholders));
    }

    public Component component(String path) {
        return component(path, Map.of());
    }

    private String readString(FileConfiguration configuration, String path) {
        return configuration == null ? null : configuration.getString(path);
    }

    private String yamlBooleanAlias(String path) {
        if (path == null) {
            return null;
        }

        if (path.endsWith(".yes")) {
            return path.substring(0, path.length() - ".yes".length()) + ".true";
        }

        if (path.endsWith(".no")) {
            return path.substring(0, path.length() - ".no".length()) + ".false";
        }

        return null;
    }

    private void saveIfMissing(String resourcePath) {
        File target = new File(plugin.getDataFolder(), resourcePath);
        if (!target.exists()) {
            plugin.saveResource(resourcePath, false);
        }
    }

    private FileConfiguration loadLanguageFile(String languageCode) {
        File file = new File(plugin.getDataFolder(), "lang/" + normalizeLanguageCode(languageCode) + ".yml");
        return YamlConfiguration.loadConfiguration(file);
    }

    private String normalizeLanguageCode(String languageCode) {
        if (languageCode == null || languageCode.isBlank()) {
            return DEFAULT_LANGUAGE;
        }

        return languageCode.trim()
                .toLowerCase(Locale.ROOT)
                .replace('-', '_');
    }
}
