package com.skw.itemeditor;

import com.skw.itemeditor.effects.EffectRule;
import com.skw.itemeditor.effects.RuleStore;
import com.skw.itemeditor.effects.Trigger;
import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The "advanced editor" text format: the whole item described in one block of text.
 * <pre>
 * name: &amp;c&amp;lPOWERFUL SWORD
 * enchants: sharpness 10, unbreaking 10
 * lore:
 * &amp;7line one
 * &amp;7line two
 * </pre>
 * A key that is absent leaves that part of the item untouched; a key with an empty value clears it.
 */
public final class ItemScript {
    private ItemScript() {}

    public static final List<String> KEYS = List.of(
            "material", "amount", "name", "lore", "enchants", "flags", "unbreakable", "glint",
            "rarity", "durability", "maxstack", "custommodeldata", "color", "base_potion", "effects",
            "attributes", "action_effects");

    private static final Pattern KEYLINE = Pattern.compile("^\\s*([A-Za-z_]+)\\s*:(.*)$");

    public record Result(ItemStack item, List<Component> errors) {}

    // ================================================================== export

    public static String export(ItemEditorPlugin plugin, ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        StringBuilder sb = new StringBuilder();
        sb.append("material: ").append(item.getType().name()).append('\n');
        sb.append("amount: ").append(item.getAmount()).append('\n');

        sb.append("name: ");
        if (meta != null && meta.hasDisplayName() && meta.displayName() != null) {
            sb.append(Util.toLegacy(meta.displayName()));
        }
        sb.append('\n');

        sb.append("lore:\n");
        if (meta != null && meta.lore() != null) {
            for (Component c : meta.lore()) sb.append(Util.toLegacy(c)).append('\n');
        }

        List<String> ench = new ArrayList<>();
        if (meta instanceof EnchantmentStorageMeta esm) {
            esm.getStoredEnchants().forEach((e, l) -> ench.add(Util.shortKey(e) + " " + l));
        } else if (meta != null) {
            meta.getEnchants().forEach((e, l) -> ench.add(Util.shortKey(e) + " " + l));
        }
        sb.append("enchants: ").append(String.join(", ", ench)).append('\n');

        List<String> flags = new ArrayList<>();
        if (meta != null) for (ItemFlag f : meta.getItemFlags()) flags.add(f.name().toLowerCase(Locale.ROOT));
        if (meta != null && ItemFrameSupport.appliesTo(item.getType()) && ItemFrameSupport.isInvisible(meta)) {
            flags.add("invisible");
        }
        sb.append("flags: ").append(String.join(", ", flags)).append('\n');

        sb.append("unbreakable: ").append(meta != null && meta.isUnbreakable()).append('\n');

        String glint = "default";
        if (meta != null && meta.hasEnchantmentGlintOverride()) {
            glint = String.valueOf(meta.getEnchantmentGlintOverride());
        }
        sb.append("glint: ").append(glint).append('\n');

        sb.append("rarity: ").append(meta != null && meta.hasRarity()
                ? meta.getRarity().name().toLowerCase(Locale.ROOT) : "default").append('\n');

        if (meta instanceof Damageable d) {
            int max = d.hasMaxDamage() ? d.getMaxDamage() : item.getType().getMaxDurability();
            if (max > 0) sb.append("durability: ").append(Math.max(0, max - d.getDamage())).append('\n');
        }

        sb.append("maxstack: ").append(meta != null && meta.hasMaxStackSize()
                ? String.valueOf(meta.getMaxStackSize()) : "default").append('\n');

        List<String> cmd = new ArrayList<>();
        if (meta != null && meta.hasCustomModelDataComponent()) {
            for (Float f : meta.getCustomModelDataComponent().getFloats()) cmd.add(AttributeHelper.num(f));
        }
        sb.append("custommodeldata: ").append(String.join(", ", cmd)).append('\n');

        if (meta instanceof PotionMeta pm) {
            sb.append("color: ").append(pm.hasColor() && pm.getColor() != null ? Util.hex(pm.getColor()) : "").append('\n');
            sb.append("base_potion: ").append(pm.hasBasePotionType() && pm.getBasePotionType() != null
                    ? Util.shortKey(pm.getBasePotionType()) : "").append('\n');
            sb.append("effects:\n");
            for (PotionEffect pe : pm.getCustomEffects()) {
                sb.append(Util.shortKey(pe.getType())).append(' ').append(pe.getAmplifier() + 1)
                        .append(" duration=").append(Util.seconds(pe.getDuration()))
                        .append(" particles=").append(pe.hasParticles()).append('\n');
            }
        } else if (meta instanceof LeatherArmorMeta lm) {
            sb.append("color: ").append(lm.getColor() == null ? "" : Util.hex(lm.getColor())).append('\n');
        }

        sb.append("attributes:\n");
        if (meta != null) {
            for (Attribute a : Registry.ATTRIBUTE) {
                for (AttributeModifier m : AttributeHelper.ours(plugin, meta, a)) {
                    sb.append(Util.shortKey(a)).append(' ').append(AttributeHelper.num(m.getAmount())).append(' ')
                            .append(Util.opName(m.getOperation())).append(' ')
                            .append(Util.slotName(m.getSlotGroup())).append('\n');
                }
            }
        }

        sb.append("action_effects:\n");
        for (EffectRule r : RuleStore.read(item)) {
            sb.append(r.trigger.key()).append(' ').append(r.effectKey.replace("minecraft:", ""))
                    .append(' ').append(r.amplifier + 1)
                    .append(" duration=").append(Util.seconds(r.durationTicks))
                    .append(" chance=").append(r.chance)
                    .append(" cooldown=").append(Util.seconds(r.cooldownTicks))
                    .append(" particles=").append(r.particles).append('\n');
        }
        return sb.toString();
    }

    // ================================================================== parsing

    private static Map<String, List<String>> parse(String text) {
        Map<String, List<String>> out = new LinkedHashMap<>();
        List<String> cur = null;
        for (String raw : text.split("\\R", -1)) {
            Matcher m = KEYLINE.matcher(raw);
            if (m.matches() && KEYS.contains(m.group(1).toLowerCase(Locale.ROOT))) {
                String key = m.group(1).toLowerCase(Locale.ROOT);
                cur = new ArrayList<>();
                out.put(key, cur);
                String rest = m.group(2);
                if (rest.startsWith(" ")) rest = rest.substring(1);
                if (!rest.isBlank()) cur.add(key.equals("lore") ? rest : rest.strip());
            } else if (cur != null) {
                cur.add(raw);
            }
        }
        return out;
    }

    private static String first(List<String> lines) {
        for (String s : lines) if (!s.isBlank()) return s.strip();
        return "";
    }

    /** Non-empty entries split by new lines, ';' and optionally ','. */
    private static List<String> entries(List<String> lines, boolean commas) {
        List<String> out = new ArrayList<>();
        for (String line : lines) {
            for (String part : line.split(commas ? "[;,]" : ";")) {
                if (!part.isBlank()) out.add(part.strip());
            }
        }
        return out;
    }

    private static NamespacedKey nk(String s) {
        s = s.toLowerCase(Locale.ROOT).trim();
        if (!s.contains(":")) s = "minecraft:" + s;
        return NamespacedKey.fromString(s);
    }

    private static Attribute attribute(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        for (String prefix : new String[]{"", "generic.", "generic_", "player.", "player_", "zombie.", "zombie_"}) {
            if (!prefix.isEmpty() && !n.startsWith(prefix)) continue;
            NamespacedKey k = nk(prefix.isEmpty() ? n : n.substring(prefix.length()));
            Attribute a = k == null ? null : Registry.ATTRIBUTE.get(k);
            if (a != null) return a;
        }
        return null;
    }

    // ================================================================== apply

    public static Result apply(ItemEditorPlugin plugin, Player p, ItemStack original, String text) {
        Lang L = plugin.lang();
        List<Component> errors = new ArrayList<>();
        Map<String, List<String>> blocks = parse(text);
        ItemStack work = original.clone();

        // material first, because it can change which meta type the item has
        if (blocks.containsKey("material")) {
            String v = first(blocks.get("material"));
            if (!v.isEmpty()) {
                Material m = Material.matchMaterial(v);
                if (m == null || !m.isItem() || m.isAir()) {
                    errors.add(L.c(p, "err.material", "value", v));
                } else if (m != work.getType()) {
                    try {
                        work = work.withType(m);
                    } catch (Exception ex) {
                        errors.add(L.c(p, "err.material", "value", v));
                    }
                }
            }
        }

        if (blocks.containsKey("amount")) {
            String v = first(blocks.get("amount"));
            Integer n = Util.parseInt(v);
            if (n == null) errors.add(L.c(p, "err.number", "field", "amount", "value", v));
            else work.setAmount(Util.clamp(n, 1, Math.max(1, work.getMaxStackSize())));
        }

        ItemMeta meta = work.getItemMeta();
        if (meta == null) return new Result(work, errors);

        // ---- name
        if (blocks.containsKey("name")) {
            String v = first(blocks.get("name"));
            meta.displayName(v.isEmpty() ? null : Util.parseUserText(v));
        }

        // ---- lore
        if (blocks.containsKey("lore")) {
            List<String> lines = new ArrayList<>(blocks.get("lore"));
            while (!lines.isEmpty() && lines.get(lines.size() - 1).isBlank()) lines.remove(lines.size() - 1);
            if (lines.isEmpty()) {
                meta.lore(null);
            } else {
                List<Component> lore = new ArrayList<>();
                for (String s : lines) lore.add(Util.parseUserText(s));
                meta.lore(lore);
            }
        }

        // ---- enchants
        if (blocks.containsKey("enchants")) {
            boolean unsafe = plugin.settings().unsafeEnchants();
            boolean book = meta instanceof EnchantmentStorageMeta;
            if (meta instanceof EnchantmentStorageMeta esm) {
                for (Enchantment e : new ArrayList<>(esm.getStoredEnchants().keySet())) esm.removeStoredEnchant(e);
            } else {
                for (Enchantment e : new ArrayList<>(meta.getEnchants().keySet())) meta.removeEnchant(e);
            }
            for (String entry : entries(blocks.get("enchants"), true)) {
                String[] t = entry.split("[\\s=]+");
                NamespacedKey k = nk(t[0]);
                Enchantment en = k == null ? null : Registry.ENCHANTMENT.get(k);
                if (en == null) {
                    errors.add(L.c(p, "err.enchant", "value", t[0]));
                    continue;
                }
                int lvl = 1;
                if (t.length > 1) {
                    Integer n = Util.parseInt(t[1]);
                    if (n == null) {
                        errors.add(L.c(p, "err.number", "field", t[0], "value", t[1]));
                        continue;
                    }
                    lvl = n;
                }
                if (lvl <= 0) continue;
                if (!unsafe) {
                    if (lvl > en.getMaxLevel()) {
                        errors.add(L.c(p, "err.enchant-level", "value", t[0], "max", en.getMaxLevel()));
                        continue;
                    }
                    if (!book && !en.canEnchantItem(work)) {
                        errors.add(L.c(p, "err.enchant-item", "value", t[0]));
                        continue;
                    }
                }
                lvl = Math.min(lvl, 255);
                if (meta instanceof EnchantmentStorageMeta esm) esm.addStoredEnchant(en, lvl, true);
                else meta.addEnchant(en, lvl, true);
            }
        }

        // ---- flags (plus the special "invisible" flag of item frames)
        if (blocks.containsKey("flags")) {
            meta.removeItemFlags(ItemFlag.values());
            ItemFrameSupport.setInvisible(meta, false);
            for (String s : entries(blocks.get("flags"), true)) {
                for (String tok : s.split("\\s+")) {
                    if (tok.equalsIgnoreCase("invisible")) {
                        if (ItemFrameSupport.appliesTo(work.getType())) ItemFrameSupport.setInvisible(meta, true);
                        else errors.add(L.c(p, "err.invisible"));
                        continue;
                    }
                    ItemFlag f = parseFlag(tok);
                    if (f == null) errors.add(L.c(p, "err.flag", "value", tok));
                    else meta.addItemFlags(f);
                }
            }
        }

        // ---- simple values
        if (blocks.containsKey("unbreakable")) {
            String v = first(blocks.get("unbreakable"));
            Boolean b = v.isEmpty() ? Boolean.FALSE : Util.parseBool(v);
            if (b == null) errors.add(L.c(p, "err.bool", "field", "unbreakable", "value", v));
            else meta.setUnbreakable(b);
        }

        if (blocks.containsKey("glint")) {
            String v = first(blocks.get("glint"));
            if (v.isEmpty() || v.equalsIgnoreCase("default")) {
                meta.setEnchantmentGlintOverride(null);
            } else {
                Boolean b = Util.parseBool(v);
                if (b == null) errors.add(L.c(p, "err.bool", "field", "glint", "value", v));
                else meta.setEnchantmentGlintOverride(b);
            }
        }

        if (blocks.containsKey("rarity")) {
            String v = first(blocks.get("rarity"));
            if (v.isEmpty() || v.equalsIgnoreCase("default")) {
                meta.setRarity(null);
            } else {
                try {
                    meta.setRarity(ItemRarity.valueOf(v.toUpperCase(Locale.ROOT)));
                } catch (IllegalArgumentException ex) {
                    errors.add(L.c(p, "err.rarity", "value", v));
                }
            }
        }

        if (blocks.containsKey("durability")) {
            String v = first(blocks.get("durability"));
            if (meta instanceof Damageable d) {
                int max = d.hasMaxDamage() ? d.getMaxDamage() : work.getType().getMaxDurability();
                if (v.isEmpty()) {
                    d.setDamage(0);
                } else {
                    Integer n = Util.parseInt(v);
                    if (n == null) errors.add(L.c(p, "err.number", "field", "durability", "value", v));
                    else d.setDamage(Util.clamp(max - Math.max(0, n), 0, Math.max(0, max)));
                }
            } else if (!v.isEmpty()) {
                errors.add(L.c(p, "err.no-durability"));
            }
        }

        if (blocks.containsKey("maxstack")) {
            String v = first(blocks.get("maxstack"));
            if (v.isEmpty() || v.equalsIgnoreCase("default")) {
                meta.setMaxStackSize(null);
            } else {
                Integer n = Util.parseInt(v);
                if (n == null) errors.add(L.c(p, "err.number", "field", "maxstack", "value", v));
                else meta.setMaxStackSize(Util.clamp(n, 1, 99));
            }
        }

        if (blocks.containsKey("custommodeldata")) {
            List<String> raw = entries(blocks.get("custommodeldata"), true);
            if (raw.isEmpty()) {
                meta.setCustomModelDataComponent(null);
            } else {
                List<Float> floats = new ArrayList<>();
                boolean ok = true;
                for (String s : raw) {
                    Double d = Util.parseDouble(s);
                    if (d == null) {
                        errors.add(L.c(p, "err.number", "field", "custommodeldata", "value", s));
                        ok = false;
                    } else {
                        floats.add(d.floatValue());
                    }
                }
                if (ok) {
                    CustomModelDataComponent c = meta.getCustomModelDataComponent();
                    c.setFloats(floats);
                    meta.setCustomModelDataComponent(c);
                }
            }
        }

        // ---- colour (potions, tipped arrows, leather armor)
        if (blocks.containsKey("color")) {
            String v = first(blocks.get("color"));
            Color c = v.isEmpty() ? null : Util.parseColor(v);
            if (!v.isEmpty() && c == null) {
                errors.add(L.c(p, "err.color", "value", v));
            } else if (meta instanceof PotionMeta pm) {
                pm.setColor(c);
            } else if (meta instanceof LeatherArmorMeta lm) {
                lm.setColor(c);
            } else if (!v.isEmpty()) {
                errors.add(L.c(p, "err.no-color"));
            }
        }

        // ---- base potion type: it can only be cleared or kept
        if (blocks.containsKey("base_potion")) {
            String v = first(blocks.get("base_potion"));
            if (meta instanceof PotionMeta pm) {
                String cur = pm.hasBasePotionType() && pm.getBasePotionType() != null
                        ? Util.shortKey(pm.getBasePotionType()) : "";
                if (v.isEmpty()) pm.setBasePotionType(null);
                else if (!v.equalsIgnoreCase(cur) && !v.equalsIgnoreCase("minecraft:" + cur)) {
                    errors.add(L.c(p, "err.base-potion", "value", v));
                }
            } else if (!v.isEmpty()) {
                errors.add(L.c(p, "err.no-potion"));
            }
        }

        // ---- potion effects (what the potion / arrow gives)
        if (blocks.containsKey("effects")) {
            List<String> lines = entries(blocks.get("effects"), false);
            if (meta instanceof PotionMeta pm) {
                pm.clearCustomEffects();
                int maxLevel = plugin.getConfig().getInt("max-effect-level", 255);
                for (String line : lines) {
                    PotionEffect pe = parsePotionEffect(plugin, p, line, maxLevel, errors);
                    if (pe != null) pm.addCustomEffect(pe, true);
                }
            } else if (!lines.isEmpty()) {
                errors.add(L.c(p, "err.no-potion"));
            }
        }

        // ---- attributes
        if (blocks.containsKey("attributes")) {
            for (Attribute a : Registry.ATTRIBUTE) AttributeHelper.strip(plugin, meta, a);
            for (String line : entries(blocks.get("attributes"), false)) {
                String[] t = line.split("\\s+");
                Attribute a = attribute(t[0]);
                if (a == null) {
                    errors.add(L.c(p, "err.attribute", "value", t[0]));
                    continue;
                }
                if (t.length < 2) {
                    errors.add(L.c(p, "err.attribute-format", "value", line));
                    continue;
                }
                Double amount = Util.parseDouble(t[1]);
                if (amount == null) {
                    errors.add(L.c(p, "err.number", "field", t[0], "value", t[1]));
                    continue;
                }
                AttributeModifier.Operation op = AttributeModifier.Operation.ADD_NUMBER;
                EquipmentSlotGroup slot = EquipmentSlotGroup.ANY;
                boolean bad = false;
                for (int i = 2; i < t.length; i++) {
                    AttributeModifier.Operation o = Util.parseOp(t[i]);
                    EquipmentSlotGroup g = Util.slotGroup(t[i]);
                    if (o != null) op = o;
                    else if (g != null) slot = g;
                    else {
                        errors.add(L.c(p, "err.attribute-extra", "value", t[i]));
                        bad = true;
                    }
                }
                if (bad) continue;
                try {
                    AttributeHelper.add(plugin, meta, a, amount, op, slot);
                } catch (IllegalArgumentException ex) {
                    errors.add(L.c(p, "err.attribute-duplicate", "value", line));
                }
            }
        }

        // ---- effects triggered by actions (hit, hold, wear, interact...)
        if (blocks.containsKey("action_effects")) {
            List<String> lines = entries(blocks.get("action_effects"), false);
            if (!lines.isEmpty() && !p.hasPermission("itemeditor.effects")) {
                errors.add(L.c(p, "err.effects-permission"));
            } else {
                List<EffectRule> rules = new ArrayList<>();
                int maxRules = plugin.getConfig().getInt("max-rules-per-item", 27);
                int maxLevel = plugin.getConfig().getInt("max-effect-level", 255);
                for (String line : lines) {
                    EffectRule r = parseRule(plugin, p, line, maxLevel, errors);
                    if (r != null) rules.add(r);
                }
                if (rules.size() > maxRules) {
                    errors.add(L.c(p, "err.too-many-rules", "max", maxRules));
                } else {
                    RuleStore.write(meta, rules);
                }
            }
        }

        work.setItemMeta(meta);
        return new Result(work, errors);
    }

    private static ItemFlag parseFlag(String tok) {
        String u = tok.trim().toUpperCase(Locale.ROOT);
        for (String candidate : new String[]{u, "HIDE_" + u}) {
            try {
                return ItemFlag.valueOf(candidate);
            } catch (IllegalArgumentException ignored) {
                // try next
            }
        }
        return null;
    }

    private static PotionEffect parsePotionEffect(ItemEditorPlugin plugin, Player p, String line, int maxLevel,
                                                  List<Component> errors) {
        Lang L = plugin.lang();
        String[] t = line.trim().split("\\s+");
        NamespacedKey k = nk(t[0]);
        PotionEffectType type = k == null ? null : Registry.EFFECT.get(k);
        if (type == null) {
            errors.add(L.c(p, "err.effect", "value", t[0]));
            return null;
        }
        int amp = 0;
        int dur = 600;
        boolean particles = true;
        int idx = 1;
        if (t.length > 1 && !t[1].contains("=")) {
            Integer lv = Util.parseInt(t[1]);
            if (lv == null) {
                errors.add(L.c(p, "err.number", "field", "level", "value", t[1]));
                return null;
            }
            amp = Util.clamp(lv, 1, Math.max(1, maxLevel)) - 1;
            idx = 2;
        }
        for (; idx < t.length; idx++) {
            String[] kv = t[idx].split("=", 2);
            if (kv.length < 2) {
                errors.add(L.c(p, "err.effect-extra", "value", t[idx]));
                continue;
            }
            String name = kv[0].toLowerCase(Locale.ROOT);
            if (name.equals("duration")) {
                Double d = Util.parseDouble(kv[1]);
                if (d == null || d <= 0) errors.add(L.c(p, "err.number", "field", name, "value", kv[1]));
                else dur = (int) Math.max(1, Math.min(1_728_000L, Math.round(d * 20.0)));
            } else if (name.equals("particles")) {
                Boolean b = Util.parseBool(kv[1]);
                if (b == null) errors.add(L.c(p, "err.bool", "field", name, "value", kv[1]));
                else particles = b;
            } else {
                errors.add(L.c(p, "err.effect-extra", "value", t[idx]));
            }
        }
        return new PotionEffect(type, dur, amp, false, particles, true);
    }

    private static EffectRule parseRule(ItemEditorPlugin plugin, Player p, String line, int maxLevel,
                                        List<Component> errors) {
        Lang L = plugin.lang();
        String[] t = line.trim().split("\\s+");
        if (t.length < 2) {
            errors.add(L.c(p, "err.effect-format", "value", line));
            return null;
        }
        Trigger tr = Trigger.parse(t[0]);
        if (tr == null) {
            errors.add(L.c(p, "err.trigger", "value", t[0]));
            return null;
        }
        NamespacedKey k = nk(t[1]);
        PotionEffectType type = k == null ? null : Registry.EFFECT.get(k);
        if (type == null) {
            errors.add(L.c(p, "err.effect", "value", t[1]));
            return null;
        }
        EffectRule r = new EffectRule();
        r.trigger = tr;
        r.effectKey = Util.keyOf(type);
        int idx = 2;
        if (t.length > 2 && !t[2].contains("=")) {
            Integer lv = Util.parseInt(t[2]);
            if (lv == null) {
                errors.add(L.c(p, "err.number", "field", "level", "value", t[2]));
                return null;
            }
            r.amplifier = Util.clamp(lv, 1, Math.max(1, maxLevel)) - 1;
            idx = 3;
        }
        for (; idx < t.length; idx++) {
            String[] kv = t[idx].split("=", 2);
            if (kv.length < 2) {
                errors.add(L.c(p, "err.effect-extra", "value", t[idx]));
                continue;
            }
            String name = kv[0].toLowerCase(Locale.ROOT);
            switch (name) {
                case "duration", "cooldown" -> {
                    Double d = Util.parseDouble(kv[1]);
                    if (d == null || d < 0) {
                        errors.add(L.c(p, "err.number", "field", name, "value", kv[1]));
                    } else {
                        int ticks = (int) Math.min(1_728_000L, Math.round(d * 20.0));
                        if (name.equals("duration")) r.durationTicks = Math.max(1, ticks);
                        else r.cooldownTicks = ticks;
                    }
                }
                case "chance" -> {
                    Integer c = Util.parseInt(kv[1].replace("%", ""));
                    if (c == null) errors.add(L.c(p, "err.number", "field", name, "value", kv[1]));
                    else r.chance = Util.clamp(c, 1, 100);
                }
                case "particles" -> {
                    Boolean b = Util.parseBool(kv[1]);
                    if (b == null) errors.add(L.c(p, "err.bool", "field", name, "value", kv[1]));
                    else r.particles = b;
                }
                default -> errors.add(L.c(p, "err.effect-extra", "value", t[idx]));
            }
        }
        return r;
    }

    // ================================================================== guide

    private static String list(Iterable<? extends org.bukkit.Keyed> reg) {
        List<String> names = new ArrayList<>();
        for (org.bukkit.Keyed k : reg) names.add(Util.shortKey(k));
        java.util.Collections.sort(names);
        return String.join(", ", names);
    }

    /** Plain text of the copyable guide, with the live lists of enchantments, effects, etc. */
    public static String guide(ItemEditorPlugin plugin, Player p) {
        List<String> flags = new ArrayList<>();
        for (ItemFlag f : ItemFlag.values()) flags.add(f.name().toLowerCase(Locale.ROOT));
        List<String> triggers = new ArrayList<>();
        for (Trigger t : Trigger.values()) triggers.add(t.key());
        List<String> rarities = new ArrayList<>();
        for (ItemRarity r : ItemRarity.values()) rarities.add(r.name().toLowerCase(Locale.ROOT));
        List<String> ops = List.of("add_number", "add_scalar", "multiply_scalar_1");

        String out = String.join("\n", plugin.lang().rawLines(p, "guide.copy"));
        return out
                .replace("{enchants}", list(Registry.ENCHANTMENT))
                .replace("{effects}", list(Registry.EFFECT))
                .replace("{attributes}", list(Registry.ATTRIBUTE))
                .replace("{flags}", String.join(", ", flags))
                .replace("{slots}", String.join(", ", Util.SLOT_NAMES))
                .replace("{ops}", String.join(", ", ops))
                .replace("{triggers}", String.join(", ", triggers))
                .replace("{rarities}", String.join(", ", rarities));
    }
}
