package basementhost.randomchad;

import basementhost.randomchad.command.EnchantStackCommand;
import basementhost.randomchad.command.XpBottleCommand;
import basementhost.randomchad.config.EnchantStackSettings;
import basementhost.randomchad.config.SettingsLoader;
import basementhost.randomchad.custom.CustomEnchantEffectListener;
import basementhost.randomchad.custom.CustomEnchantEffectManager;
import basementhost.randomchad.language.LanguageManager;
import basementhost.randomchad.listener.AnvilExperiencePaymentListener;
import basementhost.randomchad.listener.AnvilListener;
import basementhost.randomchad.listener.AuraSkillsEnchantingXpListener;
import basementhost.randomchad.listener.XpBottleListener;
import basementhost.randomchad.protocol.AnvilClientBypassService;
import basementhost.randomchad.protocol.AnvilPacketProvider;
import basementhost.randomchad.protocol.AnvilWindowTracker;
import basementhost.randomchad.protocol.PacketProviderFactory;
import basementhost.randomchad.service.AnvilCostCache;
import basementhost.randomchad.service.OperationTracker;
import basementhost.randomchad.service.VaultEconomyService;
import basementhost.randomchad.service.XpBottleService;
import org.bukkit.NamespacedKey;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class EnchantStackPlugin extends JavaPlugin {

    private SettingsLoader settingsLoader;
    private OperationTracker operationTracker;
    private AnvilPacketProvider packetProvider;
    private AnvilClientBypassService anvilClientBypassService;
    private AnvilWindowTracker anvilWindowTracker;
    private LanguageManager languageManager;
    private AnvilCostCache anvilCostCache;
    private VaultEconomyService vaultEconomyService;
    private XpBottleService xpBottleService;
    private CustomEnchantEffectManager customEnchantEffectManager;
    private NamespacedKey xpBottleExperienceKey;
    private volatile EnchantStackSettings settings;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.languageManager = new LanguageManager(this);
        this.languageManager.saveBundledLanguageFiles();

        this.settingsLoader = new SettingsLoader(this);
        this.operationTracker = new OperationTracker(new NamespacedKey(this, "anvil_operations"));
        this.anvilCostCache = new AnvilCostCache();
        this.vaultEconomyService = new VaultEconomyService(this);
        this.xpBottleService = new XpBottleService(this, vaultEconomyService);
        this.customEnchantEffectManager = new CustomEnchantEffectManager(this);
        this.customEnchantEffectManager.saveBundledDefaults();
        this.xpBottleExperienceKey = new NamespacedKey(this, "xp_bottle_experience");
        this.anvilWindowTracker = new AnvilWindowTracker();

        reloadLocalSettings();

        this.packetProvider = PacketProviderFactory.createAndRegister(this, anvilWindowTracker);
        if (packetProvider == null) {
            getLogger().severe("EnchantStack requires either PacketEvents or ProtocolLib.");
            getLogger().severe("Install and enable at least one supported packet library, then restart the server.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        this.anvilClientBypassService = new AnvilClientBypassService(this, packetProvider);

        getServer().getPluginManager().registerEvents(anvilWindowTracker, this);
        getServer().getPluginManager().registerEvents(anvilClientBypassService, this);
        getServer().getPluginManager().registerEvents(
                new AnvilListener(this, operationTracker, anvilClientBypassService),
                this
        );

        getServer().getPluginManager().registerEvents(new AuraSkillsEnchantingXpListener(this), this);
        getServer().getPluginManager().registerEvents(new AnvilExperiencePaymentListener(this), this);
        getServer().getPluginManager().registerEvents(new XpBottleListener(this, xpBottleService), this);
        getServer().getPluginManager().registerEvents(
                new CustomEnchantEffectListener(this, customEnchantEffectManager),
                this
        );

        registerCommands();

        getLogger().info("EnchantStack enabled with " + packetProvider.name() + ".");
    }

    @Override
    public void onDisable() {
        if (anvilClientBypassService != null) {
            try {
                anvilClientBypassService.resetAllOnlinePlayers();
            } catch (Throwable throwable) {
                getLogger().warning("Failed to reset all client bypass states cleanly: "
                        + throwable.getMessage());
            }
        }

        if (packetProvider != null) {
            try {
                packetProvider.unregister();
            } catch (Throwable throwable) {
                getLogger().warning("Failed to unregister " + packetProvider.name()
                        + " cleanly: " + throwable.getMessage());
            }
        }

        if (anvilWindowTracker != null) {
            anvilWindowTracker.clear();
        }

        if (anvilCostCache != null) {
            anvilCostCache.clear();
        }

        getLogger().info("EnchantStack disabled.");
    }

    private void registerCommands() {
        PluginCommand command = getCommand("enchantstack");
        if (command != null) {
            command.setExecutor(new EnchantStackCommand(this));
        } else {
            getLogger().warning("Command enchantstack is not registered. Check plugin.yml.");
        }

        PluginCommand xpBottleCommand = getCommand("xpbottle");
        if (xpBottleCommand != null) {
            xpBottleCommand.setExecutor(new XpBottleCommand(this, xpBottleService));
        } else {
            getLogger().warning("Command xpbottle is not registered. Check plugin.yml.");
        }
    }

    public void reloadLocalSettings() {
        this.settings = settingsLoader.load();
        this.languageManager.reload(this.settings.language());
        if (customEnchantEffectManager != null) {
            this.customEnchantEffectManager.reload();
        }
    }

    public EnchantStackSettings settings() {
        return settings;
    }

    public LanguageManager language() {
        return languageManager;
    }

    public AnvilCostCache anvilCostCache() {
        return anvilCostCache;
    }

    public NamespacedKey xpBottleExperienceKey() {
        return xpBottleExperienceKey;
    }

    public XpBottleService xpBottleService() {
        return xpBottleService;
    }

    public CustomEnchantEffectManager customEnchantEffectManager() {
        return customEnchantEffectManager;
    }
}
