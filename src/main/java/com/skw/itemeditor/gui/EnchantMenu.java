package com.skw.itemeditor.gui;

import com.skw.itemeditor.Util;
import org.bukkit.Material;
import org.bukkit.Registry;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class EnchantMenu extends PagedMenu {
    private final List<Enchantment> all = new ArrayList<>();

    public EnchantMenu(EditContext ctx) {
        super(ctx, ctx.plugin.lang().c(ctx.player, "menu.enchants.title"));
        for (Enchantment e : Registry.ENCHANTMENT) all.add(e);
        all.sort(Comparator.comparing(Util::keyOf));
    }

    private static int level(ItemMeta m, Enchantment e) {
        return m instanceof EnchantmentStorageMeta esm ? esm.getStoredEnchantLevel(e) : m.getEnchantLevel(e);
    }

    private static void setLevel(ItemMeta m, Enchantment e, int lvl) {
        if (m instanceof EnchantmentStorageMeta esm) {
            if (lvl <= 0) esm.removeStoredEnchant(e);
            else esm.addStoredEnchant(e, lvl, true);
        } else {
            if (lvl <= 0) m.removeEnchant(e);
            else m.addEnchant(e, lvl, true);
        }
    }

    @Override
    protected int count() {
        return all.size();
    }

    @Override
    protected ItemStack iconAt(int i) {
        Enchantment en = all.get(i);
        ItemStack it = ctx.item();
        ItemMeta m = it == null ? null : it.getItemMeta();
        int lvl = m == null ? 0 : level(m, en);
        ItemStack icon = Util.icon(lvl > 0 ? Material.ENCHANTED_BOOK : Material.BOOK,
                t("enchant.entry.title", "name", Util.pretty(Util.keyOf(en)), "level", lvl),
                l("enchant.entry.lore", "level", lvl, "max", en.getMaxLevel()));
        icon.setAmount(Math.max(1, Math.min(64, lvl)));
        return icon;
    }

    @Override
    protected void clickAt(int i, InventoryClickEvent e) {
        Enchantment en = all.get(i);
        ItemStack it = ctx.item();
        if (it == null) {
            refresh();
            return;
        }
        ItemMeta meta = it.getItemMeta();
        if (meta == null) return;
        int cur = level(meta, en);
        ClickType ct = e.getClick();
        boolean unsafe = plugin.settings().unsafeEnchants();
        int max = unsafe ? 255 : en.getMaxLevel();

        int target;
        switch (ct) {
            case LEFT -> target = cur + 1;
            case SHIFT_LEFT -> target = cur + 10;
            case RIGHT -> target = cur - 1;
            case SHIFT_RIGHT -> target = cur - 10;
            case MIDDLE, DROP, CONTROL_DROP -> target = 0;
            default -> {
                return;
            }
        }
        target = Util.clamp(target, 0, max);
        boolean book = meta instanceof EnchantmentStorageMeta;
        if (!unsafe && target > 0 && !book && !en.canEnchantItem(it)) {
            player.sendMessage(t("msg.enchant-not-applicable"));
            return;
        }
        final int fin = target;
        ctx.edit(m -> setLevel(m, en, fin));
        refresh();
    }

    @Override
    protected void back() {
        new MainMenu(ctx).openLater();
    }
}
