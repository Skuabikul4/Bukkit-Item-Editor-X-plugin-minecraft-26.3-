package com.skw.itemeditor;

import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/** Attribute modifiers created by this plugin use the plugin's namespace so they can be told apart. */
public final class AttributeHelper {
    private AttributeHelper() {}

    public static String ns(ItemEditorPlugin plugin) {
        return plugin.getName().toLowerCase(Locale.ROOT);
    }

    private static boolean isOurs(ItemEditorPlugin plugin, AttributeModifier m) {
        return ns(plugin).equals(m.getKey().getNamespace());
    }

    public static List<AttributeModifier> ours(ItemEditorPlugin plugin, ItemMeta meta, Attribute attr) {
        List<AttributeModifier> out = new ArrayList<>();
        Collection<AttributeModifier> all = meta.getAttributeModifiers(attr);
        if (all != null) {
            for (AttributeModifier m : all) if (isOurs(plugin, m)) out.add(m);
        }
        return out;
    }

    public static AttributeModifier first(ItemEditorPlugin plugin, ItemMeta meta, Attribute attr) {
        List<AttributeModifier> l = ours(plugin, meta, attr);
        return l.isEmpty() ? null : l.get(0);
    }

    /** Removes every modifier of this plugin for that attribute, keeping the ones from other sources. */
    public static void strip(ItemEditorPlugin plugin, ItemMeta meta, Attribute attr) {
        Collection<AttributeModifier> all = meta.getAttributeModifiers(attr);
        if (all == null || all.isEmpty()) return;
        List<AttributeModifier> keep = new ArrayList<>();
        boolean removedAny = false;
        for (AttributeModifier m : all) {
            if (isOurs(plugin, m)) removedAny = true;
            else keep.add(m);
        }
        if (!removedAny) return;
        meta.removeAttributeModifier(attr);
        for (AttributeModifier m : keep) meta.addAttributeModifier(attr, m);
    }

    /** Adds one modifier. Throws IllegalArgumentException when the same key already exists. */
    public static void add(ItemEditorPlugin plugin, ItemMeta meta, Attribute attr, double amount,
                           AttributeModifier.Operation op, EquipmentSlotGroup slot) {
        String path = Util.shortKey(attr).replaceAll("[^a-z0-9/._-]", "_")
                + "_" + Util.slotName(slot) + "_" + Util.opName(op);
        NamespacedKey key = new NamespacedKey(plugin, path);
        meta.addAttributeModifier(attr, new AttributeModifier(key, amount, op, slot));
    }

    /** Replaces the plugin's modifiers for the attribute with a single one. */
    public static void set(ItemEditorPlugin plugin, ItemMeta meta, Attribute attr, double amount,
                           AttributeModifier.Operation op, EquipmentSlotGroup slot) {
        strip(plugin, meta, attr);
        add(plugin, meta, attr, amount, op, slot);
    }

    public static String num(double d) {
        if (d == Math.rint(d) && Math.abs(d) < 1e12) return String.valueOf((long) d);
        return String.valueOf(Math.round(d * 1000.0) / 1000.0);
    }
}
