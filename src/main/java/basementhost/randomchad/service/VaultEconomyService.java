package basementhost.randomchad.service;

import basementhost.randomchad.EnchantStackPlugin;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.lang.reflect.Method;

public final class VaultEconomyService {

    private static final String ECONOMY_CLASS_NAME = "net.milkbowl.vault.economy.Economy";

    private final EnchantStackPlugin plugin;
    private Object economy;
    private Class<?> economyClass;
    private long lastLookupMillis;

    public VaultEconomyService(EnchantStackPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean isAvailable() {
        return getEconomy() != null;
    }

    public boolean has(Player player, double amount) {
        if (amount <= 0.0D) {
            return true;
        }

        Object provider = getEconomy();
        if (provider == null) {
            return false;
        }

        try {
            Method has = economyClass.getMethod("has", OfflinePlayer.class, double.class);
            Object result = has.invoke(provider, player, amount);
            return result instanceof Boolean bool && bool;
        } catch (ReflectiveOperationException exception) {
            plugin.getLogger().warning("Vault economy has() call failed: " + exception.getMessage());
            return false;
        }
    }

    public EconomyWithdrawal withdraw(Player player, double amount) {
        if (amount <= 0.0D) {
            return new EconomyWithdrawal(true, 0.0D, "");
        }

        Object provider = getEconomy();
        if (provider == null) {
            return new EconomyWithdrawal(false, amount, "Vault economy provider is not available.");
        }

        try {
            Method withdraw = economyClass.getMethod("withdrawPlayer", OfflinePlayer.class, double.class);
            Object response = withdraw.invoke(provider, player, amount);
            Method successMethod = response.getClass().getMethod("transactionSuccess");
            Object success = successMethod.invoke(response);
            if (success instanceof Boolean bool && bool) {
                return new EconomyWithdrawal(true, amount, "");
            }

            String errorMessage = "Unknown Vault economy error.";
            try {
                Method errorMessageMethod = response.getClass().getMethod("errorMessage");
                Object rawError = errorMessageMethod.invoke(response);
                if (rawError != null && !rawError.toString().isBlank()) {
                    errorMessage = rawError.toString();
                }
            } catch (NoSuchMethodException ignored) {
                // Older Vault-compatible implementations may not expose this method.
            }

            return new EconomyWithdrawal(false, amount, errorMessage);
        } catch (ReflectiveOperationException exception) {
            return new EconomyWithdrawal(false, amount, exception.getMessage());
        }
    }

    public String format(double amount) {
        Object provider = getEconomy();
        if (provider == null) {
            return String.format(java.util.Locale.ROOT, "%.2f", amount);
        }

        try {
            Method format = economyClass.getMethod("format", double.class);
            Object result = format.invoke(provider, amount);
            return result == null ? String.format(java.util.Locale.ROOT, "%.2f", amount) : result.toString();
        } catch (ReflectiveOperationException exception) {
            return String.format(java.util.Locale.ROOT, "%.2f", amount);
        }
    }

    private Object getEconomy() {
        long now = System.currentTimeMillis();
        if (economy != null && now - lastLookupMillis < 30_000L) {
            return economy;
        }

        lastLookupMillis = now;

        org.bukkit.plugin.Plugin vault = plugin.getServer().getPluginManager().getPlugin("Vault");
        if (vault == null || !vault.isEnabled()) {
            economy = null;
            economyClass = null;
            return null;
        }

        try {
            economyClass = Class.forName(ECONOMY_CLASS_NAME, true, vault.getClass().getClassLoader());
            RegisteredServiceProvider<?> registration = plugin.getServer().getServicesManager().getRegistration(economyClass);
            economy = registration == null ? null : registration.getProvider();
            return economy;
        } catch (ClassNotFoundException exception) {
            economy = null;
            economyClass = null;
            return null;
        }
    }

    public record EconomyWithdrawal(boolean success, double amount, String errorMessage) {
    }
}
