package com.skw.itemeditor.gui;

import com.skw.itemeditor.ItemFrameSupport;
import com.skw.itemeditor.Util;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Item flags (hide parts of the tooltip) plus special flags that only appear for some items. */
public final class FlagsMenu extends PagedMenu {
    private final ItemFlag[] flags = ItemFlag.values();
    private int specials;

    public FlagsMenu(EditContext ctx) {
        super(ctx, ctx.plugin.lang().c(ctx.player, "menu.flags.title"));
    }

    private ItemMeta meta() {
        ItemStack it = ctx.item();
        return it == null ? null : it.getItemMeta();
    }

    @Override
    protected void render() {
        ItemStack it = ctx.item();
        specials = it != null && ItemFrameSupport.appliesTo(it.getType()) ? 1 : 0;
        super.render();
    }

    @Override
    protected int count() {
        return specials + flags.length;
    }

    @Override
    protected ItemStack iconAt(int i) {
        ItemMeta m = meta();
        if (i < specials) {
            boolean on = ItemFrameSupport.isInvisible(m);
            return Util.icon(on ? Material.GLASS : Material.ITEM_FRAME,
                    t("flag.special.invisible.title"),
                    l("flag.special.invisible.lore", "state", t(on ? "state.on" : "state.off")));
        }
        ItemFlag f = flags[i - specials];
        boolean on = m != null && m.hasItemFlag(f);
        List<Component> lore = new ArrayList<>();
        Component desc = plugin.lang().opt(player, "flag.desc." + f.name().toLowerCase(Locale.ROOT));
        if (desc != null) {
            lore.add(desc);
            lore.add(Component.empty());
        }
        lore.addAll(l("flag.entry.lore", "state", t(on ? "state.on" : "state.off")));
        return Util.icon(on ? Material.LIME_DYE : Material.GRAY_DYE,
                t("flag.entry.title", "name", Util.pretty(f.name())), lore);
    }

    @Override
    protected void clickAt(int i, InventoryClickEvent e) {
        if (i < specials) {
            boolean on = ItemFrameSupport.isInvisible(meta());
            ctx.edit(m -> ItemFrameSupport.setInvisible(m, !on));
            refresh();
            return;
        }
        ItemFlag f = flags[i - specials];
        ItemMeta m0 = meta();
        boolean on = m0 != null && m0.hasItemFlag(f);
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
