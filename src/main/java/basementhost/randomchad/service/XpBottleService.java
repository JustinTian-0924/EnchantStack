package basementhost.randomchad.service;

import basementhost.randomchad.EnchantStackPlugin;
import basementhost.randomchad.util.MinecraftExperience;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class XpBottleService {

    private final EnchantStackPlugin plugin;
    private final VaultEconomyService economyService;

    public XpBottleService(EnchantStackPlugin plugin, VaultEconomyService economyService) {
        this.plugin = plugin;
        this.economyService = economyService;
    }

    public boolean enabled() {
        return plugin.getConfig().getBoolean("xpbottle.enabled", true);
    }

    public double pricePerExperience() {
        return Math.max(0.0D, plugin.getConfig().getDouble("xpbottle.bottleprice", 0.0D));
    }

    public double experienceLossRate() {
        double raw = plugin.getConfig().getDouble("xpbottle.bottlexplost", 0.0D);
        if (Double.isNaN(raw) || Double.isInfinite(raw)) {
            return 0.0D;
        }
        return Math.max(0.0D, Math.min(1.0D, raw));
    }

    public boolean consumeBottleOnUse() {
        return plugin.getConfig().getBoolean("xpbottle.bottleconsume", true);
    }

    public int maxBottlesPerCommand() {
        return Math.max(1, Math.min(64, plugin.getConfig().getInt("xpbottle.max-bottles-per-command", 64)));
    }

    public int minExperiencePerBottle() {
        return Math.max(1, plugin.getConfig().getInt("xpbottle.min-experience-per-bottle", 1));
    }

    public int maxExperiencePerBottle() {
        return Math.max(minExperiencePerBottle(), plugin.getConfig().getInt("xpbottle.max-experience-per-bottle", 1_000_000));
    }

    public Material bottleMaterial() {
        String configured = plugin.getConfig().getString("xpbottle.item-material", "potion");
        if (configured == null) {
            return Material.POTION;
        }

        String normalized = configured.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        if (normalized.equals("WATER_BOTTLE") || normalized.equals("WATER_POTION")) {
            return Material.POTION;
        }

        Material material = Material.matchMaterial(normalized);
        if (material == null) {
            plugin.getLogger().warning("Invalid xpbottle.item-material: " + configured + ". Falling back to POTION.");
            return Material.POTION;
        }

        if (material != Material.POTION && material != Material.EXPERIENCE_BOTTLE) {
            plugin.getLogger().warning("Unsupported xpbottle.item-material: " + configured + ". Only POTION and EXPERIENCE_BOTTLE are supported. Falling back to POTION.");
            return Material.POTION;
        }

        return material;
    }

	public int calculateStoredExperience(int requestedExperience) {
		return Math.max(0, requestedExperience);
	}

	public int calculateRequiredExperience(int storedExperience) {
		int safe = Math.max(0, storedExperience);
		double required = safe * (1.0D + experienceLossRate());

		if (required >= Integer.MAX_VALUE) {
			return Integer.MAX_VALUE;
		}

		return Math.max(0, (int) Math.ceil(required));
	}

    public double calculatePrice(int requestedExperience, int bottles) {
        return Math.max(0.0D, pricePerExperience() * Math.max(0, requestedExperience) * Math.max(0, bottles));
    }

    public ItemStack createBottleItem(int storedExperience, int amount) {
        ItemStack item = new ItemStack(bottleMaterial(), Math.max(1, Math.min(64, amount)));
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }

        meta.getPersistentDataContainer().set(plugin.xpBottleExperienceKey(), PersistentDataType.INTEGER, Math.max(0, storedExperience));

        Map<String, String> placeholders = Map.of(
                "xp", Integer.toString(storedExperience),
                "amount", Integer.toString(item.getAmount())
        );

        Component name = plugin.language().component("xpbottle.item.name", placeholders);
        meta.displayName(name);

        List<Component> lore = List.of(
                plugin.language().component("xpbottle.item.lore.xp", placeholders),
                plugin.language().component("xpbottle.item.lore.use", placeholders)
        );
        meta.lore(lore);

        item.setItemMeta(meta);
        return item;
    }

    public boolean isXpBottle(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) {
            return false;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }

        return meta.getPersistentDataContainer().has(plugin.xpBottleExperienceKey(), PersistentDataType.INTEGER);
    }

    public int readStoredExperience(ItemStack item) {
        if (!isXpBottle(item)) {
            return 0;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return 0;
        }

        Integer stored = meta.getPersistentDataContainer().get(plugin.xpBottleExperienceKey(), PersistentDataType.INTEGER);
        return Math.max(0, stored == null ? 0 : stored);
    }

    public boolean removeExperience(Player player, int amount) {
        int total = MinecraftExperience.getTotalExperience(player);
        if (total < amount) {
            return false;
        }

        MinecraftExperience.setTotalExperience(player, total - amount);
        return true;
    }

    public void addExperience(Player player, int amount) {
        int total = MinecraftExperience.getTotalExperience(player);
        long next = (long) total + Math.max(0, amount);
        MinecraftExperience.setTotalExperience(player, (int) Math.min(Integer.MAX_VALUE, next));
    }

    public VaultEconomyService economyService() {
        return economyService;
    }

    public void giveOrDrop(Player player, ItemStack item) {
        if (item == null || item.getType().isAir() || item.getAmount() <= 0) {
            return;
        }

        HashMap<Integer, ItemStack> leftovers = player.getInventory().addItem(item);
        leftovers.values().forEach(leftover -> player.getWorld().dropItemNaturally(player.getLocation(), leftover));
    }
}
