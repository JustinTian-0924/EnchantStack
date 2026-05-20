package basementhost.randomchad.config;

import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;

import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class EnchantStackSettings {

    private final boolean enabled;
    private final boolean allowUnsafeItems;

    private final int maximumRepairCost;
    private final int costBase;
    private final int costPerAddedLevel;
    private final int costPerAppliedEnchant;
    private final boolean useVanillaCostWhenHigher;

    private final int penaltyMultiplier;
    private final int penaltyOffset;

    private final String experiencePaymentMode;
    private final boolean rawExperiencePaymentEnabled;
    private final boolean rawExperiencePaymentMessageEnabled;
    private final String rawExperiencePaymentMessage;

    private final boolean protocolClientBypassEnabled;
    private final int protocolClientBypassThreshold;

    private final boolean protocolCostSpoofEnabled;
    private final int protocolCostSpoofThreshold;
    private final int protocolSpoofedRepairCost;

    private final boolean displayCostMessageEnabled;
    private final int displayCostMessageThreshold;
    private final String displayCostMessageMode;
    private final long displayCostMessageCooldownMillis;
    private final String displayCostMessage;

    private final boolean debugEnabled;
    private final boolean debugLogSkippedEnchantments;
    private final boolean debugNotifyPlayer;

    private final Map<NamespacedKey, Integer> maxLevels;
    private final Map<NamespacedKey, Double> enchantmentCostMultipliers;

    public EnchantStackSettings(
            boolean enabled,
            boolean allowUnsafeItems,
            int maximumRepairCost,
            int costBase,
            int costPerAddedLevel,
            int costPerAppliedEnchant,
            boolean useVanillaCostWhenHigher,
            int penaltyMultiplier,
            int penaltyOffset,
            String experiencePaymentMode,
            boolean rawExperiencePaymentMessageEnabled,
            String rawExperiencePaymentMessage,
            boolean protocolClientBypassEnabled,
            int protocolClientBypassThreshold,
            boolean protocolCostSpoofEnabled,
            int protocolCostSpoofThreshold,
            int protocolSpoofedRepairCost,
            boolean displayCostMessageEnabled,
            int displayCostMessageThreshold,
            String displayCostMessageMode,
            long displayCostMessageCooldownMillis,
            String displayCostMessage,
            boolean debugEnabled,
            boolean debugLogSkippedEnchantments,
            boolean debugNotifyPlayer,
            Map<NamespacedKey, Integer> maxLevels,
            Map<NamespacedKey, Double> enchantmentCostMultipliers
    ) {
        this.enabled = enabled;
        this.allowUnsafeItems = allowUnsafeItems;
        this.maximumRepairCost = maximumRepairCost;
        this.costBase = costBase;
        this.costPerAddedLevel = costPerAddedLevel;
        this.costPerAppliedEnchant = costPerAppliedEnchant;
        this.useVanillaCostWhenHigher = useVanillaCostWhenHigher;
        this.penaltyMultiplier = penaltyMultiplier;
        this.penaltyOffset = penaltyOffset;
        this.experiencePaymentMode = normalizeExperiencePaymentMode(experiencePaymentMode);
        this.rawExperiencePaymentEnabled = this.experiencePaymentMode.equals("raw-experience");
        this.rawExperiencePaymentMessageEnabled = rawExperiencePaymentMessageEnabled;
        this.rawExperiencePaymentMessage = rawExperiencePaymentMessage;
        this.protocolClientBypassEnabled = protocolClientBypassEnabled;
        this.protocolClientBypassThreshold = protocolClientBypassThreshold;
        this.protocolCostSpoofEnabled = protocolCostSpoofEnabled;
        this.protocolCostSpoofThreshold = protocolCostSpoofThreshold;
        this.protocolSpoofedRepairCost = protocolSpoofedRepairCost;
        this.displayCostMessageEnabled = displayCostMessageEnabled;
        this.displayCostMessageThreshold = displayCostMessageThreshold;
        this.displayCostMessageMode = normalizeDisplayMode(displayCostMessageMode);
        this.displayCostMessageCooldownMillis = Math.max(0L, displayCostMessageCooldownMillis);
        this.displayCostMessage = displayCostMessage;
        this.debugEnabled = debugEnabled;
        this.debugLogSkippedEnchantments = debugLogSkippedEnchantments;
        this.debugNotifyPlayer = debugNotifyPlayer;
        this.maxLevels = Collections.unmodifiableMap(new HashMap<>(maxLevels));
        this.enchantmentCostMultipliers = Collections.unmodifiableMap(new HashMap<>(enchantmentCostMultipliers));
    }

    public boolean enabled() {
        return enabled;
    }

    public boolean allowUnsafeItems() {
        return allowUnsafeItems;
    }

    public int maximumRepairCost() {
        return maximumRepairCost;
    }

    public int costBase() {
        return costBase;
    }

    public int costPerAddedLevel() {
        return costPerAddedLevel;
    }

    public int costPerAppliedEnchant() {
        return costPerAppliedEnchant;
    }

    public boolean useVanillaCostWhenHigher() {
        return useVanillaCostWhenHigher;
    }

    public int penaltyMultiplier() {
        return penaltyMultiplier;
    }

    public int penaltyOffset() {
        return penaltyOffset;
    }

    public String experiencePaymentMode() {
        return experiencePaymentMode;
    }

    public boolean rawExperiencePaymentEnabled() {
        return rawExperiencePaymentEnabled;
    }

    public boolean rawExperiencePaymentMessageEnabled() {
        return rawExperiencePaymentMessageEnabled;
    }

    public String rawExperiencePaymentMessage() {
        return rawExperiencePaymentMessage;
    }

    public boolean protocolClientBypassEnabled() {
        return protocolClientBypassEnabled;
    }

    public int protocolClientBypassThreshold() {
        return protocolClientBypassThreshold;
    }

    public boolean protocolCostSpoofEnabled() {
        return protocolCostSpoofEnabled;
    }

    public int protocolCostSpoofThreshold() {
        return protocolCostSpoofThreshold;
    }

    public int protocolSpoofedRepairCost() {
        return protocolSpoofedRepairCost;
    }

    public boolean displayCostMessageEnabled() {
        return displayCostMessageEnabled;
    }

    public int displayCostMessageThreshold() {
        return displayCostMessageThreshold;
    }

    public String displayCostMessageMode() {
        return displayCostMessageMode;
    }

    public long displayCostMessageCooldownMillis() {
        return displayCostMessageCooldownMillis;
    }

    public String displayCostMessage() {
        return displayCostMessage;
    }

    public boolean debugEnabled() {
        return debugEnabled;
    }

    public boolean debugLogSkippedEnchantments() {
        return debugLogSkippedEnchantments;
    }

    public boolean debugNotifyPlayer() {
        return debugNotifyPlayer;
    }

    public Map<NamespacedKey, Integer> maxLevels() {
        return maxLevels;
    }

    public Map<NamespacedKey, Double> enchantmentCostMultipliers() {
        return enchantmentCostMultipliers;
    }

    public int configuredMaxLevel(Enchantment enchantment) {
        return maxLevels.getOrDefault(enchantment.getKey(), enchantment.getMaxLevel());
    }

    public double costMultiplier(Enchantment enchantment) {
        return enchantmentCostMultipliers.getOrDefault(enchantment.getKey(), 1.0D);
    }

    public double costMultiplier(NamespacedKey enchantmentKey) {
        return enchantmentCostMultipliers.getOrDefault(enchantmentKey, 1.0D);
    }

    private String normalizeDisplayMode(String mode) {
        if (mode == null) {
            return "chat";
        }

        String normalized = mode.trim().toLowerCase(Locale.ROOT);
        if (normalized.equals("actionbar") || normalized.equals("both") || normalized.equals("chat")) {
            return normalized;
        }

        return "chat";
    }

    private String normalizeExperiencePaymentMode(String mode) {
        if (mode == null) {
            return "vanilla-levels";
        }

        String normalized = mode.trim().toLowerCase(Locale.ROOT).replace('_', '-');
        if (normalized.equals("raw-experience") || normalized.equals("xp-points") || normalized.equals("experience-points")) {
            return "raw-experience";
        }

        return "vanilla-levels";
    }
}
