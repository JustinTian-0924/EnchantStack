package basementhost.randomchad.config;

import basementhost.randomchad.model.EnchantmentCostRule;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;

import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class EnchantStackSettings {

    private final boolean enabled;
    private final boolean allowUnsafeItems;
    private final String language;

    private final int maximumRepairCost;
    private final int costBase;
    private final boolean useVanillaCostWhenHigher;

    private final int penaltyMultiplier;
    private final int penaltyOffset;

    private final String experiencePaymentMode;
    private final boolean rawExperiencePaymentEnabled;
    private final boolean rawExperiencePaymentMessageEnabled;

    private final boolean protocolClientBypassEnabled;
    private final int protocolClientBypassThreshold;

    private final boolean protocolCostSpoofEnabled;
    private final int protocolCostSpoofThreshold;
    private final int protocolSpoofedRepairCost;

    private final boolean displayCostMessageEnabled;
    private final int displayCostMessageThreshold;
    private final String displayCostMessageMode;
    private final long displayCostMessageCooldownMillis;

    private final boolean auraSkillsIntegrationEnabled;
    private final boolean auraSkillsAnvilDiscountEnabled;
    private final double auraSkillsAnvilDiscountMultiplier;
    private final double auraSkillsAnvilDiscountMaxPercent;
    private final boolean auraSkillsAnvilDiscountApplyToLevelCost;
    private final boolean auraSkillsAnvilDiscountApplyToRawExperienceCost;
    private final String auraSkillsAnvilDiscountRounding;
    private final int auraSkillsAnvilDiscountMinimumLevelCost;
    private final int auraSkillsAnvilDiscountMinimumRawExperienceCost;

    private final boolean debugEnabled;
    private final boolean debugLogSkippedEnchantments;
    private final boolean debugNotifyPlayer;

    private final Map<NamespacedKey, EnchantmentCostRule> enchantmentRules;
    private final Map<NamespacedKey, Integer> maxLevels;

    public EnchantStackSettings(
            boolean enabled,
            boolean allowUnsafeItems,
            String language,
            int maximumRepairCost,
            int costBase,
            boolean useVanillaCostWhenHigher,
            int penaltyMultiplier,
            int penaltyOffset,
            String experiencePaymentMode,
            boolean rawExperiencePaymentMessageEnabled,
            boolean protocolClientBypassEnabled,
            int protocolClientBypassThreshold,
            boolean protocolCostSpoofEnabled,
            int protocolCostSpoofThreshold,
            int protocolSpoofedRepairCost,
            boolean displayCostMessageEnabled,
            int displayCostMessageThreshold,
            String displayCostMessageMode,
            long displayCostMessageCooldownMillis,
            boolean auraSkillsIntegrationEnabled,
            boolean auraSkillsAnvilDiscountEnabled,
            double auraSkillsAnvilDiscountMultiplier,
            double auraSkillsAnvilDiscountMaxPercent,
            boolean auraSkillsAnvilDiscountApplyToLevelCost,
            boolean auraSkillsAnvilDiscountApplyToRawExperienceCost,
            String auraSkillsAnvilDiscountRounding,
            int auraSkillsAnvilDiscountMinimumLevelCost,
            int auraSkillsAnvilDiscountMinimumRawExperienceCost,
            boolean debugEnabled,
            boolean debugLogSkippedEnchantments,
            boolean debugNotifyPlayer,
            Map<NamespacedKey, EnchantmentCostRule> enchantmentRules
    ) {
        this.enabled = enabled;
        this.allowUnsafeItems = allowUnsafeItems;
        this.language = normalizeLanguage(language);
        this.maximumRepairCost = maximumRepairCost;
        this.costBase = costBase;
        this.useVanillaCostWhenHigher = useVanillaCostWhenHigher;
        this.penaltyMultiplier = penaltyMultiplier;
        this.penaltyOffset = penaltyOffset;
        this.experiencePaymentMode = normalizeExperiencePaymentMode(experiencePaymentMode);
        this.rawExperiencePaymentEnabled = this.experiencePaymentMode.equals("raw-experience");
        this.rawExperiencePaymentMessageEnabled = rawExperiencePaymentMessageEnabled;
        this.protocolClientBypassEnabled = protocolClientBypassEnabled;
        this.protocolClientBypassThreshold = protocolClientBypassThreshold;
        this.protocolCostSpoofEnabled = protocolCostSpoofEnabled;
        this.protocolCostSpoofThreshold = protocolCostSpoofThreshold;
        this.protocolSpoofedRepairCost = protocolSpoofedRepairCost;
        this.displayCostMessageEnabled = displayCostMessageEnabled;
        this.displayCostMessageThreshold = displayCostMessageThreshold;
        this.displayCostMessageMode = normalizeDisplayMode(displayCostMessageMode);
        this.displayCostMessageCooldownMillis = Math.max(0L, displayCostMessageCooldownMillis);
        this.auraSkillsIntegrationEnabled = auraSkillsIntegrationEnabled;
        this.auraSkillsAnvilDiscountEnabled = auraSkillsAnvilDiscountEnabled;
        this.auraSkillsAnvilDiscountMultiplier = Math.max(0.0D, auraSkillsAnvilDiscountMultiplier);
        this.auraSkillsAnvilDiscountMaxPercent = clampDouble(auraSkillsAnvilDiscountMaxPercent, 0.0D, 100.0D);
        this.auraSkillsAnvilDiscountApplyToLevelCost = auraSkillsAnvilDiscountApplyToLevelCost;
        this.auraSkillsAnvilDiscountApplyToRawExperienceCost = auraSkillsAnvilDiscountApplyToRawExperienceCost;
        this.auraSkillsAnvilDiscountRounding = normalizeDiscountRounding(auraSkillsAnvilDiscountRounding);
        this.auraSkillsAnvilDiscountMinimumLevelCost = Math.max(0, auraSkillsAnvilDiscountMinimumLevelCost);
        this.auraSkillsAnvilDiscountMinimumRawExperienceCost = Math.max(0, auraSkillsAnvilDiscountMinimumRawExperienceCost);
        this.debugEnabled = debugEnabled;
        this.debugLogSkippedEnchantments = debugLogSkippedEnchantments;
        this.debugNotifyPlayer = debugNotifyPlayer;
        this.enchantmentRules = Collections.unmodifiableMap(new HashMap<>(enchantmentRules));

        Map<NamespacedKey, Integer> levels = new HashMap<>();
        for (Map.Entry<NamespacedKey, EnchantmentCostRule> entry : enchantmentRules.entrySet()) {
            levels.put(entry.getKey(), entry.getValue().maxLevel());
        }
        this.maxLevels = Collections.unmodifiableMap(levels);
    }

    public boolean enabled() {
        return enabled;
    }

    public boolean allowUnsafeItems() {
        return allowUnsafeItems;
    }

    public String language() {
        return language;
    }

    public int maximumRepairCost() {
        return maximumRepairCost;
    }

    public int costBase() {
        return costBase;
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

    public boolean auraSkillsIntegrationEnabled() {
        return auraSkillsIntegrationEnabled;
    }

    public boolean auraSkillsAnvilDiscountEnabled() {
        return auraSkillsAnvilDiscountEnabled;
    }

    public double auraSkillsAnvilDiscountMultiplier() {
        return auraSkillsAnvilDiscountMultiplier;
    }

    public double auraSkillsAnvilDiscountMaxPercent() {
        return auraSkillsAnvilDiscountMaxPercent;
    }

    public boolean auraSkillsAnvilDiscountApplyToLevelCost() {
        return auraSkillsAnvilDiscountApplyToLevelCost;
    }

    public boolean auraSkillsAnvilDiscountApplyToRawExperienceCost() {
        return auraSkillsAnvilDiscountApplyToRawExperienceCost;
    }

    public String auraSkillsAnvilDiscountRounding() {
        return auraSkillsAnvilDiscountRounding;
    }

    public int auraSkillsAnvilDiscountMinimumLevelCost() {
        return auraSkillsAnvilDiscountMinimumLevelCost;
    }

    public int auraSkillsAnvilDiscountMinimumRawExperienceCost() {
        return auraSkillsAnvilDiscountMinimumRawExperienceCost;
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

    public Map<NamespacedKey, EnchantmentCostRule> enchantmentRules() {
        return enchantmentRules;
    }

    public Map<NamespacedKey, Integer> maxLevels() {
        return maxLevels;
    }

    public int configuredMaxLevel(Enchantment enchantment) {
        EnchantmentCostRule rule = enchantmentRules.get(enchantment.getKey());
        if (rule != null) {
            return rule.maxLevel();
        }

        return enchantment.getMaxLevel();
    }

    public EnchantmentCostRule enchantmentRule(NamespacedKey enchantmentKey) {
        return enchantmentRules.get(enchantmentKey);
    }

    // Compatibility methods used by older reload messages/debug text in previous phases.
    public Map<NamespacedKey, Double> enchantmentCostMultipliers() {
        return Collections.emptyMap();
    }

    public Map<NamespacedKey, Double> overVanillaCostMultipliers() {
        return Collections.emptyMap();
    }

    public double costMultiplier(NamespacedKey enchantmentKey) {
        return 1.0D;
    }

    public double overVanillaCostMultiplier(NamespacedKey enchantmentKey) {
        return 1.0D;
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

    private String normalizeLanguage(String language) {
        if (language == null || language.isBlank()) {
            return "en_us";
        }

        return language.trim().toLowerCase(Locale.ROOT).replace('-', '_');
    }

    private String normalizeDiscountRounding(String rounding) {
        if (rounding == null) {
            return "floor";
        }

        String normalized = rounding.trim().toLowerCase(Locale.ROOT).replace('_', '-');
        if (normalized.equals("floor") || normalized.equals("round") || normalized.equals("ceil")) {
            return normalized;
        }

        return "floor";
    }

    private double clampDouble(double value, double min, double max) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return min;
        }
        return Math.max(min, Math.min(max, value));
    }
}
