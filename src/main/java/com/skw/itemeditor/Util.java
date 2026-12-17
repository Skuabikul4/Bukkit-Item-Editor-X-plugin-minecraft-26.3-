package com.skw.itemeditor;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Color;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffectType;

import java.util.List;
import java.util.Locale;

/** Small shared helpers. */
public final class Util {
    private Util() {}

    public static final Material FILLER = Material.BLACK_STAINED_GLASS_PANE;

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final LegacyComponentSerializer LEGACY =
            LegacyComponentSerializer.builder().character('&').hexColors().build();

    public static final List<EquipmentSlotGroup> SLOTS = List.of(
            EquipmentSlotGroup.ANY, EquipmentSlotGroup.MAINHAND, EquipmentSlotGroup.OFFHAND,
            EquipmentSlotGroup.HAND, EquipmentSlotGroup.FEET, EquipmentSlotGroup.LEGS,
            EquipmentSlotGroup.CHEST, EquipmentSlotGroup.HEAD, EquipmentSlotGroup.ARMOR);
    public static final List<String> SLOT_NAMES = List.of(
            "any", "mainhand", "offhand", "hand", "feet", "legs", "chest", "head", "armor");

    // ---------------------------------------------------------------- text

    public static Component noItalic(Component c) {
        return c.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    /** Parses user text: MiniMessage when it contains tags, otherwise &-codes (and &#RRGGBB). */
    public static Component parseUserText(String s) {
        Component c;
        try {
            int lt = s.indexOf('<');
            c = (lt >= 0 && s.indexOf('>', lt) > lt) ? MM.deserialize(s) : LEGACY.deserialize(s);
        } catch (Exception ex) {
            c = Component.text(s);
        }
        return noItalic(c);
    }

    /** Component -> text with &-codes (what the advanced editor shows). */
    public static String toLegacy(Component c) {
        return LEGACY.serialize(c);
    }

    public static String pretty(String s) {
        int i = s.indexOf(':');
        if (i >= 0) s = s.substring(i + 1);
        StringBuilder sb = new StringBuilder();
        for (String w : s.toLowerCase(Locale.ROOT).split("[_/.\\s]+")) {
            if (w.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        return sb.toString();
    }

    /** "minecraft:sharpness" for any registry value. Reflection keeps this independent from API renames. */
    public static String keyOf(Keyed k) {
        try {
            Object o = Keyed.class.getMethod("getKey").invoke(k);
            return o instanceof Key kk ? kk.asString() : String.valueOf(o);
        } catch (Exception ex) {
            try {
                Object o = Class.forName("net.kyori.adventure.key.Keyed").getMethod("key").invoke(k);
                return ((Key) o).asString();
            } catch (Exception e2) {
                return String.valueOf(k);
            }
        }
    }

    /** Key without the "minecraft:" namespace. */
    public static String shortKey(Keyed k) {
        String s = keyOf(k);
        return s.startsWith("minecraft:") ? s.substring("minecraft:".length()) : s;
    }

    /** Item name translated by the client, so each player sees it in their own game language. */
    public static Component itemName(Material m) {
        try {
            return Component.translatable(m.translationKey());
        } catch (Exception ex) {
            return Component.text(pretty(m.name()));
        }
    }

    public static String seconds(int ticks) {
        if (ticks % 20 == 0) return String.valueOf(ticks / 20);
        return String.format(Locale.ROOT, "%.2f", ticks / 20.0);
    }

    // ---------------------------------------------------------------- numbers

    public static Integer parseInt(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return null;
        }
    }

    public static Double parseDouble(String s) {
        try {
            return Double.parseDouble(s.trim().replace(',', '.'));
        } catch (Exception e) {
            return null;
        }
    }

    public static Boolean parseBool(String s) {
        switch (s.trim().toLowerCase(Locale.ROOT)) {
            case "true", "yes", "on", "si", "sí", "1" -> { return Boolean.TRUE; }
            case "false", "no", "off", "0" -> { return Boolean.FALSE; }
            default -> { return null; }
        }
    }

    /** "FF8800" or "#FF8800" -> Color; null when invalid. */
    public static Color parseColor(String s) {
        String h = s.trim();
        if (h.startsWith("#")) h = h.substring(1);
        if (!h.matches("[0-9a-fA-F]{6}")) return null;
        return Color.fromRGB(Integer.parseInt(h, 16));
    }

    public static String hex(Color c) {
        return String.format(Locale.ROOT, "%06X", c.asRGB());
    }

    public static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    // ---------------------------------------------------------------- attributes

    public static String slotName(EquipmentSlotGroup g) {
        int i = SLOTS.indexOf(g);
        return i < 0 ? "any" : SLOT_NAMES.get(i);
    }

    public static EquipmentSlotGroup slotGroup(String name) {
        int i = SLOT_NAMES.indexOf(name.toLowerCase(Locale.ROOT));
        return i < 0 ? null : SLOTS.get(i);
    }

    public static String opName(AttributeModifier.Operation op) {
        return op.name().toLowerCase(Locale.ROOT);
    }

    public static AttributeModifier.Operation parseOp(String s) {
        switch (s.toLowerCase(Locale.ROOT)) {
            case "add_number", "add", "number" -> { return AttributeModifier.Operation.ADD_NUMBER; }
            case "add_scalar", "scalar" -> { return AttributeModifier.Operation.ADD_SCALAR; }
            case "multiply_scalar_1", "multiply", "mult" -> { return AttributeModifier.Operation.MULTIPLY_SCALAR_1; }
            default -> { return null; }
        }
    }

    // ---------------------------------------------------------------- icons

    public static ItemStack icon(Material m, Component name, List<Component> lore) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        if (meta != null) {
            meta.displayName(noItalic(name));
            if (lore != null && !lore.isEmpty()) {
                meta.lore(lore.stream().map(Util::noItalic).toList());
            }
            meta.addItemFlags(ItemFlag.values());
            it.setItemMeta(meta);
        }
        return it;
    }

    public static ItemStack filler() {
        return icon(FILLER, Component.text(" "), null);
    }

    public static ItemStack potionIcon(PotionEffectType type, Component name, List<Component> lore) {
        ItemStack it = icon(Material.POTION, name, lore);
        try {
            if (type != null && it.getItemMeta() instanceof PotionMeta pm) {
                Color c = type.getColor();
                pm.setColor(c);
                it.setItemMeta(pm);
            }
        } catch (Exception ignored) {
            // colour is cosmetic only
        }
        return it;
    }
}
