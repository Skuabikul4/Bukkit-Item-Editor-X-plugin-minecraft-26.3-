package com.skw.itemeditor.gui;

import com.skw.itemeditor.Util;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

/**
 * 6-row menu with 45 entries per page. Bottom row: 45 previous, 49 back, 50 page info, 53 next.
 * Subclasses may use slots 46..48 and 51..52 as extra controls.
 */
public abstract class PagedMenu extends Menu {
    protected static final int PER_PAGE = 45;
    protected int page;

    protected PagedMenu(EditContext ctx, Component title) {
        super(ctx, 6, title);
    }

    protected abstract int count();

    protected abstract ItemStack iconAt(int index);

    protected abstract void clickAt(int index, InventoryClickEvent e);

    protected abstract void back();

    protected void extras() {}

    protected void extraClick(int slot, InventoryClickEvent e) {}

    @Override
    protected void render() {
        fill();
        int total = count();
        int pages = Math.max(1, (total + PER_PAGE - 1) / PER_PAGE);
        page = Math.max(0, Math.min(page, pages - 1));
        for (int i = 0; i < PER_PAGE; i++) {
            int idx = page * PER_PAGE + i;
            if (idx >= total) break;
            set(i, iconAt(idx));
        }
        if (page > 0) set(45, Util.icon(Material.SPECTRAL_ARROW, t("gui.prev"), null));
        if (page < pages - 1) set(53, Util.icon(Material.SPECTRAL_ARROW, t("gui.next"), null));
        set(49, backButton());
        set(50, Util.icon(Material.PAPER, t("gui.page", "page", page + 1, "pages", pages), null));
        extras();
    }

    @Override
    public void click(InventoryClickEvent e) {
        int raw = e.getRawSlot();
        if (raw < PER_PAGE) {
            int idx = page * PER_PAGE + raw;
            if (idx < count()) clickAt(idx, e);
        } else if (raw == 45) {
            if (page > 0) {
                page--;
                refresh();
            }
        } else if (raw == 53) {
            page++;
            refresh();
        } else if (raw == 49) {
            back();
        } else {
            extraClick(raw, e);
        }
    }
}
