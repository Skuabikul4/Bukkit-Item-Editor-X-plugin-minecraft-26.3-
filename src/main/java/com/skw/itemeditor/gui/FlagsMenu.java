package com.skw.itemeditor.gui;

import com.skw.itemeditor.Util;
import org.bukkit.Material;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class FlagsMenu extends PagedMenu {
    private final ItemFlag[] flags = ItemFlag.values();

    public FlagsMenu(EditContext ctx) {
        super(ctx, ctx.plugin.lang().c(ctx.player, "menu.flags.title"));
    }

    private boolean has(ItemFlag f) {
        ItemStack it = ctx.item();
        ItemMeta m = it == null ? null : it.getItemMeta();
        return m != null && m.hasItemFlag(f);
    }

    @Override
    protected int count() {
        return flags.length;
    }

    @Override
    protected ItemStack iconAt(int i) {
        ItemFlag f = flags[i];
        boolean on = has(f);
        return Util.icon(on ? Material.LIME_DYE : Material.GRAY_DYE,
                t("flag.entry.title", "name", Util.pretty(f.name())),
                l("flag.entry.lore", "state", t(on ? "state.on" : "state.off")));
    }

    @Override
    protected void clickAt(int i, InventoryClickEvent e) {
        ItemFlag f = flags[i];
        boolean on = has(f);
        ctx.edit(m -> {
            if (on) m.removeItemFlags(f);
            else m.addItemFlags(f);
        });
        refresh();
    }

    @Override
    protected void back() {
        new MainMenu(ctx).openLater();
    }
}
