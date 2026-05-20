package basementhost.randomchad.model;

import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class MergeResult {

    private final ItemStack item;
    private final boolean changed;
    private final int addedLevels;
    private final int appliedEnchantments;
    private final List<MergeChange> changes;
    private final List<String> skippedReasons;

    public MergeResult(
            ItemStack item,
            boolean changed,
            int addedLevels,
            int appliedEnchantments,
            List<MergeChange> changes,
            List<String> skippedReasons
    ) {
        this.item = item;
        this.changed = changed;
        this.addedLevels = addedLevels;
        this.appliedEnchantments = appliedEnchantments;
        this.changes = Collections.unmodifiableList(new ArrayList<>(changes));
        this.skippedReasons = Collections.unmodifiableList(new ArrayList<>(skippedReasons));
    }

    public static MergeResult noChange(ItemStack item) {
        return new MergeResult(item, false, 0, 0, List.of(), List.of());
    }

    public ItemStack item() {
        return item;
    }

    public boolean changed() {
        return changed;
    }

    public int addedLevels() {
        return addedLevels;
    }

    public int appliedEnchantments() {
        return appliedEnchantments;
    }

    public List<MergeChange> changes() {
        return changes;
    }

    public List<String> skippedReasons() {
        return skippedReasons;
    }
}
