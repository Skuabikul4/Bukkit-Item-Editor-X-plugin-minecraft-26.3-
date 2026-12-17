package com.skw.itemeditor;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Which items an enchantment normally belongs to: icon for the menu and the list shown in its tooltip. */
public final class EnchantInfo {
    private EnchantInfo() {}

    private static final Map<String, Material> ICONS = new HashMap<>();
    private static final List<Material> CANDIDATES = new ArrayList<>();
    private static final Map<String, List<Material>> CACHE = new HashMap<>();

    private static void icon(Material m, String... keys) {
        for (String k : keys) ICONS.put(k, m);
    }

    private static Material optional(String name, Material fallback) {
        Material m = Material.getMaterial(name);
        return m == null ? fallback : m;
    }

    static {
        icon(Material.IRON_SWORD, "sharpness", "smite", "bane_of_arthropods", "knockback", "fire_aspect",
                "looting", "sweeping_edge");
        icon(Material.IRON_PICKAXE, "efficiency", "silk_touch", "fortune");
        icon(Material.SHIELD, "unbreaking");
        icon(Material.EXPERIENCE_BOTTLE, "mending");
        icon(Material.BOW, "power", "punch", "flame", "infinity");
        icon(Material.CROSSBOW, "quick_charge", "multishot", "piercing");
        icon(Material.TRIDENT, "loyalty", "impaling", "riptide", "channeling");
        icon(Material.MACE, "density", "breach", "wind_burst");
        icon(Material.FISHING_ROD, "luck_of_the_sea", "lure");
        icon(Material.IRON_HELMET, "respiration", "aqua_affinity", "binding_curse");
        icon(Material.IRON_CHESTPLATE, "protection", "fire_protection", "blast_protection",
                "projectile_protection", "thorns");
        icon(Material.IRON_LEGGINGS, "swift_sneak");
        icon(Material.IRON_BOOTS, "feather_falling", "depth_strider", "frost_walker", "soul_speed");
        icon(Material.ENDER_PEARL, "vanishing_curse");
        icon(optional("IRON_SPEAR", Material.TRIDENT), "lunge");

        for (Material m : new Material[]{
                Material.IRON_SWORD, Material.IRON_AXE, Material.IRON_PICKAXE, Material.IRON_SHOVEL,
                Material.IRON_HOE, Material.BOW, Material.CROSSBOW, Material.TRIDENT, Material.MACE,
                Material.FISHING_ROD, Material.SHIELD, Material.IRON_HELMET, Material.IRON_CHESTPLATE,
                Material.IRON_LEGGINGS, Material.IRON_BOOTS, Material.ELYTRA, Material.SHEARS,
                Material.FLINT_AND_STEEL, Material.CARROT_ON_A_STICK, Material.BRUSH,
                optional("IRON_SPEAR", Material.TRIDENT)}) {
            if (!CANDIDATES.contains(m)) CANDIDATES.add(m);
        }
    }

    /** Preferred icon: the typical item of the enchantment, or the first matching candidate, or a book. */
    public static Material icon(Enchantment e) {
        Material m = ICONS.get(Util.shortKey(e).toLowerCase(Locale.ROOT));
        if (m != null) return m;
        List<Material> list = items(e);
        return list.isEmpty() ? Material.ENCHANTED_BOOK : list.get(0);
    }

    /** Items from a list of common tools/weapons/armor that this enchantment can be applied to. */
    public static List<Material> items(Enchantment e) {
        String key = Util.keyOf(e);
        List<Material> cached = CACHE.get(key);
        if (cached != null) return cached;
        List<Material> out = new ArrayList<>();
        for (Material m : CANDIDATES) {
            try {
                if (e.canEnchantItem(new ItemStack(m))) out.add(m);
            } catch (Exception ignored) {
                // skip candidates this server cannot build
            }
        }
        CACHE.put(key, out);
        return out;
    }

    /** True when the enchantment fits so many items that listing them is pointless. */
    public static boolean anyItem(Enchantment e) {
        return items(e).size() >= 14;
    }
}
