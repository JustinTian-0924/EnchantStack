package basementhost.randomchad.integration;

import basementhost.randomchad.EnchantStackPlugin;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.UUID;

public final class AuraSkillsEnchantingXpIntegration {

    private static final String AURASKILLS_PLUGIN_NAME = "AuraSkills";
    private static final String API_CLASS = "dev.aurelium.auraskills.api.AuraSkillsApi";
    private static final String SKILLS_CLASS = "dev.aurelium.auraskills.api.skill.Skills";
    private static final String SKILL_CLASS = "dev.aurelium.auraskills.api.skill.Skill";
    private static final String SKILL_NAME = "ENCHANTING";

    private final EnchantStackPlugin plugin;
    private boolean loggedAvailable;
    private boolean loggedUnavailable;
    private long lastFailureLogMillis;

    public AuraSkillsEnchantingXpIntegration(EnchantStackPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean grantEnchantingXp(Player player, double amount, boolean rawApi) {
        if (player == null || amount <= 0.0D) {
            return false;
        }

        if (!plugin.getConfig().getBoolean("integrations.auraskills.enabled", true)
                || !plugin.getConfig().getBoolean("integrations.auraskills.enchanting-xp.enabled", true)) {
            return false;
        }

        Plugin auraSkills = plugin.getServer().getPluginManager().getPlugin(AURASKILLS_PLUGIN_NAME);
        if (auraSkills == null || !auraSkills.isEnabled()) {
            logUnavailableOnce("AuraSkills is not loaded; enchanting XP integration is inactive.");
            return false;
        }

        try {
            grant(player, amount, rawApi, auraSkills);
            logAvailableOnce();
            return true;
        } catch (ReflectiveOperationException | LinkageError | IllegalStateException exception) {
            logFailure(exception);
            return false;
        }
    }

    private void grant(Player player, double amount, boolean rawApi, Plugin auraSkillsPlugin)
            throws ReflectiveOperationException {
        ClassLoader classLoader = auraSkillsPlugin.getClass().getClassLoader();

        Class<?> apiClass = Class.forName(API_CLASS, true, classLoader);
        Object api = apiClass.getMethod("get").invoke(null);

        Method getUser = apiClass.getMethod("getUser", UUID.class);
        Object user = getUser.invoke(api, player.getUniqueId());
        if (user == null) {
            return;
        }

        try {
            Method isLoaded = user.getClass().getMethod("isLoaded");
            Object loaded = isLoaded.invoke(user);
            if (loaded instanceof Boolean bool && !bool) {
                return;
            }
        } catch (NoSuchMethodException ignored) {
            // Keep compatibility with API variants that do not expose isLoaded().
        }

        Class<?> skillClass = Class.forName(SKILL_CLASS, true, classLoader);
        Class<?> skillsClass = Class.forName(SKILLS_CLASS, true, classLoader);
        Object enchantingSkill = enumValue(skillsClass, SKILL_NAME);

        String methodName = rawApi ? "addSkillXpRaw" : "addSkillXp";
        Method addXp = findAddXpMethod(user.getClass(), methodName, skillClass);
        addXp.invoke(user, enchantingSkill, amount);
    }

    private Method findAddXpMethod(Class<?> userClass, String methodName, Class<?> skillClass)
            throws NoSuchMethodException {
        try {
            return userClass.getMethod(methodName, skillClass, double.class);
        } catch (NoSuchMethodException ignored) {
            // Fall through to a more tolerant method search for API implementation classes.
        }

        for (Method method : userClass.getMethods()) {
            if (!method.getName().equals(methodName) || method.getParameterCount() != 2) {
                continue;
            }

            Class<?>[] parameterTypes = method.getParameterTypes();
            boolean skillMatches = parameterTypes[0].isAssignableFrom(skillClass)
                    || skillClass.isAssignableFrom(parameterTypes[0]);
            boolean amountMatches = parameterTypes[1] == double.class
                    || parameterTypes[1] == Double.class;

            if (skillMatches && amountMatches) {
                return method;
            }
        }

        throw new NoSuchMethodException(userClass.getName() + "#" + methodName + "(Skill,double)");
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private Object enumValue(Class<?> enumClass, String name) {
        return Enum.valueOf((Class) enumClass.asSubclass(Enum.class), name);
    }

    private void logAvailableOnce() {
        if (loggedAvailable) {
            return;
        }
        loggedAvailable = true;
        plugin.getLogger().info("AuraSkills integration enabled: adding Enchanting XP for EnchantStack anvil results.");
    }

    private void logUnavailableOnce(String message) {
        if (loggedUnavailable) {
            return;
        }
        loggedUnavailable = true;
        plugin.getLogger().info(message);
    }

    private void logFailure(Throwable throwable) {
        if (!plugin.getConfig().getBoolean("debug.enabled", false)) {
            return;
        }

        long now = System.currentTimeMillis();
        if (now - lastFailureLogMillis < 10_000L) {
            return;
        }

        lastFailureLogMillis = now;
        plugin.getLogger().warning("Failed to add AuraSkills Enchanting XP through the API: "
                + throwable.getClass().getSimpleName() + ": " + throwable.getMessage());
    }
}
