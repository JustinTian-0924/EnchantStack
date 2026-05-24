package basementhost.randomchad.listener;

import basementhost.randomchad.EnchantStackPlugin;
import basementhost.randomchad.service.XpBottleService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.entity.ThrownExpBottle;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.projectiles.ProjectileSource;

import java.util.Map;

public final class XpBottleListener implements Listener {

    private final EnchantStackPlugin plugin;
    private final XpBottleService xpBottleService;

    public XpBottleListener(EnchantStackPlugin plugin, XpBottleService xpBottleService) {
        this.plugin = plugin;
        this.xpBottleService = xpBottleService;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onUseXpBottle(PlayerInteractEvent event) {
        EquipmentSlot hand = event.getHand();
        if (hand == null) {
            return;
        }

        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        ItemStack item = event.getItem();
        if (!xpBottleService.isXpBottle(item)) {
            return;
        }

        // Critical for legacy EXPERIENCE_BOTTLE containers: deny the vanilla item use so it cannot be thrown.
        // Also prevents POTION containers from being drunk by vanilla behavior.
        event.setCancelled(true);
        event.setUseItemInHand(Event.Result.DENY);
        event.setUseInteractedBlock(Event.Result.DENY);

        useBottle(event.getPlayer(), hand, item);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onConsumeXpBottle(PlayerItemConsumeEvent event) {
        ItemStack item = event.getItem();
        if (!xpBottleService.isXpBottle(item)) {
            return;
        }

        // Fallback for POTION containers if another plugin lets vanilla consumption continue.
        event.setCancelled(true);

        EquipmentSlot hand = findMatchingHand(event.getPlayer(), item);
        if (hand == null) {
            hand = EquipmentSlot.HAND;
        }

        useBottle(event.getPlayer(), hand, item);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onLegacyXpBottleProjectile(ProjectileLaunchEvent event) {
        if (!(event.getEntity() instanceof ThrownExpBottle)) {
            return;
        }

        ProjectileSource shooter = event.getEntity().getShooter();
        if (!(shooter instanceof Player player)) {
            return;
        }

        EquipmentSlot hand = findCustomBottleHand(player);
        if (hand == null) {
            return;
        }

        // Safety net for old custom bottles that still use Material.EXPERIENCE_BOTTLE.
        event.setCancelled(true);
        useBottle(player, hand, player.getInventory().getItem(hand));
    }

    private void useBottle(Player player, EquipmentSlot hand, ItemStack item) {
        int storedExperience = xpBottleService.readStoredExperience(item);
        if (storedExperience <= 0) {
            player.sendMessage(plugin.language().component("xpbottle.use.invalid"));
            return;
        }

        consumeOne(player, hand);
        xpBottleService.addExperience(player, storedExperience);

        if (!xpBottleService.consumeBottleOnUse()) {
            xpBottleService.giveOrDrop(player, new ItemStack(Material.GLASS_BOTTLE, 1));
        }

        player.sendMessage(plugin.language().component("xpbottle.use.success", Map.of(
                "xp", Integer.toString(storedExperience)
        )));
    }

    private EquipmentSlot findMatchingHand(Player player, ItemStack eventItem) {
        ItemStack mainHand = player.getInventory().getItem(EquipmentSlot.HAND);
        if (xpBottleService.isXpBottle(mainHand) && mainHand.isSimilar(eventItem)) {
            return EquipmentSlot.HAND;
        }

        ItemStack offHand = player.getInventory().getItem(EquipmentSlot.OFF_HAND);
        if (xpBottleService.isXpBottle(offHand) && offHand.isSimilar(eventItem)) {
            return EquipmentSlot.OFF_HAND;
        }

        return findCustomBottleHand(player);
    }

    private EquipmentSlot findCustomBottleHand(Player player) {
        if (xpBottleService.isXpBottle(player.getInventory().getItem(EquipmentSlot.HAND))) {
            return EquipmentSlot.HAND;
        }

        if (xpBottleService.isXpBottle(player.getInventory().getItem(EquipmentSlot.OFF_HAND))) {
            return EquipmentSlot.OFF_HAND;
        }

        return null;
    }

    private void consumeOne(Player player, EquipmentSlot hand) {
        ItemStack item = player.getInventory().getItem(hand);
        if (item == null || item.getAmount() <= 1) {
            player.getInventory().setItem(hand, null);
            return;
        }

        item.setAmount(item.getAmount() - 1);
        player.getInventory().setItem(hand, item);
    }
}
