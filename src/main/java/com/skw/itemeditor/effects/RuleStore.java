package com.skw.itemeditor.effects;

import com.skw.itemeditor.ItemEditorPlugin;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

/** Reads and writes effect rules in the item's persistent data. */
public final class RuleStore {
    private RuleStore() {}

    private static NamespacedKey key;

    public static void init(ItemEditorPlugin plugin) {
        key = new NamespacedKey(plugin, "effects");
    }

    public static List<EffectRule> read(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return new ArrayList<>();
        ItemMeta meta = item.getItemMeta();
        return meta == null ? new ArrayList<>() : read(meta);
    }

    public static List<EffectRule> read(ItemMeta meta) {
        List<EffectRule> out = new ArrayList<>();
        String s = meta.getPersistentDataContainer().get(key, PersistentDataType.STRING);
        if (s == null || s.isEmpty()) return out;
        for (String part : s.split("\\|")) {
            EffectRule r = EffectRule.parse(part);
            if (r != null) out.add(r);
        }
        return out;
    }

    public static void write(ItemMeta meta, List<EffectRule> rules) {
        if (rules.isEmpty()) {
            meta.getPersistentDataContainer().remove(key);
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (EffectRule r : rules) {
            if (sb.length() > 0) sb.append('|');
            sb.append(r.serialize());
        }
        meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, sb.toString());
    }
}
