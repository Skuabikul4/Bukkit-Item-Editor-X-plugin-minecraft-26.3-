package com.skw.itemeditor.gui;

import com.skw.itemeditor.ItemEditorPlugin;
import com.skw.itemeditor.Util;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public final class MenuListener implements Listener {
    private final ItemEditorPlugin plugin;

    public MenuListener(ItemEditorPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        Inventory top = e.getView().getTopInventory();
        if (!(top.getHolder() instanceof Menu menu)) return;
        e.setCancelled(true);

        Inventory clicked = e.getClickedInventory();
        if (clicked == null || !clicked.equals(top)) return;
        if (!(e.getWhoClicked() instanceof Player p)) return;

        int raw = e.getRawSlot();
        if (raw < 0 || raw >= top.getSize()) return;
        ItemStack it = e.getCurrentItem();
        if (it == null || it.getType() == Util.FILLER) return;

        try {
            menu.click(e);
        } catch (Exception ex) {
            plugin.getLogger().warning("Menu click failed: " + ex);
            ex.printStackTrace();
        }
        if (plugin.settings().sounds(p.getUniqueId())) {
            p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 1.2f);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Menu) e.setCancelled(true);
    }
}
