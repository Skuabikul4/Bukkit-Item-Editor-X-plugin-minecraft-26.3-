package com.skw.itemeditor.gui;

import com.skw.itemeditor.ItemEditorPlugin;
import com.skw.itemeditor.Util;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Base class of every GUI. Menus are inventory holders so the listener can recognise them. */
public abstract class Menu implements InventoryHolder {
    protected final EditContext ctx;
    protected final ItemEditorPlugin plugin;
    protected final Player player;
    protected final Inventory inv;

    protected Menu(EditContext ctx, int rows, Component title) {
        this.ctx = ctx;
        this.plugin = ctx.plugin;
        this.player = ctx.player;
        this.inv = Bukkit.createInventory(this, rows * 9, title);
    }

    @Override
    public Inventory getInventory() {
        return inv;
    }

    protected abstract void render();

    /** Called for clicks on the menu's own inventory. The event is already cancelled. */
    public abstract void click(InventoryClickEvent e);

    public void open() {
        if (ctx.item() == null) {
            player.closeInventory();
            player.sendMessage(t("msg.item-gone"));
            return;
        }
        render();
        player.openInventory(inv);
    }

    public void openLater() {
        Bukkit.getScheduler().runTask(plugin, this::open);
    }

    /** Re-draws the menu; closes it when the edited item disappeared. */
    protected void refresh() {
        if (ctx.item() == null) {
            player.closeInventory();
            player.sendMessage(t("msg.item-gone"));
            return;
        }
        render();
    }

    protected void fill() {
        ItemStack f = Util.filler();
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, f);
    }

    protected void set(int slot, ItemStack it) {
        inv.setItem(slot, it);
    }

    protected Component t(String key, Object... kv) {
        return plugin.lang().c(player, key, kv);
    }

    protected List<Component> l(String key, Object... kv) {
        return plugin.lang().l(player, key, kv);
    }

    /** Icon whose name and lore come from the language keys "<prefix>.title" and "<prefix>.lore". */
    protected ItemStack btn(Material m, String prefix, Object... kv) {
        return Util.icon(m, t(prefix + ".title", kv), l(prefix + ".lore", kv));
    }

    protected ItemStack backButton() {
        return Util.icon(Material.ARROW, t("gui.back"), l("gui.back-lore"));
    }

    /**
     * Asks for text in a dialog (never in chat) and re-opens the given menu afterwards.
     *
     * @param prompt  language key describing what to type
     * @param initial text already in the field
     */
    protected void ask(String prompt, String initial, Consumer<String> handler, Supplier<Menu> reopen) {
        plugin.dialogs().ask(player, t("prompt.title"), t(prompt), initial,
                text -> {
                    try {
                        handler.accept(text.strip());
                    } finally {
                        reopen.get().open();
                    }
                },
                () -> reopen.get().open());
    }
}
