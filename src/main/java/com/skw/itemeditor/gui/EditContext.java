package com.skw.itemeditor.gui;

import com.skw.itemeditor.ItemEditorPlugin;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/** The item being edited: always the inventory slot that was held when the editor was opened. */
public final class EditContext {
    public final ItemEditorPlugin plugin;
    public final Player player;
    public final int slot;

    public EditContext(ItemEditorPlugin plugin, Player player, int slot) {
        this.plugin = plugin;
        this.player = player;
        this.slot = slot;
    }

    /** Current item, or null when the slot is empty. */
    public ItemStack item() {
        ItemStack it = player.getInventory().getItem(slot);
        return (it == null || it.getType().isAir()) ? null : it;
    }

    public boolean edit(Consumer<ItemMeta> fn) {
        ItemStack it = item();
        if (it == null) return false;
        ItemMeta meta = it.getItemMeta();
        if (meta == null) return false;
        fn.accept(meta);
        it.setItemMeta(meta);
        player.getInventory().setItem(slot, it);
        return true;
    }

    public boolean modify(Consumer<ItemStack> fn) {
        ItemStack it = item();
        if (it == null) return false;
        fn.accept(it);
        player.getInventory().setItem(slot, it);
        return true;
    }

    public boolean replace(UnaryOperator<ItemStack> fn) {
        ItemStack it = item();
        if (it == null) return false;
        player.getInventory().setItem(slot, fn.apply(it));
        return true;
    }

    public void setItem(ItemStack item) {
        player.getInventory().setItem(slot, item);
    }
}
