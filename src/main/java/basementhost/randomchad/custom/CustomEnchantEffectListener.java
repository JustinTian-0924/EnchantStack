package basementhost.randomchad.custom;

import basementhost.randomchad.EnchantStackPlugin;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerExpChangeEvent;
import org.bukkit.event.player.PlayerItemMendEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class CustomEnchantEffectListener implements Listener {

    private final EnchantStackPlugin plugin;
    private final CustomEnchantEffectManager manager;
    private final NamespacedKey customMendingProgressKey;

    private final Enchantment mending;
    private final Enchantment sharpness;
    private final Enchantment protection;

    public CustomEnchantEffectListener(EnchantStackPlugin plugin, CustomEnchantEffectManager manager) {
        this.plugin = plugin;
        this.manager = manager;
        this.customMendingProgressKey = new NamespacedKey(plugin, "custom_mending_progress");
        this.mending = getEnchantment("mending");
        this.sharpness = getEnchantment("sharpness");
        this.protection = getEnchantment("protection");
    }

    /**
     * Do not let vanilla Mending consume the XP orb first.
     * The real custom Mending is handled in PlayerExpChangeEvent below.
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = false)
    public void onVanillaMending(PlayerItemMendEvent event) {
        CustomEnchantEffectManager.MendingEffect config = manager.mending();
        if (!config.enabled() || !config.cancelVanillaMending() || mending == null) {
            return;
        }

        if (getEnchantLevel(event.getItem(), mending) <= 0) {
            return;
        }

        event.setCancelled(true);

        if (plugin.settings() != null && plugin.settings().debugEnabled()) {
            plugin.getLogger().info("[EnchantStack Debug] Cancelled vanilla mending so custom mending can handle the XP gain.");
        }
    }

    /**
     * Custom Mending model:
     * - XP is treated as a repair resource.
     * - Each Mending level defines how much collected XP is required for 1 durability.
     * - If the XP collected is not enough to repair 1 durability, progress is stored on the item instead of being wasted.
     * - If every mending item becomes fully repaired, leftover XP goes to the player normally.
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onCustomMendingExperience(PlayerExpChangeEvent event) {
        CustomEnchantEffectManager.MendingEffect config = manager.mending();
        if (!config.enabled() || mending == null) {
            return;
        }

        int gainedExperience = event.getAmount();
        if (gainedExperience <= 0) {
            return;
        }

        Player player = event.getPlayer();
        List<ItemStack> candidates = collectMendingCandidates(player, config);
        if (candidates.isEmpty()) {
            return;
        }

        double remainingExperience = gainedExperience;
        int totalRepaired = 0;
        int touchedItems = 0;

        for (ItemStack item : candidates) {
            if (remainingExperience <= 0.0000001D) {
                break;
            }

            MendingApplicationResult result = applyCustomMendingToItem(item, remainingExperience, config);
            remainingExperience = result.remainingExperience();
            totalRepaired += result.repairedDurability();
            if (result.touched()) {
                touchedItems++;
            }
        }

        int finalPlayerExperience = Math.max(0, (int) Math.floor(remainingExperience));
        event.setAmount(finalPlayerExperience);

        if (plugin.settings() != null && plugin.settings().debugEnabled()) {
            plugin.getLogger().info("[EnchantStack Debug] Custom mending XP gain:"
                    + " player=" + player.getName()
                    + ", inputXp=" + gainedExperience
                    + ", outputPlayerXp=" + finalPlayerExperience
                    + ", spentXp=" + String.format(Locale.ROOT, "%.4f", gainedExperience - remainingExperience)
                    + ", repairedDurability=" + totalRepaired
                    + ", touchedItems=" + touchedItems
                    + ", candidateItems=" + candidates.size());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSharpnessDamage(EntityDamageByEntityEvent event) {
        CustomEnchantEffectManager.SharpnessEffect config = manager.sharpness();
        if (!config.enabled() || sharpness == null) {
            return;
        }

        ItemStack weapon = getAttackerMainHand(event.getDamager());
        int level = getEnchantLevel(weapon, sharpness);
        if (level <= 0) {
            return;
        }

        double vanillaBonus = config.vanillaBonus(level);
        double customBonus = config.customBonus(level);
        double damage = event.getDamage();
        double adjusted = config.subtractVanillaBonus()
                ? damage - vanillaBonus + customBonus
                : damage + customBonus;

        event.setDamage(Math.max(0.0D, adjusted));

        if (plugin.settings() != null && plugin.settings().debugEnabled()) {
            plugin.getLogger().info("[EnchantStack Debug] Custom sharpness:"
                    + " level=" + level
                    + ", originalDamage=" + damage
                    + ", vanillaBonus=" + vanillaBonus
                    + ", customBonus=" + customBonus
                    + ", finalBaseDamage=" + event.getDamage());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onProtectionDamage(EntityDamageEvent event) {
        CustomEnchantEffectManager.ProtectionEffect config = manager.protection();
        if (!config.enabled() || protection == null) {
            return;
        }

        if (!(event.getEntity() instanceof LivingEntity livingEntity)) {
            return;
        }

        if (config.ignores(event.getCause())) {
            return;
        }

        int totalProtectionLevel = getTotalProtectionLevel(livingEntity);
        if (totalProtectionLevel <= 0) {
            return;
        }

        double vanillaReduction = config.vanillaReduction(totalProtectionLevel);
        double customReduction = config.customReduction(totalProtectionLevel);
        double denominator = Math.max(0.0001D, 1.0D - vanillaReduction);
        double multiplier = (1.0D - customReduction) / denominator;

        double originalDamage = event.getDamage();
        event.setDamage(Math.max(0.0D, originalDamage * multiplier));

        if (plugin.settings() != null && plugin.settings().debugEnabled()) {
            plugin.getLogger().info("[EnchantStack Debug] Custom protection:"
                    + " totalLevel=" + totalProtectionLevel
                    + ", originalDamage=" + originalDamage
                    + ", vanillaReduction=" + vanillaReduction
                    + ", customReduction=" + customReduction
                    + ", multiplier=" + multiplier
                    + ", finalBaseDamage=" + event.getDamage());
        }
    }

    private List<ItemStack> collectMendingCandidates(Player player, CustomEnchantEffectManager.MendingEffect config) {
        List<ItemStack> result = new ArrayList<>();
        PlayerInventory inventory = player.getInventory();

        addMendingCandidate(result, inventory.getItemInMainHand());
        addMendingCandidate(result, inventory.getItemInOffHand());
        for (ItemStack armor : inventory.getArmorContents()) {
            addMendingCandidate(result, armor);
        }

        switch (config.targetSelection()) {
            case "vanilla-random", "random" -> Collections.shuffle(result);
            case "inventory-order" -> {
                // Keep the default main hand -> off hand -> armor order.
            }
            default -> result.sort(Comparator.comparingDouble(this::damagedRatio).reversed());
        }

        return result;
    }

    private void addMendingCandidate(List<ItemStack> candidates, ItemStack item) {
        if (!isDamagedMendingItem(item)) {
            return;
        }

        candidates.add(item);
    }

    private boolean isDamagedMendingItem(ItemStack item) {
        if (item == null || item.getType().isAir() || item.getType().getMaxDurability() <= 0) {
            return false;
        }

        if (getEnchantLevel(item, mending) <= 0) {
            return false;
        }

        ItemMeta meta = item.getItemMeta();
        if (!(meta instanceof Damageable damageable)) {
            return false;
        }

        return damageable.getDamage() > 0;
    }

    private MendingApplicationResult applyCustomMendingToItem(
            ItemStack item,
            double availableExperience,
            CustomEnchantEffectManager.MendingEffect config
    ) {
        if (availableExperience <= 0.0D || !isDamagedMendingItem(item)) {
            return new MendingApplicationResult(availableExperience, 0, false);
        }

        ItemMeta meta = item.getItemMeta();
        if (!(meta instanceof Damageable damageable)) {
            return new MendingApplicationResult(availableExperience, 0, false);
        }

        int level = getEnchantLevel(item, mending);
        double requiredExperiencePerDurability = config.requiredExperiencePerDurability(level);
        int currentDamage = damageable.getDamage();
        double previousProgress = readMendingProgress(meta);
        double totalBudget = previousProgress + availableExperience;
        int possibleRepair = (int) Math.floor(totalBudget / requiredExperiencePerDurability);

        if (possibleRepair <= 0) {
            if (config.storePartialProgress()) {
                writeMendingProgress(meta, totalBudget);
                item.setItemMeta(meta);
                return new MendingApplicationResult(0.0D, 0, true);
            }

            return new MendingApplicationResult(availableExperience, 0, false);
        }

        int actualRepair = Math.min(currentDamage, possibleRepair);
        double experienceUsedForRepair = actualRepair * requiredExperiencePerDurability;
        double leftoverBudget = Math.max(0.0D, totalBudget - experienceUsedForRepair);

        damageable.setDamage(Math.max(0, currentDamage - actualRepair));

        double remainingExperience;
        if (damageable.getDamage() <= 0) {
            clearMendingProgress(meta);
            remainingExperience = leftoverBudget;
        } else {
            writeMendingProgress(meta, leftoverBudget);
            remainingExperience = 0.0D;
        }

        item.setItemMeta(meta);

        if (plugin.settings() != null && plugin.settings().debugEnabled()) {
            plugin.getLogger().info("[EnchantStack Debug] Custom mending item:"
                    + " type=" + item.getType()
                    + ", level=" + level
                    + ", requiredXpPerDurability=" + String.format(Locale.ROOT, "%.4f", requiredExperiencePerDurability)
                    + ", previousProgress=" + String.format(Locale.ROOT, "%.4f", previousProgress)
                    + ", inputXp=" + String.format(Locale.ROOT, "%.4f", availableExperience)
                    + ", repaired=" + actualRepair
                    + ", remainingDamage=" + damageable.getDamage()
                    + ", remainingXp=" + String.format(Locale.ROOT, "%.4f", remainingExperience));
        }

        return new MendingApplicationResult(remainingExperience, actualRepair, true);
    }

    private double readMendingProgress(ItemMeta meta) {
        Double value = meta.getPersistentDataContainer().get(customMendingProgressKey, PersistentDataType.DOUBLE);
        if (value == null || value.isNaN() || value.isInfinite() || value < 0.0D) {
            return 0.0D;
        }

        return value;
    }

    private void writeMendingProgress(ItemMeta meta, double value) {
        double safe = Math.max(0.0D, value);
        if (safe <= 0.0000001D) {
            clearMendingProgress(meta);
            return;
        }

        meta.getPersistentDataContainer().set(customMendingProgressKey, PersistentDataType.DOUBLE, safe);
    }

    private void clearMendingProgress(ItemMeta meta) {
        meta.getPersistentDataContainer().remove(customMendingProgressKey);
    }

    private double damagedRatio(ItemStack item) {
        if (item == null || item.getType().getMaxDurability() <= 0 || !(item.getItemMeta() instanceof Damageable damageable)) {
            return 0.0D;
        }

        return damageable.getDamage() / (double) item.getType().getMaxDurability();
    }

    private ItemStack getAttackerMainHand(org.bukkit.entity.Entity damager) {
        if (damager instanceof Player player) {
            return player.getInventory().getItemInMainHand();
        }

        if (damager instanceof LivingEntity livingEntity) {
            EntityEquipment equipment = livingEntity.getEquipment();
            if (equipment != null) {
                return equipment.getItemInMainHand();
            }
        }

        return null;
    }

    private int getTotalProtectionLevel(LivingEntity entity) {
        int total = 0;
        EntityEquipment equipment = entity.getEquipment();
        if (equipment != null) {
            for (ItemStack armor : equipment.getArmorContents()) {
                total += getEnchantLevel(armor, protection);
            }
            return total;
        }

        if (entity instanceof Player player) {
            PlayerInventory inventory = player.getInventory();
            for (ItemStack armor : inventory.getArmorContents()) {
                total += getEnchantLevel(armor, protection);
            }
        }

        return total;
    }

    private int getEnchantLevel(ItemStack item, Enchantment enchantment) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) {
            return 0;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return 0;
        }

        return Math.max(0, meta.getEnchantLevel(enchantment));
    }

    private Enchantment getEnchantment(String key) {
        return RegistryAccess.registryAccess()
                .getRegistry(RegistryKey.ENCHANTMENT)
                .get(NamespacedKey.minecraft(key));
    }

    private record MendingApplicationResult(double remainingExperience, int repairedDurability, boolean touched) {
    }
}
