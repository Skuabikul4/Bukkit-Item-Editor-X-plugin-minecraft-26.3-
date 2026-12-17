package com.skw.itemeditor.gui;

import com.skw.itemeditor.ItemFrameSupport;
import com.skw.itemeditor.Util;
import com.skw.itemeditor.effects.RuleStore;
import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

public final class MainMenu extends Menu {

    public MainMenu(EditContext ctx) {
        super(ctx, 6, ctx.plugin.lang().c(ctx.player, "menu.main.title"));
    }

    private void askHere(String prompt, String initial, Consumer<String> handler) {
        ask(prompt, initial, handler, () -> new MainMenu(ctx));
    }

    private Component state(Boolean b) {
        if (b == null) return t("state.default");
        return t(b ? "state.on" : "state.off");
    }

    private static int maxDurability(ItemStack it, Damageable d) {
        return d.hasMaxDamage() ? d.getMaxDamage() : it.getType().getMaxDurability();
    }

    @Override
    protected void render() {
        fill();
        ItemStack it = ctx.item();
        if (it == null) return;
        ItemMeta meta = it.getItemMeta();
        if (meta == null) return;

        set(4, it.clone());

        Component none = t("state.not-set");
        set(10, btn(Material.NAME_TAG, "main.name",
                "value", meta.hasDisplayName() && meta.displayName() != null ? meta.displayName() : none));
        set(11, btn(Material.WRITABLE_BOOK, "main.lore",
                "value", meta.lore() == null ? 0 : meta.lore().size()));

        int enchants = meta instanceof EnchantmentStorageMeta esm ? esm.getStoredEnchants().size() : meta.getEnchants().size();
        set(12, btn(Material.ENCHANTED_BOOK, "main.enchants", "value", enchants));
        set(13, btn(Material.IRON_SWORD, "main.attributes",
                "value", meta.hasAttributeModifiers() && meta.getAttributeModifiers() != null
                        ? meta.getAttributeModifiers().size() : 0));
        set(14, btn(Material.BLAZE_ROD, "main.actions", "value", RuleStore.read(meta).size()));
        int flagCount = meta.getItemFlags().size() + (ItemFrameSupport.isInvisible(meta) ? 1 : 0);
        set(15, btn(Material.WHITE_BANNER, "main.flags", "value", flagCount));
        set(16, btn(Material.GRASS_BLOCK, "main.material", "value", Util.pretty(it.getType().name())));

        set(19, btn(Material.HOPPER, "main.amount", "value", it.getAmount(), "max", it.getMaxStackSize()));

        String dur = "-";
        if (meta instanceof Damageable d) {
            int max = maxDurability(it, d);
            dur = max > 0 ? (max - d.getDamage()) + " / " + max : "-";
        }
        set(20, btn(Material.ANVIL, "main.durability", "value", dur));
        set(21, btn(Material.SHULKER_BOX, "main.maxstack",
                "value", meta.hasMaxStackSize() ? String.valueOf(meta.getMaxStackSize()) : it.getType().getMaxStackSize() + " (default)"));

        String cmd = "-";
        if (meta.hasCustomModelDataComponent()) {
            List<String> f = new ArrayList<>();
            for (Float x : meta.getCustomModelDataComponent().getFloats()) f.add(String.valueOf(x));
            if (!f.isEmpty()) cmd = String.join(", ", f);
        }
        set(22, btn(Material.PAINTING, "main.cmd", "value", cmd));

        set(23, btn(Material.NETHER_STAR, "main.rarity",
                "value", meta.hasRarity() ? meta.getRarity().name().toLowerCase(Locale.ROOT) : t("state.default")));
        set(24, btn(Material.GLOWSTONE_DUST, "main.glint",
                "value", state(meta.hasEnchantmentGlintOverride() ? meta.getEnchantmentGlintOverride() : null)));
        set(25, btn(Material.BEDROCK, "main.unbreakable", "value", state(meta.isUnbreakable())));

        set(28, btn(Material.CHEST, "main.clone"));
        set(29, btn(Material.TNT, "main.reset"));

        set(31, btn(Material.COMMAND_BLOCK, "main.advanced"));
        set(32, btn(Material.BOOK, "main.guide"));

        // buttons that only exist for some kinds of items
        if (meta instanceof PotionMeta pm) {
            set(37, btn(Material.POTION, "main.effects", "value", pm.getCustomEffects().size()));
            set(38, btn(Material.CAULDRON, "main.color",
                    "value", pm.hasColor() && pm.getColor() != null ? "#" + Util.hex(pm.getColor()) : t("state.default")));
        } else if (meta instanceof LeatherArmorMeta lm) {
            Color c = lm.getColor();
            set(38, btn(Material.CAULDRON, "main.color", "value", c == null ? t("state.default") : "#" + Util.hex(c)));
        }

        set(49, Util.icon(Material.BARRIER, t("gui.close"), l("gui.close-lore")));
        set(53, btn(Material.COMPARATOR, "main.settings"));
    }

    @Override
    public void click(InventoryClickEvent e) {
        ItemStack it = ctx.item();
        if (it == null) {
            refresh();
            return;
        }
        ItemMeta meta = it.getItemMeta();
        if (meta == null) return;
        ClickType ct = e.getClick();

        switch (e.getRawSlot()) {
            case 10 -> {
                if (ct.isRightClick()) {
                    ctx.edit(m -> m.displayName(null));
                    refresh();
                } else {
                    String cur = meta.hasDisplayName() && meta.displayName() != null ? Util.toLegacy(meta.displayName()) : "";
                    askHere("prompt.name", cur, text ->
                            ctx.edit(m -> m.displayName(text.isEmpty() ? null : Util.parseUserText(text))));
                }
            }
            case 11 -> new LoreMenu(ctx).openLater();
            case 12 -> new EnchantMenu(ctx).openLater();
            case 13 -> new AttributesMenu(ctx).openLater();
            case 37 -> {
                if (meta instanceof PotionMeta) new PotionEffectsMenu(ctx).openLater();
            }
            case 38 -> {
                if (!(meta instanceof PotionMeta) && !(meta instanceof LeatherArmorMeta)) return;
                if (ct.isRightClick()) {
                    ctx.edit(m -> {
                        if (m instanceof PotionMeta pm) pm.setColor(null);
                        else if (m instanceof LeatherArmorMeta lm) lm.setColor(null);
                    });
                    refresh();
                } else {
                    askHere("prompt.color", "", text -> {
                        Color c = Util.parseColor(text);
                        if (c == null) {
                            player.sendMessage(t("msg.invalid-color", "value", text));
                            return;
                        }
                        ctx.edit(m -> {
                            if (m instanceof PotionMeta pm) pm.setColor(c);
                            else if (m instanceof LeatherArmorMeta lm) lm.setColor(c);
                        });
                    });
                }
            }
            case 14 -> {
                if (!player.hasPermission("itemeditor.effects")) {
                    player.sendMessage(t("msg.no-permission"));
                    return;
                }
                new EffectsMenu(ctx).openLater();
            }
            case 15 -> new FlagsMenu(ctx).openLater();
            case 16 -> askHere("prompt.material", it.getType().name(), text -> {
                Material mat = Material.matchMaterial(text);
                if (mat == null || !mat.isItem() || mat.isAir()) {
                    player.sendMessage(t("msg.invalid-material", "value", text));
                    return;
                }
                try {
                    ctx.replace(s -> s.withType(mat));
                } catch (Exception ex) {
                    player.sendMessage(t("msg.invalid-material", "value", text));
                }
            });
            case 19 -> {
                int d = switch (ct) {
                    case LEFT -> 1;
                    case SHIFT_LEFT -> 10;
                    case RIGHT -> -1;
                    case SHIFT_RIGHT -> -10;
                    default -> 0;
                };
                if (d != 0) {
                    ctx.modify(s -> s.setAmount(Util.clamp(s.getAmount() + d, 1, Math.max(1, s.getMaxStackSize()))));
                    refresh();
                }
            }
            case 20 -> {
                if (!(meta instanceof Damageable d)) return;
                int max = maxDurability(it, d);
                if (ct.isRightClick()) {
                    ctx.edit(m -> ((Damageable) m).setDamage(0));
                    refresh();
                } else {
                    askHere("prompt.durability", String.valueOf(Math.max(0, max - d.getDamage())), text -> {
                        Integer v = Util.parseInt(text);
                        if (v == null) {
                            player.sendMessage(t("msg.invalid-number", "value", text));
                            return;
                        }
                        ctx.edit(m -> ((Damageable) m).setDamage(Util.clamp(max - Math.max(0, v), 0, Math.max(0, max))));
                    });
                }
            }
            case 21 -> {
                if (ct.isRightClick()) {
                    ctx.edit(m -> m.setMaxStackSize(null));
                    refresh();
                } else {
                    askHere("prompt.maxstack", String.valueOf(it.getMaxStackSize()), text -> {
                        Integer v = Util.parseInt(text);
                        if (v == null) {
                            player.sendMessage(t("msg.invalid-number", "value", text));
                            return;
                        }
                        ctx.edit(m -> m.setMaxStackSize(Util.clamp(v, 1, 99)));
                    });
                }
            }
            case 22 -> {
                if (ct.isRightClick()) {
                    ctx.edit(m -> m.setCustomModelDataComponent(null));
                    refresh();
                } else {
                    askHere("prompt.cmd", "", text -> {
                        List<Float> floats = new ArrayList<>();
                        for (String s : text.split("[,;\\s]+")) {
                            if (s.isBlank()) continue;
                            Double d = Util.parseDouble(s);
                            if (d == null) {
                                player.sendMessage(t("msg.invalid-number", "value", s));
                                return;
                            }
                            floats.add(d.floatValue());
                        }
                        ctx.edit(m -> {
                            if (floats.isEmpty()) {
                                m.setCustomModelDataComponent(null);
                            } else {
                                CustomModelDataComponent c = m.getCustomModelDataComponent();
                                c.setFloats(floats);
                                m.setCustomModelDataComponent(c);
                            }
                        });
                    });
                }
            }
            case 23 -> {
                ItemRarity[] vals = ItemRarity.values();
                int idx = meta.hasRarity() ? meta.getRarity().ordinal() + 1 : 0;
                int ni = Math.floorMod(idx + (ct.isRightClick() ? -1 : 1), vals.length + 1);
                ctx.edit(m -> m.setRarity(ni == 0 ? null : vals[ni - 1]));
                refresh();
            }
            case 24 -> {
                Boolean g = meta.hasEnchantmentGlintOverride() ? meta.getEnchantmentGlintOverride() : null;
                Boolean next = ct.isRightClick() ? null : (g == null ? Boolean.TRUE : (g ? Boolean.FALSE : null));
                ctx.edit(m -> m.setEnchantmentGlintOverride(next));
                refresh();
            }
            case 25 -> {
                ctx.edit(m -> m.setUnbreakable(!m.isUnbreakable()));
                refresh();
            }
            case 28 -> {
                Map<Integer, ItemStack> left = player.getInventory().addItem(it.clone());
                left.values().forEach(i -> player.getWorld().dropItemNaturally(player.getLocation(), i));
                player.sendMessage(t("msg.cloned"));
            }
            case 29 -> {
                if (!ct.isShiftClick()) {
                    player.sendMessage(t("msg.shift-required"));
                    return;
                }
                ctx.setItem(new ItemStack(it.getType(), it.getAmount()));
                player.sendMessage(t("msg.reset"));
                refresh();
            }
            case 31 -> {
                player.closeInventory();
                plugin.getServer().getScheduler().runTask(plugin, () -> AdvancedEditor.open(ctx, null, List.of()));
            }
            case 32 -> {
                player.closeInventory();
                plugin.getServer().getScheduler().runTask(plugin,
                        () -> AdvancedEditor.guide(plugin, player, () -> new MainMenu(ctx).open()));
            }
            case 49 -> player.closeInventory();
            case 53 -> new SettingsMenu(ctx).openLater();
            default -> { }
        }
    }
}
