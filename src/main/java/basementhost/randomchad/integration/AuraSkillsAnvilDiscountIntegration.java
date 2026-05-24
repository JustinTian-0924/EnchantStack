package basementhost.randomchad.integration;

import basementhost.randomchad.EnchantStackPlugin;
import basementhost.randomchad.config.EnchantStackSettings;
import basementhost.randomchad.model.AnvilDiscountResult;
import basementhost.randomchad.model.CostBreakdown;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.UUID;

public final class AuraSkillsAnvilDiscountIntegration {

    private static final String AURASKILLS_PLUGIN_NAME = "AuraSkills";
    private static final String API_CLASS = "dev.aurelium.auraskills.api.AuraSkillsApi";
    private static final String TRAITS_CLASS = "dev.aurelium.auraskills.api.trait.Traits";
    private static final String TRAIT_CLASS = "dev.aurelium.auraskills.api.trait.Trait";
    private static final String TRAIT_NAME = "ANVIL_DISCOUNT";

    private final EnchantStackPlugin plugin;
    private boolean loggedAvailable;
    private boolean loggedUnavailable;
    private long lastFailureLogMillis;

    public AuraSkillsAnvilDiscountIntegration(EnchantStackPlugin plugin) {
        this.plugin = plugin;
    }

    public CostBreakdown apply(Player player, CostBreakdown cost, EnchantStackSettings settings) {
        if (player == null || cost == null || settings == null) {
            return cost;
        }

        if (!settings.auraSkillsIntegrationEnabled() || !settings.auraSkillsAnvilDiscountEnabled()) {
            return cost;
        }

        Plugin auraSkills = plugin.getServer().getPluginManager().getPlugin(AURASKILLS_PLUGIN_NAME);
        if (auraSkills == null || !auraSkills.isEnabled()) {
            logUnavailableOnce("AuraSkills is not loaded; anvil discount integration is inactive.");
            return cost;
        }

        try {
            double traitValue = readAnvilDiscountTrait(player, auraSkills);
            double discountPercent = calculateDiscountPercent(traitValue, settings);

            if (discountPercent <= 0.0D) {
                return cost;
            }

            int discountedLevelCost = settings.auraSkillsAnvilDiscountApplyToLevelCost()
                    ? discount(cost.finalCost(), discountPercent, settings.auraSkillsAnvilDiscountMinimumLevelCost(), settings)
                    : cost.finalCost();

            int discountedRawExperienceCost = settings.auraSkillsAnvilDiscountApplyToRawExperienceCost()
                    ? discount(cost.rawExperienceCost(), discountPercent, settings.auraSkillsAnvilDiscountMinimumRawExperienceCost(), settings)
                    : cost.rawExperienceCost();

            AnvilDiscountResult result = AnvilDiscountResult.applied(
                    "AuraSkills",
                    traitValue,
                    discountPercent,
                    cost.finalCost(),
                    discountedLevelCost,
                    cost.rawExperienceCost(),
                    discountedRawExperienceCost
            );

            logAvailableOnce();
            return cost.withDiscount(result, settings.maximumRepairCost());
        } catch (ReflectiveOperationException | LinkageError | IllegalStateException exception) {
            logFailure(settings, exception);
            return cost;
        }
    }

    private double readAnvilDiscountTrait(Player player, Plugin auraSkillsPlugin)
            throws ReflectiveOperationException {
        ClassLoader classLoader = auraSkillsPlugin.getClass().getClassLoader();

        Class<?> apiClass = Class.forName(API_CLASS, true, classLoader);
        Object api = apiClass.getMethod("get").invoke(null);

        Method getUser = apiClass.getMethod("getUser", UUID.class);
        Object user = getUser.invoke(api, player.getUniqueId());
        if (user == null) {
            return 0.0D;
        }

        try {
            Method isLoaded = user.getClass().getMethod("isLoaded");
            Object loaded = isLoaded.invoke(user);
            if (loaded instanceof Boolean bool && !bool) {
                return 0.0D;
            }
        } catch (NoSuchMethodException ignored) {
            // Older/newer AuraSkills API shape: continue and try to read the trait.
        }

        Class<?> traitClass = Class.forName(TRAIT_CLASS, true, classLoader);
        Class<?> traitsClass = Class.forName(TRAITS_CLASS, true, classLoader);
        Object anvilDiscountTrait = enumValue(traitsClass, TRAIT_NAME);

        Method getEffectiveTraitLevel = user.getClass().getMethod("getEffectiveTraitLevel", traitClass);
        Object value = getEffectiveTraitLevel.invoke(user, anvilDiscountTrait);

        if (value instanceof Number number) {
            return Math.max(0.0D, number.doubleValue());
        }

        return 0.0D;
    }


    @SuppressWarnings({"rawtypes", "unchecked"})
    private Object enumValue(Class<?> enumClass, String name) {
        return Enum.valueOf((Class) enumClass.asSubclass(Enum.class), name);
    }

    private double calculateDiscountPercent(double traitValue, EnchantStackSettings settings) {
        double percent = traitValue * settings.auraSkillsAnvilDiscountMultiplier();
        if (Double.isNaN(percent) || Double.isInfinite(percent)) {
            return 0.0D;
        }

        return Math.max(0.0D, Math.min(settings.auraSkillsAnvilDiscountMaxPercent(), percent));
    }

    private int discount(int originalCost, double discountPercent, int minimumCost, EnchantStackSettings settings) {
        if (originalCost <= 0) {
            return 0;
        }

        double multiplier = Math.max(0.0D, 1.0D - discountPercent / 100.0D);
        double raw = originalCost * multiplier;

        int discounted = switch (settings.auraSkillsAnvilDiscountRounding()) {
            case "ceil" -> (int) Math.ceil(raw);
            case "round" -> (int) Math.round(raw);
            default -> (int) Math.floor(raw);
        };

        int minimum = Math.max(0, minimumCost);
        if (minimum > 0) {
            discounted = Math.max(minimum, discounted);
        }

        return Math.max(0, discounted);
    }

    private void logAvailableOnce() {
        if (loggedAvailable) {
            return;
        }

        loggedAvailable = true;
        plugin.getLogger().info("AuraSkills integration enabled: applying Traits.ANVIL_DISCOUNT to EnchantStack anvil costs.");
    }

    private void logUnavailableOnce(String message) {
        if (loggedUnavailable) {
            return;
        }

        loggedUnavailable = true;
        plugin.getLogger().info(message);
    }

    private void logFailure(EnchantStackSettings settings, Throwable throwable) {
        if (settings == null || !settings.debugEnabled()) {
            return;
        }

        long now = System.currentTimeMillis();
        if (now - lastFailureLogMillis < 10_000L) {
            return;
        }

        lastFailureLogMillis = now;
        plugin.getLogger().warning("Failed to read AuraSkills anvil discount through the API: "
                + throwable.getClass().getSimpleName() + ": " + throwable.getMessage());
    }
}
