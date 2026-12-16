package com.skw.itemeditor.gui;

import com.skw.itemeditor.Util;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class LoreMenu extends PagedMenu {
    private List<Component> lines = new ArrayList<>();

    public LoreMenu(EditContext ctx) {
        super(ctx, ctx.plugin.lang().c(ctx.player, "menu.lore.title"));
    }

    private List<Component> readLore() {
        ItemStack it = ctx.item();
        ItemMeta m = it == null ? null : it.getItemMeta();
        List<Component> l = m == null ? null : m.lore();
        return l == null ? new ArrayList<>() : new ArrayList<>(l);
    }

    private void write(List<Component> l) {
        ctx.edit(m -> m.lore(l.isEmpty() ? null : l));
    }

    @Override
    protected void render() {
        lines = readLore();
        super.render();
    }

    @Override
    protected int count() {
        return lines.size();
    }

    @Override
    protected ItemStack iconAt(int i) {
        Component line = lines.get(i);
        return Util.icon(Material.PAPER, line, l("lore.line-lore", "n", i + 1));
    }

    @Override
    protected void clickAt(int i, InventoryClickEvent e) {
        ClickType ct = e.getClick();
        List<Component> l = readLore();
        if (i >= l.size()) return;
        if (ct == ClickType.SHIFT_LEFT) {
            if (i > 0) {
                Collections.swap(l, i, i - 1);
                write(l);
            }
            refresh();
        } else if (ct == ClickType.SHIFT_RIGHT) {
            if (i < l.size() - 1) {
                Collections.swap(l, i, i + 1);
                write(l);
            }
            refresh();
        } else if (ct.isRightClick()) {
            l.remove(i);
            write(l);
            refresh();
        } else {
            ask("prompt.lore-edit", Util.toLegacy(l.get(i)), text -> {
                List<Component> cur = readLore();
                if (i < cur.size()) {
                    cur.set(i, Util.parseUserText(text));
                    write(cur);
                }
            }, () -> new LoreMenu(ctx));
        }
    }

    @Override
    protected void extras() {
        set(47, btn(Material.LIME_DYE, "lore.add"));
        set(51, btn(Material.RED_DYE, "lore.clear"));
    }

    @Override
    protected void extraClick(int slot, InventoryClickEvent e) {
        if (slot == 47) {
            ask("prompt.lore-add", "", text -> {
                List<Component> cur = readLore();
                if (cur.size() < 100) {
                    cur.add(Util.parseUserText(text));
                    write(cur);
                }
            }, () -> new LoreMenu(ctx));
        } else if (slot == 51) {
            if (!e.getClick().isShiftClick()) {
                player.sendMessage(t("msg.shift-required"));
                return;
            }
            write(new ArrayList<>());
            refresh();
        }
    }

    @Override
    protected void back() {
        new MainMenu(ctx).openLater();
    }
}
